package pvz.ui;

import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import pvz.minigame.MiniGame;
import pvz.persistence.GameProgress;
import pvz.util.ImageAssets;

/**
 * The "Mini Games" menu: every mini game, with a Play button if the player
 * bought it, or a hint to buy it in the shop. VIEW only - GameApp decides what Play does.
 */
public class MiniGamesPage extends VBox {

    private static final String ROW_STYLE =
            "-fx-background-color: rgba(20,20,20,0.72); -fx-background-radius: 16;" +
            "-fx-border-color: rgba(255,230,120,0.45); -fx-border-radius: 16; -fx-border-width: 2;";

    private final List<MiniGame> miniGames;
    private final GameProgress progress;
    private final VBox rows;
    private final Button backButton;
    private Consumer<MiniGame> onPlay;

    public MiniGamesPage(List<MiniGame> miniGames, GameProgress progress) {
        this.miniGames = miniGames;
        this.progress = progress;

        Label title = new Label("Mini Games");
        title.setStyle(
                "-fx-font-size: 42px; -fx-font-weight: bold;" +
                "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.75), 16, 0.35, 0, 5);"
        );

        Label hint = new Label("Buy new mini games with coins in the Shop.");
        hint.setStyle("-fx-font-size: 17px; -fx-text-fill: white;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 6, 0.4, 0, 2);");

        rows = new VBox(12);
        rows.setAlignment(Pos.CENTER);
        rows.setMaxWidth(900);

        backButton = MenuPage.createTextMenuButton("Back");

        setAlignment(Pos.CENTER);
        setSpacing(18);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);
        getChildren().addAll(title, rows, hint, backButton);
    }

    public Button getBackButton() {
        return backButton;
    }

    public void setOnPlay(Consumer<MiniGame> onPlay) {
        this.onPlay = onPlay;
    }

    public void refresh() {
        rows.getChildren().clear();
        for (MiniGame game : miniGames) {
            rows.getChildren().add(createRow(game));
        }
    }

    private HBox createRow(MiniGame game) {
        ImageView icon = new ImageView(ImageAssets.load(game.getIconPath()));
        icon.setFitWidth(70);
        icon.setFitHeight(70);
        icon.setPreserveRatio(true);

        Label name = new Label(game.getName());
        name.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #ffe680;");

        Label description = new Label(game.getDescription());
        description.setStyle("-fx-font-size: 15px; -fx-text-fill: white;");
        description.setWrapText(true);
        description.setMaxWidth(560);

        int best = progress.getBestScore(game.getBestScoreKey());
        Label bestLabel = new Label(best > 0 ? "Best score: " + best : "Not played yet");
        bestLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #9fe7ff; -fx-font-weight: bold;");

        VBox text = new VBox(3, name, description, bestLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        boolean owned = progress.ownsItem(game.getId());
        Button action = new Button(owned ? "Play" : "Locked - " + game.getPrice() + " coins in Shop");
        action.setDisable(!owned);
        action.setFocusTraversable(false);
        action.setStyle(
                "-fx-font-size: 18px; -fx-font-weight: bold; -fx-background-radius: 12;" +
                (owned ? "-fx-background-color: #7bd65a; -fx-text-fill: #10300a; -fx-padding: 8 34 8 34;"
                       : "-fx-background-color: #555555; -fx-text-fill: #dddddd;")
        );
        action.setOnAction(e -> {
            if (onPlay != null) {
                onPlay.accept(game);
            }
        });

        HBox row = new HBox(16, icon, text, spacer, action);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 18, 12, 18));
        row.setPrefWidth(880);
        row.setStyle(ROW_STYLE);
        return row;
    }
}
