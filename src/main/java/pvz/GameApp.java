package pvz;

import javafx.application.Application;
import javafx.stage.Stage;

import pvz.audio.SoundEffect;
import pvz.audio.SoundManager;
import pvz.level.Level;
import pvz.level.LevelCatalog;
import pvz.level.LevelType;
import pvz.level.Levels;
import pvz.minigame.MiniGameContext;
import pvz.persistence.AutoSaver;
import pvz.persistence.GameProgress;
import pvz.persistence.SaveManager;
import pvz.shop.Shop;
import pvz.ui.AlmanacPage;
import pvz.ui.GameHud;
import pvz.ui.GameWindow;
import pvz.ui.LevelSelectPage;
import pvz.ui.MenuPage;
import pvz.ui.MiniGamesPage;
import pvz.ui.ScreenNavigator;
import pvz.ui.SeedSelectPage;
import pvz.ui.SettingsPage;
import pvz.ui.ShopPage;
import pvz.util.GameLogger;

/**
 * The JavaFX application: the "composition root" of the game.
 * It creates the long-lived objects (save file, autosave thread, sound, shop, levels,
 * pages, window, match controller) and connects the menu buttons to them.
 *
 * It does not build the battle screen or run a match itself any more:
 * GameWindow = the window and its scaling, ScreenNavigator = switching screens,
 * GameScreenBuilder = the battle screen, MatchController = one match.
 */
public class GameApp extends Application {

    private static final long AUTOSAVE_INTERVAL_MILLIS = 5_000;

    // Long-lived services, created once in start() and closed in stop().
    private GameProgress progress;
    private SaveManager saveManager;
    private AutoSaver autoSaver;
    private SoundManager soundManager;
    private Shop shop;
    private LevelCatalog catalog;
    private MatchController match;

    // The level chosen on the level screen (played after the seed screen, and on Restart).
    private Level selectedLevel;

    @Override
    public void start(Stage stage) {
        try {
            createServices();

            GameWindow window = new GameWindow();
            ScreenNavigator screens = window.getScreens();
            Level menuLevel = Levels.create(LevelType.DAY);
            String menuBackground = menuLevel.getBackgroundPath();

            // Pages
            MenuPage menu = new MenuPage();
            SettingsPage settingsPage = new SettingsPage();
            LevelSelectPage levelSelectPage = new LevelSelectPage(catalog, progress);
            ShopPage shopPage = new ShopPage(shop, progress);
            AlmanacPage almanacPage = new AlmanacPage();
            SeedSelectPage seedSelectPage = new SeedSelectPage();
            MiniGamesPage miniGamesPage = new MiniGamesPage(shop.getMiniGames(), progress);
            // Menu and settings fill the game world so their centred alignment works.
            menu.setPrefSize(GameWindow.DESIGN_WIDTH, GameWindow.DESIGN_HEIGHT);
            settingsPage.setPrefSize(GameWindow.DESIGN_WIDTH, GameWindow.DESIGN_HEIGHT);

            // The whole HUD (counters, plant cards, buttons, overlays) lives in its own class.
            GameHud hud = new GameHud(menuLevel.getVisualTheme(), GameWindow.DESIGN_WIDTH, GameWindow.DESIGN_HEIGHT);
            match = new MatchController(hud, screens, shop, progress, catalog, soundManager);

            screens.show(menu, menuBackground);

            // Background thread that saves the progress file every few seconds (only if something changed).
            autoSaver = new AutoSaver(progress, saveManager, AUTOSAVE_INTERVAL_MILLIS, window::showSaveStatus);
            autoSaver.start();

            // ---- Main menu ----
            menu.getDayModeButton().setOnAction(e -> {
                levelSelectPage.showTrack(LevelType.DAY);
                screens.show(levelSelectPage, menuBackground);
            });
            menu.getNightModeButton().setOnAction(e -> {
                levelSelectPage.showTrack(LevelType.NIGHT);
                screens.show(levelSelectPage, Levels.create(LevelType.NIGHT).getBackgroundPath());
            });
            menu.getShopButton().setOnAction(e -> {
                shopPage.refresh();
                screens.show(shopPage, menuBackground);
            });
            menu.getMiniGamesButton().setOnAction(e -> {
                miniGamesPage.refresh();
                screens.show(miniGamesPage, menuBackground);
            });
            menu.getAlmanacButton().setOnAction(e -> screens.show(almanacPage, menuBackground));
            menu.getSettingsButton().setOnAction(e -> screens.show(settingsPage, menuBackground));
            menu.getQuitButton().setOnAction(e -> stage.close());

            // ---- Level choice -> "Choose your plants" -> the match ----
            levelSelectPage.setOnLevelChosen(level -> openSeedSelect(level, seedSelectPage, screens));
            levelSelectPage.getBackButton().setOnAction(e -> screens.show(menu, menuBackground));

            seedSelectPage.setOnStart(loadout -> {
                progress.setLastLoadout(loadout); // remembered (and saved) for next time
                soundManager.play(SoundEffect.CLICK);
                match.startMatch(selectedLevel, settingsPage.getSelectedDifficulty());
            });
            seedSelectPage.getBackButton().setOnAction(e -> {
                levelSelectPage.refresh();
                screens.show(levelSelectPage, selectedLevel.getBackgroundPath());
            });

            // ---- Shop, mini games, almanac, settings ----
            shopPage.setOnPurchase(() -> soundManager.play(SoundEffect.COIN));
            shopPage.getBackButton().setOnAction(e -> screens.show(menu, menuBackground));

            miniGamesPage.getBackButton().setOnAction(e -> screens.show(menu, menuBackground));
            miniGamesPage.setOnPlay(game -> {
                Runnable backToList = () -> {
                    miniGamesPage.refresh();
                    screens.show(miniGamesPage, menuBackground);
                };
                // The mini game only knows this context object, never GameApp itself.
                MiniGameContext context = new MiniGameContext(soundManager, progress, score -> {
                    progress.addCoins(game.coinsForScore(score));
                    progress.submitScore(game.getBestScoreKey(), score);
                }, backToList);
                screens.setContent(game.launch(context));
            });

            almanacPage.getBackButton().setOnAction(e -> screens.show(menu, menuBackground));
            settingsPage.getBackButton().setOnAction(e -> screens.show(menu, menuBackground));
            connectSettings(settingsPage);

            // ---- Buttons of the match screen ----
            hud.getPauseButton().setOnAction(e -> match.pause());
            hud.getResumeButton().setOnAction(e -> match.resume());
            hud.getRestartButton().setOnAction(e -> {
                if (selectedLevel != null) {
                    match.startMatch(selectedLevel, settingsPage.getSelectedDifficulty());
                }
            });
            hud.getWinRestartButton().setOnAction(e -> hud.getRestartButton().fire());
            hud.getNextLevelButton().setOnAction(e -> {
                if (selectedLevel != null) {
                    catalog.getNextLevel(selectedLevel).ifPresent(next -> {
                        match.dispose();
                        hud.resetForMenu();
                        openSeedSelect(next, seedSelectPage, screens);
                    });
                }
            });

            // The three "back to menu" buttons (top bar, win screen, game-over screen) do the same thing.
            Runnable returnToMenu = () -> {
                match.dispose();
                hud.resetForMenu();
                screens.show(menu, menuBackground);
            };
            hud.getMainMenuButton().setOnAction(e -> returnToMenu.run());
            hud.getWinMenuButton().setOnAction(e -> returnToMenu.run());
            hud.getGameOverMenuButton().setOnAction(e -> returnToMenu.run());

            stage.setTitle("Plantz Vs Zombiie Fusion");
            stage.setScene(window.getScene());
            stage.setFullScreen(true);          // opens the game in full screen
            stage.setFullScreenExitHint("");    // removes the default JavaFX message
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
        if (match != null) {
            match.dispose();
        }
        if (autoSaver != null) {
            autoSaver.stop();
        }
        if (soundManager != null) {
            soundManager.shutdown();
        }
    }

    /** Save file, sound, shop and levels: the services that live as long as the game. */
    private void createServices() {
        saveManager = new SaveManager(SaveManager.defaultSaveFile());
        progress = saveManager.load();
        soundManager = new SoundManager();
        soundManager.setVolume(progress.getVolume());
        soundManager.setMuted(progress.isMuted());
        shop = new Shop();
        catalog = LevelCatalog.loadDefault();
    }

    /** Choosing a level first opens the "Choose your plants" screen. */
    private void openSeedSelect(Level level, SeedSelectPage seedSelectPage, ScreenNavigator screens) {
        selectedLevel = level;
        seedSelectPage.show(level, progress.getLastLoadout(), shop.createModifiers(progress));
        screens.show(seedSelectPage, level.getBackgroundPath());
    }

    /** Settings are loaded from the save file and written back when they change. */
    private void connectSettings(SettingsPage settingsPage) {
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
    }
}
