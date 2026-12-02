package pvz;

import java.util.List;
import java.util.Optional;

import javafx.animation.AnimationTimer;

import pvz.audio.SoundManager;
import pvz.level.Level;
import pvz.level.LevelCatalog;
import pvz.model.game.CageAbility;
import pvz.model.game.Difficulty;
import pvz.model.game.DifficultySettings;
import pvz.model.game.GameBoard;
import pvz.model.game.GameEventListener;
import pvz.model.game.GameState;
import pvz.model.game.ResourceManager;
import pvz.model.game.ScoreTracker;
import pvz.model.game.WaveManager;
import pvz.model.plant.PlantType;
import pvz.persistence.GameProgress;
import pvz.shop.MatchModifiers;
import pvz.shop.Shop;
import pvz.ui.GameHud;
import pvz.ui.GameLoop;
import pvz.ui.GameScreenBuilder;
import pvz.ui.GameWindow;
import pvz.ui.ScreenNavigator;

/**
 * Controller of ONE match at a time: creates the GameBoard (model) with its services,
 * builds its screen (view), starts / restarts / pauses / ends it, keeps the HUD up to
 * date and gives the campaign rewards when the level is won.
 *
 * Before, all of this was inside GameApp. Now GameApp only wires the menus and calls
 * startMatch(...), pause(), resume(), dispose() on this object.
 */
final class MatchController {

    private final GameHud hud;
    private final ScreenNavigator screens;
    private final Shop shop;
    private final GameProgress progress;
    private final LevelCatalog catalog;
    private final SoundManager soundManager;
    private final GameLoop gameLoop = new GameLoop();

    // An array of length 1, so the HUD's plant cards always use the CURRENT board (also after Restart).
    private final GameBoard[] boardRef = {null};
    private ScoreTracker scoreTracker;

    MatchController(GameHud hud, ScreenNavigator screens, Shop shop, GameProgress progress,
                    LevelCatalog catalog, SoundManager soundManager) {
        this.hud = hud;
        this.screens = screens;
        this.shop = shop;
        this.progress = progress;
        this.catalog = catalog;
        this.soundManager = soundManager;
        startHudUpdates();
    }

    /**
     * Starts a level (also used for Restart).
     * Observer pattern: the board gets three listeners (score, sound, campaign result);
     * the board itself does not know any of these classes.
     */
    void startMatch(Level level, Difficulty difficulty) {
        // Stop the previous match before starting a new one.
        dispose();

        MatchModifiers modifiers = shop.createModifiers(progress);
        GameBoard board = createGameBoard(level, difficulty, modifiers);
        boardRef[0] = board;

        // Only the plants chosen on the seed screen can be used in this match.
        List<PlantType> loadout = progress.getLastLoadout().isEmpty()
                ? List.of(PlantType.values())
                : progress.getLastLoadout();
        board.setAllowedPlants(loadout);

        ScoreTracker score = new ScoreTracker();
        scoreTracker = score;
        board.addGameEventListener(score);
        board.addGameEventListener(soundManager);
        // Anonymous class: an object of an unnamed class that implements the interface on the spot.
        // (A lambda is not possible here: GameEventListener has several methods.)
        board.addGameEventListener(new GameEventListener() {
            @Override
            public void onGameWon() {
                giveRewards(level, board, score);
            }
        });

        screens.setBackground(level.getVisualTheme().getBackgroundPath());
        hud.applyLevelTheme(level.getVisualTheme());
        hud.setWaveCount(board.getTotalWaves());
        hud.showLevelName(level.getDisplayName());
        hud.setNextLevelAvailable(false);
        hud.showResources(board.getSunPoints(), board.getWaterPoints());
        hud.resetGameplayUi();
        hud.setLoadout(loadout);
        hud.resetPlantSelection(board);
        hud.setupPlantButtons(boardRef);
        hud.refreshPlantCosts(board);

        GameScreenBuilder.GameScreen screen =
                GameScreenBuilder.build(board, hud, GameWindow.DESIGN_WIDTH, GameWindow.DESIGN_HEIGHT);
        // One timer for the match: model step, then draw (see GameLoop).
        gameLoop.start(board, screen.renderer());
        screens.setContent(screen.layout());
    }

    void pause() {
        GameBoard board = boardRef[0];
        if (board != null && board.getGameState() == GameState.RUNNING) {
            board.pauseGame();
            hud.showPausedControls();
        }
    }

    void resume() {
        GameBoard board = boardRef[0];
        if (board != null && board.getGameState() == GameState.PAUSED) {
            board.resumeGame();
            hud.showRunningControls();
        }
    }

    /** Ends the current match for good (Restart, back to the menu, window closed). */
    void dispose() {
        gameLoop.stop();
        if (boardRef[0] != null) {
            boardRef[0].dispose();
            boardRef[0] = null;
        }
    }

    /** Campaign rewards: coins, best score, unlock the next level. The AutoSaver writes them to disk. */
    private void giveRewards(Level level, GameBoard board, ScoreTracker score) {
        int coins = level.getCoinReward();
        int finalScore = score.getFinalScore(board.getSunPoints());

        progress.addCoins(coins);
        boolean newRecord = progress.submitScore(level.getId(), finalScore);

        Optional<Level> nextLevel = catalog.getNextLevel(level);
        nextLevel.ifPresent(next -> progress.unlockUpTo(next.getType(), next.getNumber()));

        hud.setNextLevelAvailable(nextLevel.isPresent());
        hud.showScore(finalScore);
        hud.showWinSummary("+" + coins + " coins     Score: " + finalScore
                + (newRecord ? "     NEW RECORD!" : "     Best: " + progress.getBestScore(level.getId())));
    }

    /** Every screen frame: copy the board's numbers (sun, water, waves, cooldowns, score) to the HUD. */
    private void startHudUpdates() {
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                GameBoard board = boardRef[0];
                if (board != null) {
                    hud.update(board);
                    if (scoreTracker != null && board.getGameState() != GameState.WON) {
                        hud.showScore(scoreTracker.getScore());
                    }
                }
            }
        }.start();
    }

    /**
     * Dependency Inversion: this controller (the client) decides which helper objects
     * the match uses and injects them into GameBoard through its constructor.
     */
    private static GameBoard createGameBoard(Level level, Difficulty difficulty, MatchModifiers modifiers) {
        Difficulty chosenDifficulty = difficulty != null ? difficulty : Difficulty.MEDIUM;
        DifficultySettings settings = chosenDifficulty.getSettings();

        ResourceManager resources = new ResourceManager(
                settings.getStartingSun() + modifiers.getBonusStartingSun(),
                settings.getStartingWater()
        );
        for (PlantType type : PlantType.values()) {
            resources.setSunDiscount(type, modifiers.getSunDiscount(type));
        }
        // The waves come from the level file.
        WaveManager waveManager = new WaveManager(level.getWaves(), settings.getSpawnIntervalMultiplier());
        CageAbility cage = new CageAbility(modifiers.getCageTrapSeconds());

        return new GameBoard(level, chosenDifficulty, resources, waveManager, cage, modifiers);
    }
}
