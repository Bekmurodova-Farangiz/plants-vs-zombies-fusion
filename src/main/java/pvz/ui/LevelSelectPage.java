package pvz.ui;

import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import pvz.level.Level;
import pvz.level.LevelCatalog;
import pvz.level.LevelLoader;
import pvz.level.LevelType;
import pvz.persistence.GameProgress;

/**
 * The campaign screen: shows the 5 levels of one track (Day or Night).
 * Locked levels cannot be clicked; each open level shows its best score.
 *
 * This class is only the VIEW. Which levels exist comes from LevelCatalog,
 * what is unlocked comes from GameProgress, and what happens on click is
 * decided by GameApp through the Consumer<Level> callback (low coupling).
 */
public class LevelSelectPage extends VBox {

    private static final double TILE_WIDTH = 230;
    private static final double TILE_HEIGHT = 170;
    private static final String OPEN_TILE_STYLE =
            "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2b1a03;" +
            "-fx-background-color: linear-gradient(to bottom, #fff6c2, #f0c64b);" +
            "-fx-background-radius: 20; -fx-border-radius: 20;" +
            "-fx-border-color: #7a4e10; -fx-border-width: 3; -fx-text-alignment: center;";
    private static final String NIGHT_TILE_STYLE =
            "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #f1ecff;" +
            "-fx-background-color: linear-gradient(to bottom, #5b4fb0, #241c5c);" +
            "-fx-background-radius: 20; -fx-border-radius: 20;" +
            "-fx-border-color: #b9adff; -fx-border-width: 3; -fx-text-alignment: center;";
    private static final String LOCKED_TILE_STYLE =
            "-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #d0d0d0;" +
            "-fx-background-color: rgba(40,40,40,0.85);" +
            "-fx-background-radius: 20; -fx-border-radius: 20;" +
            "-fx-border-color: #777777; -fx-border-width: 3; -fx-text-alignment: center;";

    private final LevelCatalog catalog;
    private final GameProgress progress;
    private final Label titleLabel;
    private final Label coinsLabel;
    private final HBox tileRow;
    private final Button backButton;
    private Consumer<Level> onLevelChosen;
    private LevelType currentTrack = LevelType.DAY;

    public LevelSelectPage(LevelCatalog catalog, GameProgress progress) {
        this.catalog = catalog;
        this.progress = progress;

        titleLabel = new Label();
        titleLabel.setStyle(
                "-fx-font-size: 42px; -fx-font-weight: bold;" +
                "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.75), 16, 0.35, 0, 5);"
        );

        coinsLabel = new Label();
        coinsLabel.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #ffe066;" +
                "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 12; -fx-padding: 6 18 6 18;"
        );

        Label hint = new Label("Win a level to unlock the next one.");
        hint.setStyle("-fx-font-size: 16px; -fx-text-fill: white;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 6, 0.4, 0, 2);");

        tileRow = new HBox(22);
        tileRow.setAlignment(Pos.CENTER);

        backButton = MenuPage.createTextMenuButton("Back");

        // If a level file was broken, say so on screen (the exception message has file + line).
        Label errorLabel = new Label(String.join("\n", catalog.getLoadErrors()));
        errorLabel.setStyle("-fx-font-size: 15px; -fx-text-fill: #ff8080; -fx-font-weight: bold;" +
                "-fx-background-color: rgba(0,0,0,0.6); -fx-padding: 6;");
        errorLabel.setVisible(!catalog.getLoadErrors().isEmpty());
        errorLabel.setManaged(errorLabel.isVisible());

        setAlignment(Pos.CENTER);
        setSpacing(26);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);

        getChildren().addAll(titleLabel, coinsLabel, tileRow, hint, errorLabel, backButton);
    }

    public void setOnLevelChosen(Consumer<Level> onLevelChosen) {
        this.onLevelChosen = onLevelChosen;
    }

    public Button getBackButton() {
        return backButton;
    }

    /** Shows the Day or Night track and rebuilds the tiles from the current progress. */
    public void showTrack(LevelType track) {
        currentTrack = track;
        refresh();
    }

    public void refresh() {
        titleLabel.setText(LevelLoader.trackName(currentTrack) + " Levels");
        coinsLabel.setText("Coins: " + progress.getCoins());
        tileRow.getChildren().clear();

        List<Level> levels = catalog.getTrack(currentTrack);
        for (Level level : levels) {
            tileRow.getChildren().add(createTile(level));
        }
    }

    private Button createTile(Level level) {
        boolean unlocked = progress.isUnlocked(level);
        int best = progress.getBestScore(level.getId());

        String text;
        if (unlocked) {
            text = level.getDisplayName().replace(" - ", "\n")
                    + "\n" + level.getWaves().size() + " waves, " + level.getCoinReward() + " coins"
                    + "\n" + (best > 0 ? "Best: " + best : "Not won yet");
        } else {
            text = LevelLoader.trackName(level.getType()) + " " + level.getNumber() + "\n\nLOCKED";
        }

        Button tile = new Button(text);
        tile.setPrefSize(TILE_WIDTH, TILE_HEIGHT);
        tile.setWrapText(true);
        tile.setFocusTraversable(false);
        tile.setDisable(!unlocked);
        tile.setOpacity(1.0);

        if (!unlocked) {
            tile.setStyle(LOCKED_TILE_STYLE);
        } else if (level.getType() == LevelType.NIGHT) {
            tile.setStyle(NIGHT_TILE_STYLE);
        } else {
            tile.setStyle(OPEN_TILE_STYLE);
        }

        tile.setOnMouseEntered(e -> tile.setScaleX(1.04));
        tile.setOnMouseExited(e -> tile.setScaleX(1.0));
        tile.setOnAction(e -> {
            if (onLevelChosen != null) {
                onLevelChosen.accept(level);
            }
        });
        return tile;
    }
}
