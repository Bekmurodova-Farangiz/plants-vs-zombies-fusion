package pvz;

import javafx.application.Application;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import pvz.audio.SoundEffect;
import pvz.audio.SoundManager;
import pvz.level.Level;
import pvz.level.LevelCatalog;
import pvz.level.LevelType;
import pvz.level.LevelVisualTheme;
import pvz.level.Levels;
import pvz.minigame.MiniGameContext;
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
import pvz.persistence.AutoSaver;
import pvz.persistence.GameProgress;
import pvz.persistence.SaveManager;
import pvz.shop.MatchModifiers;
import pvz.shop.Shop;
import pvz.ui.AlmanacPage;
import pvz.ui.GameBoardView;
import pvz.ui.GameHud;
import pvz.ui.GameLoop;
import pvz.ui.LevelSelectPage;
import pvz.ui.MenuPage;
import pvz.ui.MiniGamesPage;
import pvz.ui.SeedSelectPage;
import pvz.ui.SettingsPage;
import pvz.ui.ShopPage;
import pvz.ui.board.BoardRenderer;
import pvz.util.GameLogger;
import pvz.util.ImageAssets;

public class GameApp extends Application {

    // Window and layout sizes (symbolic constants instead of magic numbers).
    private static final double INITIAL_WINDOW_WIDTH = 1400;
    private static final double INITIAL_WINDOW_HEIGHT = 900;
    private static final double BATTLEFIELD_HEIGHT = 700;
    private static final double BOARD_OFFSET_X = 40;
    private static final double BOARD_OFFSET_Y = -15;
    private static final double WAVE_BOX_X = 1200;
    private static final double WAVE_BOX_Y = 585;
    private static final double WIN_OVERLAY_X = 600;
    private static final double WIN_OVERLAY_Y = 220;
    private static final double LAYOUT_SPACING = 10;
    private static final long AUTOSAVE_INTERVAL_MILLIS = 5_000;

    // Long-lived services, created once in start() and closed in stop().
    private GameProgress progress;
    private SaveManager saveManager;
    private AutoSaver autoSaver;
    private SoundManager soundManager;
    private Shop shop;
    private LevelCatalog catalog;
    private final GameBoard[] boardRef = {null};
    private final GameLoop gameLoop = new GameLoop();

    @Override
    public void start(Stage stage) {
        try {
        // Fixed "design size" of the whole game world.
        // Everything will be built for this size, then scaled together.
        final double DESIGN_WIDTH = 1600;
        final double DESIGN_HEIGHT = 900;

        // ---- Package A/B/D/E services: save file, autosave thread, sound, shop, levels ----
        saveManager = new SaveManager(SaveManager.defaultSaveFile());
        progress = saveManager.load();
        soundManager = new SoundManager();
        soundManager.setVolume(progress.getVolume());
        soundManager.setMuted(progress.isMuted());
        shop = new Shop();
        catalog = LevelCatalog.loadDefault();

        // Pages
        MenuPage menu = new MenuPage();
        SettingsPage settingsPage = new SettingsPage();
        LevelSelectPage levelSelectPage = new LevelSelectPage(catalog, progress);
        ShopPage shopPage = new ShopPage(shop, progress);
        AlmanacPage almanacPage = new AlmanacPage();
        SeedSelectPage seedSelectPage = new SeedSelectPage();
        MiniGamesPage miniGamesPage = new MiniGamesPage(shop.getMiniGames(), progress);
        // We keep the current level / difficulty / score tracker inside arrays so inner lambdas can modify them.
        // This is a common trick in Java when lambdas need a mutable reference.
        final Level[] activeLevelRef = {null};
        final Difficulty[] activeDifficultyRef = {progress.getDifficulty()};
        final ScoreTracker[] scoreRef = {null};
        final Level menuLevel = Levels.create(LevelType.DAY);
        final LevelVisualTheme menuTheme = menuLevel.getVisualTheme();
        final String menuBackgroundPath = menuLevel.getBackgroundPath();

        // The whole HUD (counters, plant cards, buttons, overlays) lives in its own class.
        GameHud hud = new GameHud(menuTheme, DESIGN_WIDTH, DESIGN_HEIGHT);

        // Root of whole scene
        StackPane root = new StackPane();

        // gameSurface = fixed-size game world
        StackPane gameSurface = new StackPane();
        gameSurface.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);

        // Background image for the whole game world
        ImageView globalBg = new ImageView();
        configureBackground(globalBg, menuBackgroundPath, DESIGN_WIDTH, DESIGN_HEIGHT);

        // contentLayer = what changes (menu, settings, or gameplay layout)
        Pane contentLayer = new Pane();
        contentLayer.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);
        StackPane.setAlignment(contentLayer, Pos.TOP_LEFT);

        // Small "Progress saved" message in the bottom-right corner (updated by the autosave thread).
        Label saveStatusLabel = createSaveStatusLabel();
        StackPane.setAlignment(saveStatusLabel, Pos.BOTTOM_RIGHT);

        // Put background first, then changing content on top
        gameSurface.getChildren().addAll(globalBg, contentLayer, saveStatusLabel);

        // Group lets us scale the whole game world together
        Group gameGroup = new Group(gameSurface);
        root.getChildren().add(gameGroup);

        // Menu page should fill the game world so its centered alignment works properly
        menu.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);
        settingsPage.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);

        // Show menu first
        contentLayer.getChildren().setAll(menu);

        // Background thread that saves the progress file every few seconds (only if something changed).
        autoSaver = new AutoSaver(progress, saveManager, AUTOSAVE_INTERVAL_MILLIS,
                message -> showSaveStatus(saveStatusLabel, message));
        autoSaver.start();

        // Runs after every new match is created: wires the win handling for the campaign.
        Consumer<Level> startLevel = level -> {
            activeLevelRef[0] = level;
            activeDifficultyRef[0] = settingsPage.getSelectedDifficulty();
            scoreRef[0] = launchGame(level, activeDifficultyRef[0], globalBg, contentLayer, hud,
                    DESIGN_WIDTH, DESIGN_HEIGHT);
        };

        // Day / Night now open the campaign screen of that track.
        menu.getDayModeButton().setOnAction(e -> {
            levelSelectPage.showTrack(LevelType.DAY);
            showScreen(contentLayer, globalBg, menuBackgroundPath, levelSelectPage);
        });

        menu.getNightModeButton().setOnAction(e -> {
            levelSelectPage.showTrack(LevelType.NIGHT);
            showScreen(contentLayer, globalBg, Levels.create(LevelType.NIGHT).getBackgroundPath(), levelSelectPage);
        });

        // Choosing a level first opens the "Choose your plants" screen.
        Consumer<Level> openSeedSelect = level -> {
            activeLevelRef[0] = level;
            seedSelectPage.show(level, progress.getLastLoadout(), shop.createModifiers(progress));
            showScreen(contentLayer, globalBg, level.getBackgroundPath(), seedSelectPage);
        };
        levelSelectPage.setOnLevelChosen(openSeedSelect);

        seedSelectPage.setOnStart(loadout -> {
            progress.setLastLoadout(loadout); // remembered (and saved) for next time
            soundManager.play(SoundEffect.CLICK);
            startLevel.accept(activeLevelRef[0]);
        });
        seedSelectPage.getBackButton().setOnAction(e -> {
            levelSelectPage.refresh();
            showScreen(contentLayer, globalBg, activeLevelRef[0].getBackgroundPath(), levelSelectPage);
        });
        levelSelectPage.getBackButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        });

        menu.getShopButton().setOnAction(e -> {
            shopPage.refresh();
            showScreen(contentLayer, globalBg, menuBackgroundPath, shopPage);
        });
        shopPage.setOnPurchase(() -> soundManager.play(SoundEffect.COIN));
        shopPage.getBackButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        });

        // ---- Mini games: bought in the shop, played from their own menu ----
        menu.getMiniGamesButton().setOnAction(e -> {
            miniGamesPage.refresh();
            showScreen(contentLayer, globalBg, menuBackgroundPath, miniGamesPage);
        });
        miniGamesPage.getBackButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        });
        miniGamesPage.setOnPlay(game -> {
            Runnable backToList = () -> {
                miniGamesPage.refresh();
                showScreen(contentLayer, globalBg, menuBackgroundPath, miniGamesPage);
            };
            // The mini game only knows this context object, never GameApp itself.
            MiniGameContext context = new MiniGameContext(soundManager, progress, score -> {
                progress.addCoins(game.coinsForScore(score));
                progress.submitScore(game.getBestScoreKey(), score);
            }, backToList);
            contentLayer.getChildren().setAll(game.launch(context));
        });

        menu.getAlmanacButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, almanacPage);
        });
        almanacPage.getBackButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        });

        menu.getSettingsButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, settingsPage);
        });

        settingsPage.getBackButton().setOnAction(e -> {
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        });

        // Settings are loaded from the save file and written back when they change.
        settingsPage.setSelectedDifficulty(progress.getDifficulty());
        settingsPage.setVolume(progress.getVolume());
        settingsPage.setMuted(progress.isMuted());
        settingsPage.getMuteCheckBox().selectedProperty().addListener((obs, oldValue, muted) -> {
            progress.setMuted(muted);
            soundManager.setMuted(muted);
        });
        settingsPage.getDifficultySelector().valueProperty().addListener((obs, oldValue, newValue) -> {
            progress.setDifficulty(newValue);
        });
        settingsPage.getVolumeSlider().valueProperty().addListener((obs, oldValue, newValue) -> {
            progress.setVolume(settingsPage.getVolume());
            soundManager.setVolume(settingsPage.getVolume());
        });
        settingsPage.getVolumeSlider().setOnMouseReleased(e -> soundManager.play(SoundEffect.CLICK));

        hud.getRestartButton().setOnAction(e -> {
            if (activeLevelRef[0] != null) {
                startLevel.accept(activeLevelRef[0]);
            }
        });

        hud.getNextLevelButton().setOnAction(e -> {
            if (activeLevelRef[0] != null) {
                catalog.getNextLevel(activeLevelRef[0]).ifPresent(next -> {
                    disposeCurrentBoard(boardRef);
                    hud.resetForMenu();
                    openSeedSelect.accept(next);
                });
            }
        });

        // Quit button closes app
        menu.getQuitButton().setOnAction(e -> {
            stage.close();
        });

        // Live UI updater
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (boardRef[0] != null) {
                    hud.update(boardRef[0]);
                    if (scoreRef[0] != null && boardRef[0].getGameState() != GameState.WON) {
                        hud.showScore(scoreRef[0].getScore());
                    }
                }
            }
        };
        timer.start();

        // Button handlers are set ONCE here (they used to be re-assigned on every frame).
        hud.getPauseButton().setOnAction(e -> {
            if (boardRef[0] != null && boardRef[0].getGameState() == GameState.RUNNING) {
                boardRef[0].pauseGame();
                hud.showPausedControls();
            }
        });

        hud.getResumeButton().setOnAction(e -> {
            if (boardRef[0] != null && boardRef[0].getGameState() == GameState.PAUSED) {
                boardRef[0].resumeGame();
                hud.showRunningControls();
            }
        });

        // The three "back to menu" buttons (top bar, win screen, game-over screen) do the same thing.
        Runnable returnToMenu = () -> {
            disposeCurrentBoard(boardRef);
            hud.resetForMenu();
            showScreen(contentLayer, globalBg, menuBackgroundPath, menu);
        };
        hud.getMainMenuButton().setOnAction(e -> returnToMenu.run());
        hud.getWinMenuButton().setOnAction(e -> returnToMenu.run());
        hud.getGameOverMenuButton().setOnAction(e -> returnToMenu.run());

        hud.getWinRestartButton().setOnAction(e -> {
            if (hud.getRestartButton().getOnAction() != null) {
                hud.getRestartButton().fire();
            }
        });

        // Window size
        Scene scene = new Scene(root, INITIAL_WINDOW_WIDTH, INITIAL_WINDOW_HEIGHT);

        // Scale the whole game world together whenever width changes
        scene.widthProperty().addListener((obs, oldVal, newVal) -> {
            updateScale(scene, gameGroup, DESIGN_WIDTH, DESIGN_HEIGHT);
        });

        // Scale the whole game world together whenever height changes
        scene.heightProperty().addListener((obs, oldVal, newVal) -> {
            updateScale(scene, gameGroup, DESIGN_WIDTH, DESIGN_HEIGHT);
        });

        // Initial scale setup
        updateScale(scene, gameGroup, DESIGN_WIDTH, DESIGN_HEIGHT);

        stage.setTitle("Plantz Vs Zombiie Fusion");
        stage.setScene(scene);
        stage.setFullScreen(true);//opens the game in fullscreen
        stage.setFullScreenExitHint(""); //removes the default JavaFX messag
        stage.show();
        } catch (IllegalArgumentException exception) {
            GameLogger.error("Game startup failed because a required configuration value was invalid.", exception);
            throw exception;
        } catch (RuntimeException exception) {
            GameLogger.error("Game startup failed unexpectedly.", exception);
            throw exception;
        }
    }

    /**
     * Called by JavaFX when the window closes: stop the match, stop the autosave
     * thread (it saves one last time) and stop the sound thread.
     */
    @Override
    public void stop() {
        disposeCurrentBoard(boardRef);
        if (autoSaver != null) {
            autoSaver.stop();
        }
        if (soundManager != null) {
            soundManager.shutdown();
        }
    }

    /**
     * Builds the visible gameplay layout:
     * top bar + battlefield pane + overlays
     */
    private VBox buildGameLayout(GameBoard board, GameHud hud, double designWidth, double designHeight) {
        VBox waveBox = hud.getWaveBox();
        VBox winOverlay = hud.getWinOverlay();
        VBox gameOverOverlay = hud.getGameOverOverlay();

        // The grid only shows the cells and graves and reports clicks;
        // the renderer draws the plants, zombies, peas, suns and water drops.
        GameBoardView boardView = new GameBoardView(board.getLevel(), board.getGraves());
        boardView.setCellClickHandler((row, col) -> board.placePlantAt(row, col));
        BoardRenderer renderer = new BoardRenderer(board);

        Pane battlefieldPane = new Pane();
        battlefieldPane.setPrefSize(designWidth, BATTLEFIELD_HEIGHT);
        battlefieldPane.setStyle("-fx-background-color: transparent;");
        Rectangle battlefieldTint = createBattlefieldTint(board.getLevel(), designWidth, BATTLEFIELD_HEIGHT);
        Pane atmosphereLayer = createAtmosphereLayer(board.getLevel(), designWidth, BATTLEFIELD_HEIGHT);

        // The grid and the renderer sit exactly on top of each other.
        boardView.setLayoutX(BOARD_OFFSET_X);
        boardView.setLayoutY(BOARD_OFFSET_Y);

        renderer.setLayoutX(BOARD_OFFSET_X);
        renderer.setLayoutY(BOARD_OFFSET_Y);

        if (battlefieldTint != null) {
            battlefieldPane.getChildren().add(battlefieldTint);
        }
        if (atmosphereLayer != null) {
            battlefieldPane.getChildren().add(atmosphereLayer);
        }
        battlefieldPane.getChildren().addAll(boardView, renderer, waveBox, winOverlay, gameOverOverlay);

        // One timer for the match: model step, then draw (see GameLoop).
        gameLoop.start(board, renderer);

        waveBox.setLayoutX(WAVE_BOX_X);
        waveBox.setLayoutY(WAVE_BOX_Y);

        winOverlay.setLayoutX(WIN_OVERLAY_X);
        winOverlay.setLayoutY(WIN_OVERLAY_Y);
        gameOverOverlay.relocate(0, 0);

        VBox layout = new VBox(hud.getTopBar(), battlefieldPane);
        layout.setSpacing(LAYOUT_SPACING);
        layout.setAlignment(Pos.TOP_LEFT);
        layout.setPadding(new Insets(0, 0, 0, 0));
        layout.setPrefSize(designWidth, designHeight);

        return layout;
    }

    /**
     * Starts a level and returns the ScoreTracker of the new match.
     * Observer pattern: the board gets three listeners (score, sound, campaign result);
     * the board itself does not know any of these classes.
     */
    private ScoreTracker launchGame(
            Level level,
            Difficulty difficulty,
            ImageView globalBg,
            Pane contentLayer,
            GameHud hud,
            double designWidth,
            double designHeight
    ) {
        // Stop the previous match before starting a new one (Restart).
        disposeCurrentBoard(boardRef);

        LevelVisualTheme visualTheme = level.getVisualTheme();
        MatchModifiers modifiers = shop.createModifiers(progress);
        GameBoard board = createGameBoard(level, difficulty, modifiers);
        boardRef[0] = board;

        // Only the plants chosen on the seed screen can be used in this match.
        List<PlantType> loadout = progress.getLastLoadout().isEmpty()
                ? List.of(PlantType.values())
                : progress.getLastLoadout();
        board.setAllowedPlants(loadout);

        ScoreTracker scoreTracker = new ScoreTracker();
        board.addGameEventListener(scoreTracker);
        board.addGameEventListener(soundManager);
        // Anonymous class: an object of an unnamed class that implements the interface on the spot.
        // (A lambda is not possible here: GameEventListener has several methods.)
        board.addGameEventListener(new GameEventListener() {
            @Override
            public void onGameWon() {
                handleLevelWon(level, board, scoreTracker, hud);
            }
        });

        configureBackground(globalBg, visualTheme.getBackgroundPath(), designWidth, designHeight);
        hud.applyLevelTheme(visualTheme);
        hud.setWaveCount(board.getTotalWaves());
        hud.showLevelName(level.getDisplayName());
        hud.setNextLevelAvailable(false);
        hud.showResources(board.getSunPoints(), board.getWaterPoints());
        hud.resetGameplayUi();
        hud.setLoadout(loadout);
        hud.resetPlantSelection(board);
        hud.setupPlantButtons(boardRef);
        hud.refreshPlantCosts(board);

        VBox gameLayout = buildGameLayout(board, hud, designWidth, designHeight);
        contentLayer.getChildren().setAll(gameLayout);
        return scoreTracker;
    }

    /** Campaign rewards: coins, best score, unlock the next level. The AutoSaver writes it to disk. */
    private void handleLevelWon(Level level, GameBoard board, ScoreTracker scoreTracker, GameHud hud) {
        int coins = level.getCoinReward();
        int finalScore = scoreTracker.getFinalScore(board.getSunPoints());

        progress.addCoins(coins);
        boolean newRecord = progress.submitScore(level.getId(), finalScore);

        Optional<Level> nextLevel = catalog.getNextLevel(level);
        nextLevel.ifPresent(next -> progress.unlockUpTo(next.getType(), next.getNumber()));

        hud.setNextLevelAvailable(nextLevel.isPresent());
        hud.showScore(finalScore);
        hud.showWinSummary("+" + coins + " coins     Score: " + finalScore
                + (newRecord ? "     NEW RECORD!" : "     Best: " + progress.getBestScore(level.getId())));
    }

    private void disposeCurrentBoard(GameBoard[] boardRef) {
        gameLoop.stop();
        if (boardRef[0] != null) {
            boardRef[0].dispose();
            boardRef[0] = null;
        }
    }

    private Rectangle createBattlefieldTint(Level level, double width, double height) {
        LevelVisualTheme theme = level.getVisualTheme();

        if (!theme.hasBattlefieldTint()) {
            return null;
        }

        Rectangle tint = new Rectangle(width, height);
        tint.setFill(Color.web(theme.getBattlefieldTintColor(), theme.getBattlefieldTintOpacity()));
        tint.setMouseTransparent(true);
        return tint;
    }

    private Pane createAtmosphereLayer(Level level, double width, double height) {
        LevelVisualTheme theme = level.getVisualTheme();

        if (!theme.hasAtmosphereMist()) {
            return null;
        }

        Pane atmosphereLayer = new Pane();
        atmosphereLayer.setPrefSize(width, height);
        atmosphereLayer.setMouseTransparent(true);

        Ellipse upperMist = createMistEllipse(
                theme,
                width * 0.34,
                height * 0.20,
                width * 0.34,
                height * 0.10
        );
        Ellipse lowerMist = createMistEllipse(
                theme,
                width * 0.72,
                height * 0.63,
                width * 0.28,
                height * 0.09
        );
        Ellipse centerMist = createMistEllipse(
                theme,
                width * 0.53,
                height * 0.40,
                width * 0.22,
                height * 0.07
        );

        atmosphereLayer.getChildren().addAll(upperMist, lowerMist, centerMist);
        return atmosphereLayer;
    }

    private void showScreen(Pane contentLayer, ImageView globalBg, String backgroundPath, Node screen) {
        configureBackground(globalBg, backgroundPath, contentLayer.getPrefWidth(), contentLayer.getPrefHeight());
        contentLayer.getChildren().setAll(screen);
    }

    private void configureBackground(ImageView backgroundView, String backgroundPath, double width, double height) {
        backgroundView.setImage(ImageAssets.load(backgroundPath));
        backgroundView.setFitWidth(width);
        backgroundView.setFitHeight(height);
        backgroundView.setPreserveRatio(false);
        backgroundView.setMouseTransparent(true);
    }

    private Ellipse createMistEllipse(LevelVisualTheme theme, double centerX, double centerY, double radiusX, double radiusY) {
        Ellipse mist = new Ellipse(centerX, centerY, radiusX, radiusY);
        mist.setFill(Color.web(theme.getAtmosphereMistColor(), theme.getAtmosphereMistOpacity()));
        mist.setEffect(new GaussianBlur(theme.getAtmosphereMistBlurRadius()));
        mist.setMouseTransparent(true);
        return mist;
    }

    /**
     * Scales and centers the whole game world together.
     * This keeps background, board, plants, zombies, and UI aligned.
     */
    private void updateScale(Scene scene, Group gameGroup, double designWidth, double designHeight) {
        double scaleX = scene.getWidth() / designWidth;
        double scaleY = scene.getHeight() / designHeight;

        // Use the smaller scale so the whole game fits without distortion
        double scale = Math.min(scaleX, scaleY);

        gameGroup.setScaleX(scale);
        gameGroup.setScaleY(scale);

        // Center the scaled game world in the window
        gameGroup.setLayoutX((scene.getWidth() - designWidth * scale) / 2);
        gameGroup.setLayoutY((scene.getHeight() - designHeight * scale) / 2);
    }

    // Dependency Inversion: GameApp (the client) decides which helper objects
    // the match uses and injects them into GameBoard through its constructor.
    // To change a helper (e.g. a short demo wave list), only this method changes.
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
        // The waves now come from the level file instead of one fixed list.
        WaveManager waveManager = new WaveManager(
                level.getWaves(),
                settings.getSpawnIntervalMultiplier()
        );
        CageAbility cage = new CageAbility(modifiers.getCageTrapSeconds());

        return new GameBoard(level, chosenDifficulty, resources, waveManager, cage, modifiers);
    }

    private static Label createSaveStatusLabel() {
        Label label = new Label("");
        label.setStyle(
                "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;" +
                "-fx-background-color: rgba(0,0,0,0.6); -fx-background-radius: 10; -fx-padding: 6 14 6 14;"
        );
        label.setTranslateX(-20);
        label.setTranslateY(-16);
        label.setOpacity(0);
        label.setMouseTransparent(true);
        return label;
    }

    /** Runs on the JavaFX thread (the AutoSaver uses Platform.runLater to get here). */
    private static void showSaveStatus(Label label, String message) {
        label.setText(message);
        FadeTransition fade = new FadeTransition(Duration.seconds(2.5), label);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setDelay(Duration.seconds(1.0));
        label.setOpacity(1.0);
        fade.playFromStart();
    }
}
