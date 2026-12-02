package pvz.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import pvz.level.Level;
import pvz.model.game.Wave;
import pvz.model.plant.PlantType;
import pvz.model.zombie.ZombieType;
import pvz.shop.MatchModifiers;
import pvz.util.ImageAssets;

/**
 * "Choose your plants" screen, shown after picking a level and before the match.
 *
 * The player clicks plants in the big panel to put them into the slots at the top
 * (at most MAX_SLOTS). Clicking a plant in a slot takes it out again.
 * "Let's Rock!" starts the level with ONLY the chosen plants on the plant bar.
 *
 * Like the other pages this is only the VIEW: what happens on start is decided by
 * GameApp through the Consumer<List<PlantType>> callback.
 */
public class SeedSelectPage extends VBox {

    // 10 slots so there is room when more plants are added later.
    public static final int MAX_SLOTS = 10;
    private static final int GRID_COLUMNS = 8;

    private static final double PACKET_WIDTH = 104;
    private static final double PACKET_HEIGHT = 132;
    private static final double PACKET_IMAGE_SIZE = 70;
    private static final double COST_ICON_SIZE = 20;
    private static final String WOOD_PANEL_STYLE =
            "-fx-background-color: linear-gradient(to bottom, #8a4b1f, #5e3013);" +
            "-fx-background-radius: 18; -fx-border-radius: 18;" +
            "-fx-border-color: #c9772f; -fx-border-width: 4;";
    private static final String PACKET_STYLE =
            "-fx-background-color: linear-gradient(to bottom, #f4ffe9, #b9e59c);" +
            "-fx-background-radius: 10; -fx-border-radius: 10;" +
            "-fx-border-color: #4f7a2c; -fx-border-width: 2; -fx-cursor: hand;";
    private static final String EMPTY_SLOT_STYLE =
            "-fx-background-color: rgba(0,0,0,0.30); -fx-background-radius: 10;" +
            "-fx-border-color: rgba(255,220,170,0.35); -fx-border-radius: 10; -fx-border-width: 2;";

    private final Label titleLabel;
    private final Label infoLabel;
    private final Label slotsTitle;
    private final HBox slotRow;
    private final FlowPane plantGrid;
    private final FlowPane zombieList;
    private final Button startButton;
    private final Button backButton;
    private final List<PlantType> chosen = new ArrayList<>();
    private final Map<PlantType, Integer> sunCosts = new EnumMap<>(PlantType.class);
    private Consumer<List<PlantType>> onStart;

    public SeedSelectPage() {
        titleLabel = new Label("Choose your plants");
        titleLabel.setStyle(
                "-fx-font-size: 40px; -fx-font-weight: bold;" +
                "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 16, 0.4, 0, 5);"
        );

        infoLabel = new Label();
        infoLabel.setStyle(
                "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;" +
                "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 12; -fx-padding: 6 18 6 18;"
        );

        // Top: the chosen slots (like the plant bar you will have in the match).
        slotRow = new HBox(10);
        slotRow.setAlignment(Pos.CENTER_LEFT);
        slotsTitle = createPanelTitle("");
        VBox slotPanel = new VBox(8, slotsTitle, slotRow);
        slotPanel.setPadding(new Insets(12, 18, 14, 18));
        slotPanel.setStyle(WOOD_PANEL_STYLE);
        slotPanel.setMaxWidth(Region.USE_PREF_SIZE);

        // Middle: every plant that exists (loop over the enum -> new plants appear automatically).
        plantGrid = new FlowPane(12, 12);
        plantGrid.setPrefWrapLength(GRID_COLUMNS * (PACKET_WIDTH + 12));
        plantGrid.setAlignment(Pos.TOP_LEFT);
        VBox gridPanel = new VBox(8, createPanelTitle("All plants - click to choose"), plantGrid);
        gridPanel.setPadding(new Insets(12, 18, 18, 18));
        gridPanel.setStyle(WOOD_PANEL_STYLE);
        gridPanel.setPrefWidth(GRID_COLUMNS * (PACKET_WIDTH + 12) + 40);
        gridPanel.setMinHeight(340);

        // Right: which zombies this level has.
        zombieList = new FlowPane(6, 6);
        zombieList.setPrefWrapLength(260);
        VBox zombiePanel = new VBox(8, createPanelTitle("Zombies in this level"), zombieList);
        zombiePanel.setPadding(new Insets(12, 18, 18, 18));
        zombiePanel.setStyle(WOOD_PANEL_STYLE);
        zombiePanel.setPrefWidth(300);
        zombiePanel.setMinHeight(340);

        HBox middle = new HBox(20, gridPanel, zombiePanel);
        middle.setAlignment(Pos.CENTER);

        startButton = new Button("Let's Rock!");
        startButton.setStyle(
                "-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #fff3d6;" +
                "-fx-background-color: linear-gradient(to bottom, #b8622a, #7a3a12);" +
                "-fx-background-radius: 14; -fx-border-radius: 14;" +
                "-fx-border-color: #f0b46b; -fx-border-width: 3; -fx-padding: 10 50 10 50;"
        );
        startButton.setFocusTraversable(false);
        startButton.setOnAction(e -> {
            if (onStart != null && !chosen.isEmpty()) {
                onStart.accept(Collections.unmodifiableList(new ArrayList<>(chosen)));
            }
        });

        backButton = MenuPage.createTextMenuButton("Back");

        HBox bottom = new HBox(30, backButton, startButton);
        bottom.setAlignment(Pos.CENTER);

        setAlignment(Pos.CENTER);
        setSpacing(18);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);
        getChildren().addAll(titleLabel, infoLabel, slotPanel, middle, bottom);
    }

    public Button getBackButton() {
        return backButton;
    }

    public void setOnStart(Consumer<List<PlantType>> onStart) {
        this.onStart = onStart;
    }

    /**
     * Prepares the screen for a level.
     * @param previousChoice the plants chosen last time (pre-selected again)
     * @param modifiers      upgrades, so the cards show the real (discounted) price
     */
    public void show(Level level, List<PlantType> previousChoice, MatchModifiers modifiers) {
        infoLabel.setText(level.getDisplayName() + "   |   " + level.getWaves().size() + " waves   |   "
                + level.getCoinReward() + " coins");

        sunCosts.clear();
        for (PlantType type : PlantType.values()) {
            sunCosts.put(type, Math.max(0, type.getSunCost() - modifiers.getSunDiscount(type)));
        }

        chosen.clear();
        for (PlantType type : previousChoice) {
            if (chosen.size() < MAX_SLOTS && !chosen.contains(type)) {
                chosen.add(type);
            }
        }
        if (chosen.isEmpty()) {
            // First time: a sensible starter set.
            chosen.add(PlantType.PEA_SHOOTER);
            chosen.add(PlantType.SUNFLOWER);
            chosen.add(PlantType.WATER_PLANT);
        }

        showZombies(level);
        refresh();
    }

    // ---------- private helpers ----------

    private void toggle(PlantType type) {
        if (chosen.contains(type)) {
            chosen.remove(type);
        } else if (chosen.size() < MAX_SLOTS) {
            chosen.add(type);
        }
        refresh();
    }

    /** Rebuilds the slots and the grid from the "chosen" list (the list is the single source of truth). */
    private void refresh() {
        slotRow.getChildren().clear();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (i < chosen.size()) {
                PlantType type = chosen.get(i);
                slotRow.getChildren().add(createPacket(type, false, () -> toggle(type)));
            } else {
                StackPane emptySlot = new StackPane();
                emptySlot.setPrefSize(PACKET_WIDTH, PACKET_HEIGHT);
                emptySlot.setStyle(EMPTY_SLOT_STYLE);
                slotRow.getChildren().add(emptySlot);
            }
        }

        plantGrid.getChildren().clear();
        for (PlantType type : PlantType.values()) {
            // A plant that is already in a slot is shown greyed out (click it to take it back).
            plantGrid.getChildren().add(createPacket(type, chosen.contains(type), () -> toggle(type)));
        }

        boolean full = chosen.size() >= MAX_SLOTS;
        slotsTitle.setText(full
                ? "Your plants (full) - click one to take it out"
                : "Your plants (" + chosen.size() + " / " + MAX_SLOTS + ")");

        startButton.setDisable(chosen.isEmpty());
    }

    private void showZombies(Level level) {
        Set<ZombieType> types = EnumSet.noneOf(ZombieType.class);
        for (Wave wave : level.getWaves()) {
            for (Map.Entry<ZombieType, Double> entry : wave.getProbabilities().entrySet()) {
                if (entry.getValue() > 0) {
                    types.add(entry.getKey());
                }
            }
        }

        zombieList.getChildren().clear();
        for (ZombieType type : types) {
            ImageView icon = new ImageView(ImageAssets.load(type.getImagePath()));
            icon.setFitWidth(76);
            icon.setFitHeight(76);
            icon.setPreserveRatio(true);

            Label name = new Label(type.getDisplayName());
            name.setStyle("-fx-font-size: 11px; -fx-text-fill: #ffe9c9; -fx-font-weight: bold;");

            VBox box = new VBox(2, icon, name);
            box.setAlignment(Pos.CENTER);
            box.setPrefWidth(82);
            zombieList.getChildren().add(box);
        }
    }

    /** One "seed packet": picture, name and price. */
    private Node createPacket(PlantType type, boolean greyed, Runnable onClick) {
        ImageView image = new ImageView(ImageAssets.load(type.getImagePath()));
        image.setFitWidth(PACKET_IMAGE_SIZE);
        image.setFitHeight(PACKET_IMAGE_SIZE);
        image.setPreserveRatio(true);

        Label name = new Label(type.getDisplayName());
        name.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #2c4214;");

        HBox costs = new HBox(3,
                costIcon("/assets/sun.png"), costLabel(sunCosts.getOrDefault(type, type.getSunCost())),
                costIcon("/assets/water.png"), costLabel(type.getWaterCost()));
        costs.setAlignment(Pos.CENTER);

        VBox packet = new VBox(2, image, name, costs);
        packet.setAlignment(Pos.CENTER);
        packet.setPrefSize(PACKET_WIDTH, PACKET_HEIGHT);
        packet.setMinSize(PACKET_WIDTH, PACKET_HEIGHT);
        packet.setMaxSize(PACKET_WIDTH, PACKET_HEIGHT);
        packet.setStyle(PACKET_STYLE);

        if (greyed) {
            ColorAdjust grey = new ColorAdjust();
            grey.setSaturation(-0.9);
            grey.setBrightness(-0.35);
            packet.setEffect(grey);
        }

        packet.setOnMouseClicked(e -> onClick.run());
        packet.setOnMouseEntered(e -> {
            packet.setScaleX(1.06);
            packet.setScaleY(1.06);
        });
        packet.setOnMouseExited(e -> {
            packet.setScaleX(1.0);
            packet.setScaleY(1.0);
        });
        return packet;
    }

    private static ImageView costIcon(String path) {
        ImageView icon = new ImageView(ImageAssets.load(path));
        icon.setFitWidth(COST_ICON_SIZE);
        icon.setFitHeight(COST_ICON_SIZE);
        icon.setPreserveRatio(true);
        return icon;
    }

    private static Label costLabel(int cost) {
        Label label = new Label(String.valueOf(cost));
        label.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1d2a0c;");
        return label;
    }

    private static Label createPanelTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #ffe2b0;");
        return label;
    }
}
