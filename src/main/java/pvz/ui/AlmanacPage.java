package pvz.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import pvz.model.plant.PlantType;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieFactory;
import pvz.model.zombie.ZombieType;
import pvz.util.ImageAssets;

/**
 * The Almanac: a page that describes every plant and every zombie.
 *
 * It loops over PlantType.values() and ZombieType.values(), so a new plant
 * or zombie appears here automatically (Open/Closed Principle).
 * Zombie numbers are read from a real zombie object made by ZombieFactory,
 * so the Almanac can never show different numbers than the game uses.
 */
public class AlmanacPage extends VBox {

    private static final double ICON_SIZE = 44;
    private static final String LIST_BUTTON_STYLE =
            "-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: white; -fx-alignment: center-left;" +
            "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 10; -fx-padding: 3 10 3 6;";
    private static final String PANEL_STYLE =
            "-fx-background-color: rgba(15,15,15,0.78); -fx-background-radius: 20;" +
            "-fx-border-color: rgba(255,230,120,0.5); -fx-border-radius: 20; -fx-border-width: 2;";

    private final ImageView detailImage;
    private final Label detailName;
    private final Label detailStats;
    private final Label detailDescription;
    private final Button backButton;

    public AlmanacPage() {
        Label title = new Label("Almanac");
        title.setStyle(
                "-fx-font-size: 42px; -fx-font-weight: bold;" +
                "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.75), 16, 0.35, 0, 5);"
        );

        VBox plantList = createColumn("Plants");
        for (PlantType type : PlantType.values()) {
            plantList.getChildren().add(createListButton(type.getDisplayName(), type.getImagePath(), () -> showPlant(type)));
        }

        VBox zombieList = createColumn("Zombies");
        for (ZombieType type : ZombieType.values()) {
            zombieList.getChildren().add(createListButton(type.getDisplayName(), type.getImagePath(), () -> showZombie(type)));
        }

        detailImage = new ImageView();
        detailImage.setFitWidth(260);
        detailImage.setFitHeight(260);
        detailImage.setPreserveRatio(true);

        detailName = new Label();
        detailName.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #ffe680;");

        detailStats = new Label();
        detailStats.setStyle("-fx-font-size: 18px; -fx-text-fill: #9fe7ff; -fx-font-weight: bold;");
        detailStats.setWrapText(true);

        detailDescription = new Label();
        detailDescription.setStyle("-fx-font-size: 18px; -fx-text-fill: white;");
        detailDescription.setWrapText(true);
        detailDescription.setMaxWidth(470);

        VBox detailPanel = new VBox(12, detailImage, detailName, detailStats, detailDescription);
        detailPanel.setAlignment(Pos.TOP_CENTER);
        detailPanel.setPadding(new Insets(20));
        detailPanel.setPrefSize(520, 620);
        detailPanel.setMaxHeight(620);
        detailPanel.setStyle(PANEL_STYLE);

        HBox content = new HBox(24, plantList, zombieList, detailPanel);
        content.setAlignment(Pos.CENTER);

        backButton = MenuPage.createTextMenuButton("Back");

        setAlignment(Pos.CENTER);
        setSpacing(18);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);
        getChildren().addAll(title, content, backButton);

        showPlant(PlantType.PEA_SHOOTER);
    }

    public Button getBackButton() {
        return backButton;
    }

    private void showPlant(PlantType type) {
        detailImage.setImage(ImageAssets.load(type.getImagePath()));
        detailName.setText(type.getDisplayName());
        detailStats.setText("Sun: " + type.getSunCost() + "    Water: " + type.getWaterCost()
                + "    Cooldown: " + type.getCooldown() + " s");
        detailDescription.setText(type.getDescription());
    }

    private void showZombie(ZombieType type) {
        // A real zombie object, only to read its numbers (it is never added to a board).
        Zombie sample = ZombieFactory.createZombie(type, 0);

        detailImage.setImage(ImageAssets.load(type.getImagePath()));
        detailName.setText(type.getDisplayName());
        detailStats.setText("Health: " + sample.getHealth() + "    Speed: " + sample.getSpeed()
                + "    Bite: " + sample.getAttackDamage() + "    Points: " + sample.getScoreValue());
        detailDescription.setText(type.getDescription());
    }

    private static VBox createColumn(String heading) {
        Label header = new Label(heading);
        header.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #ffe680;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 6, 0.4, 0, 2);");

        VBox column = new VBox(6, header);
        column.setAlignment(Pos.TOP_LEFT);
        column.setPrefWidth(240);
        column.setPadding(new Insets(14));
        column.setStyle(PANEL_STYLE);
        column.setPrefHeight(620);
        column.setMaxHeight(620);
        return column;
    }

    private static Button createListButton(String text, String imagePath, Runnable onClick) {
        ImageView icon = new ImageView(ImageAssets.load(imagePath));
        icon.setFitWidth(ICON_SIZE);
        icon.setFitHeight(ICON_SIZE);
        icon.setPreserveRatio(true);

        Button button = new Button(text, icon);
        button.setStyle(LIST_BUTTON_STYLE);
        button.setPrefWidth(210);
        button.setFocusTraversable(false);
        button.setOnAction(e -> onClick.run());
        return button;
    }
}
