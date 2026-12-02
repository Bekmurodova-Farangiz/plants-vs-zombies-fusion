package pvz.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import pvz.level.LevelVisualTheme;
import pvz.model.game.CageAbility;
import pvz.model.game.Difficulty;
import pvz.model.game.GameBoard;
import pvz.model.game.GameState;
import pvz.model.plant.PlantType;
import pvz.util.ImageAssets;

/**
 * The in-game HUD (heads-up display): resource counters, plant cards, wave progress,
 * pause / resume / menu buttons and the win / game-over overlays.
 *
 * Single Responsibility: this class only builds the HUD widgets and keeps them in sync
 * with the GameBoard. GameApp keeps the application lifecycle (window, screens, matches).
 * Composition: GameApp HAS a GameHud instead of passing ~30 widgets around as parameters.
 * Information hiding: all widgets are private; GameApp only gets what it needs.
 *
 * Open/Closed: the plant cards are built by looping over PlantType.values(),
 * so a new plant type gets its card automatically (no new field, no new line here).
 */
public final class GameHud {

    private static final String CAGE_CARD_ID = "CageAbility";
    private static final String CAGE_IMAGE_PATH = "/assets/cage.png";
    private static final String SHOVEL_CARD_ID = "Shovel";
    private static final String SHOVEL_IMAGE_PATH = "/assets/shovel.png";
    private static final double FLAG_BAR_WIDTH = 170;

    private final ImageView sunStorageIcon;
    private final Label sunLabel;
    private final HBox sunBox;
    private final ImageView waterStorageIcon;
    private final Label waterLabel;
    private final HBox waterBox;
    private final ProgressBar waveProgressBar;
    private final List<Label> flags = new ArrayList<>();
    private final HBox flagBar;
    private final Label levelNameLabel;
    private final Label scoreLabel;
    private final Button restartButton;
    private final Button gameOverMenuButton;
    private final VBox gameOverOverlay;
    private final Label winLabel;
    private final Label winSummaryLabel;
    private final Button nextLevelButton;
    private boolean nextLevelAvailable;
    private final Button winRestartButton;
    private final Button winMenuButton;
    private final VBox winOverlay;
    private final Button pauseButton;
    private final Button resumeButton;
    private final Button mainMenuButton;
    // One card per PlantType. EnumMap keeps them in the enum's order.
    private final Map<PlantType, PlantCard> plantCards = new EnumMap<>(PlantType.class);
    private final PlantCard cageCard;
    private final PlantCard shovelCard;
    private final VBox waveBox;
    private final HBox plantPanel;
    private final HBox topBar;

    public GameHud(LevelVisualTheme menuTheme, double designWidth, double designHeight) {
        // Resource counters (sun, water)
        sunStorageIcon = new ImageView(ImageAssets.load("/assets/sun.png"));
        sunStorageIcon.setFitWidth(120);
        sunStorageIcon.setFitHeight(120);
        sunStorageIcon.setPreserveRatio(true);

        sunLabel = new Label("" + Difficulty.MEDIUM.getSettings().getStartingSun());
        sunLabel.setStyle(menuTheme.getSunLabelStyle());

        sunBox = new HBox(sunStorageIcon, sunLabel);
        sunBox.setSpacing(6);
        sunBox.setAlignment(Pos.CENTER_LEFT);
        sunBox.setStyle(menuTheme.getResourceBoxStyle());

        waterStorageIcon = new ImageView(ImageAssets.load("/assets/water.png"));
        waterStorageIcon.setFitWidth(120);
        waterStorageIcon.setFitHeight(130);
        waterStorageIcon.setPreserveRatio(true);

        waterLabel = new Label("" + Difficulty.MEDIUM.getSettings().getStartingWater());
        waterLabel.setStyle(menuTheme.getWaterLabelStyle());

        waterBox = new HBox(waterStorageIcon, waterLabel);
        waterBox.setSpacing(6);
        waterBox.setAlignment(Pos.CENTER_LEFT);
        waterBox.setStyle(menuTheme.getResourceBoxStyle());

        waveProgressBar = new ProgressBar(0);
        waveProgressBar.setPrefWidth(180);
        waveProgressBar.setStyle(menuTheme.getWaveProgressBarStyle());

        // One flag per wave. Levels have different wave counts, so setWaveCount() rebuilds them.
        flagBar = new HBox();
        flagBar.setAlignment(Pos.CENTER_LEFT);
        setWaveCount(3);

        levelNameLabel = new Label("");
        levelNameLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: white;");

        scoreLabel = new Label("Score: 0");
        scoreLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #ffe680;");

        ImageView gameOverImage = new ImageView(ImageAssets.load("/assets/Gameover.png"));
        gameOverImage.setFitWidth(620);
        gameOverImage.setPreserveRatio(true);

        restartButton = new Button("Restart");
        restartButton.setStyle(
                "-fx-font-size: 28px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-color: #f2d25c;" +
                "-fx-text-fill: #1f1605;" +
                "-fx-background-radius: 18;" +
                "-fx-padding: 14 40 14 40;"
        );

        gameOverMenuButton = new Button("Menu");
        gameOverMenuButton.setStyle(
                "-fx-font-size: 22px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-color: rgba(255,255,255,0.92);" +
                "-fx-text-fill: #1d1d1d;" +
                "-fx-background-radius: 18;" +
                "-fx-padding: 12 34 12 34;"
        );

        gameOverOverlay = new VBox(gameOverImage, restartButton, gameOverMenuButton);
        gameOverOverlay.setAlignment(Pos.CENTER);
        gameOverOverlay.setSpacing(24);
        gameOverOverlay.setPrefSize(designWidth, designHeight);
        gameOverOverlay.setStyle("-fx-background-color: transparent;");
        gameOverOverlay.setVisible(false);
        gameOverOverlay.setMouseTransparent(true);
        //shifts everything upward visually
        gameOverOverlay.setTranslateY(-190);

        winLabel = new Label("YOU WON THE GAME!");
        winLabel.setStyle("-fx-font-size: 42px; -fx-text-fill: gold; -fx-font-weight: bold;");
        winLabel.setVisible(false);

        winSummaryLabel = new Label("");
        winSummaryLabel.setStyle(
                "-fx-font-size: 22px; -fx-text-fill: white; -fx-font-weight: bold;" +
                "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 14; -fx-padding: 10 22 10 22;"
        );

        nextLevelButton = new Button("Next Level");
        nextLevelButton.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold; -fx-background-color: #7bd65a;" +
                "-fx-text-fill: #10300a; -fx-background-radius: 16; -fx-padding: 10 30 10 30;"
        );
        nextLevelButton.setFocusTraversable(false);
        nextLevelButton.setVisible(false);

        winRestartButton = new Button("Restart");
        winRestartButton.setStyle("-fx-font-size: 18px;");
        winRestartButton.setVisible(false);

        winMenuButton = createIconButton("/assets/menu_icon.png", 55);
        winMenuButton.setVisible(false);

        winOverlay = new VBox(winLabel, winSummaryLabel, nextLevelButton, winRestartButton, winMenuButton);
        winOverlay.setSpacing(18);
        winOverlay.setAlignment(Pos.CENTER);
        winOverlay.setVisible(false);

        pauseButton = createIconButton("/assets/pause_icon.png", 100);

        resumeButton = createIconButton("/assets/resume_icon.png", 100);
        resumeButton.setVisible(false);

        mainMenuButton = createIconButton("/assets/menu_icon.png", 100);

        pauseButton.setFocusTraversable(false);
        resumeButton.setFocusTraversable(false);
        mainMenuButton.setFocusTraversable(false);
        restartButton.setFocusTraversable(false);
        gameOverMenuButton.setFocusTraversable(false);

        for (PlantType type : PlantType.values()) {
            plantCards.put(type, createPlantCard(type));
        }
        shovelCard = new PlantCard(SHOVEL_CARD_ID, SHOVEL_IMAGE_PATH, "Shovel");
        cageCard = new PlantCard(
                CAGE_CARD_ID,
                CAGE_IMAGE_PATH,
                CageAbility.SUN_COST,
                CageAbility.WATER_COST
        );

        // Default selected style
        plantCards.get(PlantType.PEA_SHOOTER).setSelected(true);

        // Top bar shown during gameplay
        waveBox = new VBox(levelNameLabel, waveProgressBar, flagBar, scoreLabel);
        waveBox.setSpacing(4);
        waveBox.setStyle(menuTheme.getWaveBoxStyle());
        waveBox.setPrefWidth(240);

        Pane spacer = new Pane();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        StackPane pauseResumeSlot = new StackPane(pauseButton, resumeButton);
        pauseResumeSlot.setPrefWidth(50);
        pauseResumeSlot.setPrefHeight(50);
        
        plantPanel = new HBox();
        plantPanel.getChildren().addAll(plantCards.values());
        plantPanel.getChildren().addAll(cageCard, shovelCard);

        plantPanel.setSpacing(4);
        plantPanel.setAlignment(Pos.CENTER_LEFT);

        plantPanel.setStyle(menuTheme.getPlantPanelStyle());

        topBar = new HBox(
                sunBox,
                waterBox,
                plantPanel,
                spacer,
                pauseResumeSlot,
                mainMenuButton
        );
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setSpacing(12);
        topBar.setPadding(new Insets(10, 0, 0, 20));

    }

    // ---------- what GameApp needs to place on screen or attach actions to ----------

    public HBox getTopBar() {
        return topBar;
    }

    public VBox getWaveBox() {
        return waveBox;
    }

    public VBox getGameOverOverlay() {
        return gameOverOverlay;
    }

    public VBox getWinOverlay() {
        return winOverlay;
    }

    public Button getPauseButton() {
        return pauseButton;
    }

    public Button getResumeButton() {
        return resumeButton;
    }

    public Button getMainMenuButton() {
        return mainMenuButton;
    }

    public Button getRestartButton() {
        return restartButton;
    }

    public Button getGameOverMenuButton() {
        return gameOverMenuButton;
    }

    public Button getWinRestartButton() {
        return winRestartButton;
    }

    public Button getWinMenuButton() {
        return winMenuButton;
    }

    public Button getNextLevelButton() {
        return nextLevelButton;
    }

    /**
     * Shows only the plants chosen on the seed screen (in the chosen order),
     * followed by the two tools (cage and shovel) that are always there.
     */
    public void setLoadout(List<PlantType> loadout) {
        plantPanel.getChildren().clear();

        for (PlantType type : loadout) {
            plantPanel.getChildren().add(plantCards.get(type));
        }
        plantPanel.getChildren().addAll(cageCard, shovelCard);
    }

    // ---------- keeping the HUD in sync with the game ----------

    /** Called every frame: copies the board's current state into the HUD. */
    public void update(GameBoard board) {
        int currentWave = board.getCurrentWave();
        GameState gameState = board.getGameState();
        boolean isLost = gameState == GameState.LOST;
        boolean isWon = gameState == GameState.WON;
        boolean isPaused = gameState == GameState.PAUSED;
        LevelVisualTheme activeTheme = board.getLevel().getVisualTheme();

        updateFlagStyles(activeTheme, currentWave);
        showResources(board.getSunPoints(), board.getWaterPoints());
        for (Map.Entry<PlantType, PlantCard> entry : plantCards.entrySet()) {
            entry.getValue().setOnCooldown(board.getRemainingCooldownMillis(entry.getKey()) > 0);
        }
        cageCard.setOnCooldown(board.getRemainingCageCooldownMillis() > 0);
        syncSelectionState(board);
        waveProgressBar.setProgress(board.getWaveProgress());

        gameOverOverlay.setVisible(isLost);
        gameOverOverlay.setMouseTransparent(!isLost);

        winOverlay.setVisible(isWon);
        winLabel.setVisible(isWon);
        winSummaryLabel.setVisible(isWon);
        nextLevelButton.setVisible(isWon && nextLevelAvailable);
        winRestartButton.setVisible(isWon);
        winMenuButton.setVisible(isWon);

        pauseButton.setVisible(gameState == GameState.RUNNING);
        resumeButton.setVisible(isPaused);
        mainMenuButton.setVisible(!isLost && !isWon);
    }

    /** Builds one flag per wave of the current level. */
    public void setWaveCount(int waveCount) {
        int count = Math.max(1, waveCount);
        flags.clear();

        for (int i = 0; i < count; i++) {
            flags.add(new Label("⚑"));
        }

        flagBar.getChildren().setAll(flags);
        // Spread the flags over the same width as the progress bar.
        flagBar.setSpacing(count > 1 ? (FLAG_BAR_WIDTH - count * 15) / (count - 1) : 0);
    }

    public void showLevelName(String name) {
        levelNameLabel.setText(name);
    }

    public void showScore(int score) {
        scoreLabel.setText("Score: " + score);
    }

    /** Text under "YOU WON" (coins, score, record). */
    public void showWinSummary(String summary) {
        winSummaryLabel.setText(summary);
    }

    public void setNextLevelAvailable(boolean available) {
        nextLevelAvailable = available;
    }

    /** Shows the real sun price on each card (upgrades can make a plant cheaper). */
    public void refreshPlantCosts(GameBoard board) {
        for (Map.Entry<PlantType, PlantCard> entry : plantCards.entrySet()) {
            entry.getValue().setSunCost(board.getSunCost(entry.getKey()));
        }
    }

    public void showResources(int sunPoints, int waterPoints) {
        sunLabel.setText("" + sunPoints);
        waterLabel.setText("" + waterPoints);
    }

    /** Pause button visible, resume hidden. */
    public void showRunningControls() {
        pauseButton.setVisible(true);
        resumeButton.setVisible(false);
    }

    /** Resume button visible, pause hidden. */
    public void showPausedControls() {
        pauseButton.setVisible(false);
        resumeButton.setVisible(true);
    }

    /** Hides the overlays and restores the buttons before going back to the menu. */
    public void resetForMenu() {
        showRunningControls();
        mainMenuButton.setVisible(true);
        winOverlay.setVisible(false);
        gameOverOverlay.setVisible(false);
        gameOverOverlay.setMouseTransparent(true);
    }

    /** Puts every HUD element back in its starting state for a new match. */
    public void resetGameplayUi() {
        restartButton.setVisible(true);
        gameOverOverlay.setVisible(false);
        gameOverOverlay.setMouseTransparent(true);
        showRunningControls();
        mainMenuButton.setVisible(true);
        winOverlay.setVisible(false);
    }

    public void applyLevelTheme(LevelVisualTheme theme) {
        sunBox.setStyle(theme.getResourceBoxStyle());
        waterBox.setStyle(theme.getResourceBoxStyle());
        sunLabel.setStyle(theme.getSunLabelStyle());
        waterLabel.setStyle(theme.getWaterLabelStyle());
        sunStorageIcon.setEffect(createResourceCounterEffect(theme));
        waterStorageIcon.setEffect(createResourceCounterEffect(theme));
        sunLabel.setEffect(createResourceCounterEffect(theme));
        waterLabel.setEffect(createResourceCounterEffect(theme));
        plantPanel.setStyle(theme.getPlantPanelStyle());
        waveBox.setStyle(theme.getWaveBoxStyle());
        waveProgressBar.setStyle(theme.getWaveProgressBarStyle());
        updateFlagStyles(theme, 0);
        showScore(0);
    }

    public void resetPlantSelection(GameBoard board) {
        // Select the first plant card on the bar (the first plant the player chose).
        PlantType first = PlantType.PEA_SHOOTER;
        // The bar shows the cards in the player's order, so the first plant card found wins.
        for (javafx.scene.Node child : plantPanel.getChildren()) {
            PlantType type = plantTypeOfCard(child);
            if (type != null) {
                first = type;
                break;
            }
        }
        board.setSelectedPlantType(first);
        syncSelectionState(board);
    }

    /**
     * Connects the plant cards to the current board.
     * boardRef always points to the match in progress, so the cards keep working after Restart.
     */
    public void setupPlantButtons(GameBoard[] boardRef) {
        for (Map.Entry<PlantType, PlantCard> entry : plantCards.entrySet()) {
            connectPlantCard(entry.getValue(), entry.getKey(), boardRef);
        }

        shovelCard.setOnMouseClicked(e -> {
            if (boardRef[0] != null) {
                // Click again to put the shovel away.
                if (boardRef[0].isShovelModeActive()) {
                    boardRef[0].deactivateShovelMode();
                } else {
                    boardRef[0].activateShovelMode();
                }
                syncSelectionState(boardRef[0]);
            }
        });

        cageCard.setOnMouseClicked(e -> {
            if (boardRef[0] != null) {
                boardRef[0].activateCageMode();
                syncSelectionState(boardRef[0]);
            }
        });
    }

    // ---------- private helpers ----------

    /** Finds which PlantType a card on the bar belongs to (null for the shovel/cage cards). */
    private PlantType plantTypeOfCard(javafx.scene.Node node) {
        for (Map.Entry<PlantType, PlantCard> entry : plantCards.entrySet()) {
            if (entry.getValue() == node) {
                return entry.getKey();
            }
        }
        return null;
    }

    private void connectPlantCard(PlantCard card, PlantType type, GameBoard[] boardRef) {
        card.setOnMouseClicked(e -> {
            if (boardRef[0] != null) {
                boardRef[0].setSelectedPlantType(type);
                syncSelectionState(boardRef[0]);
            }
        });
    }

    private void syncSelectionState(GameBoard board) {
        boolean cageSelected = board != null && board.isCageModeActive();
        boolean shovelSelected = board != null && board.isShovelModeActive();
        boolean toolSelected = cageSelected || shovelSelected;
        PlantType selectedPlantType = board != null ? board.getSelectedPlantType() : null;

        for (Map.Entry<PlantType, PlantCard> entry : plantCards.entrySet()) {
            entry.getValue().setSelected(!toolSelected && selectedPlantType == entry.getKey());
        }
        cageCard.setSelected(cageSelected);
        shovelCard.setSelected(shovelSelected);
    }

    private void updateFlagStyles(LevelVisualTheme theme, int currentWave) {
        for (int i = 0; i < flags.size(); i++) {
            boolean reached = currentWave >= i + 1;
            flags.get(i).setStyle(reached ? theme.getActiveFlagStyle() : theme.getInactiveFlagStyle());
        }
    }

    private DropShadow createResourceCounterEffect(LevelVisualTheme theme) {
        if (!theme.hasResourceEffect()) {
            return null;
        }

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web(theme.getResourceEffectColor(), theme.getResourceEffectOpacity()));
        shadow.setRadius(theme.getResourceEffectRadius());
        shadow.setSpread(0.22);
        return shadow;
    }

    // Divide and conquer: one helper builds every plant card (written once, reused for each PlantType).
    static PlantCard createPlantCard(PlantType type) {
        return new PlantCard(
                type.getIdentifier(),
                type.getImagePath(),
                type.getSunCost(),
                type.getWaterCost()
        );
    }

    // Divide and conquer: one helper builds every round image button (pause, resume, menu).
    private static Button createIconButton(String imagePath, double size) {
        ImageView icon = new ImageView(ImageAssets.load(imagePath));
        icon.setFitWidth(size);
        icon.setFitHeight(size);

        Button button = new Button();
        button.setGraphic(icon);
        button.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        return button;
    }
}
