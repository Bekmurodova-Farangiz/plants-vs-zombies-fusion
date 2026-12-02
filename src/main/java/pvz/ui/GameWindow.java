package pvz.ui;

import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * The game window. Everything is built for one fixed "design size" (1600 x 900)
 * and then scaled as a whole to fit any window, so the background, the board and
 * the HUD always stay aligned.
 *
 * Layers from back to front: background picture, the current screen, and the small
 * "Progress saved" message in the bottom-right corner.
 */
public final class GameWindow {

    public static final double DESIGN_WIDTH = 1600;
    public static final double DESIGN_HEIGHT = 900;
    private static final double INITIAL_WINDOW_WIDTH = 1400;
    private static final double INITIAL_WINDOW_HEIGHT = 900;

    private final Scene scene;
    private final Group gameGroup;
    private final Label saveStatusLabel = createSaveStatusLabel();
    private final ScreenNavigator screens;

    public GameWindow() {
        // gameSurface = the fixed-size game world
        StackPane gameSurface = new StackPane();
        gameSurface.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);

        ImageView background = new ImageView();

        // contentLayer = what changes (menu, settings, a match ...)
        Pane contentLayer = new Pane();
        contentLayer.setPrefSize(DESIGN_WIDTH, DESIGN_HEIGHT);
        StackPane.setAlignment(contentLayer, Pos.TOP_LEFT);
        StackPane.setAlignment(saveStatusLabel, Pos.BOTTOM_RIGHT);

        gameSurface.getChildren().addAll(background, contentLayer, saveStatusLabel);
        screens = new ScreenNavigator(background, contentLayer, DESIGN_WIDTH, DESIGN_HEIGHT);

        // The Group lets us scale the whole game world together.
        gameGroup = new Group(gameSurface);
        StackPane root = new StackPane(gameGroup);
        scene = new Scene(root, INITIAL_WINDOW_WIDTH, INITIAL_WINDOW_HEIGHT);

        // Re-scale whenever the window changes size.
        scene.widthProperty().addListener((obs, oldVal, newVal) -> updateScale());
        scene.heightProperty().addListener((obs, oldVal, newVal) -> updateScale());
        updateScale();
    }

    public Scene getScene() {
        return scene;
    }

    public ScreenNavigator getScreens() {
        return screens;
    }

    /** Shows the "Progress saved" message for a moment. Must run on the JavaFX thread. */
    public void showSaveStatus(String message) {
        saveStatusLabel.setText(message);
        FadeTransition fade = new FadeTransition(Duration.seconds(2.5), saveStatusLabel);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setDelay(Duration.seconds(1.0));
        saveStatusLabel.setOpacity(1.0);
        fade.playFromStart();
    }

    /** Scales and centres the whole game world: the smaller scale, so nothing is cut off or stretched. */
    private void updateScale() {
        double scale = Math.min(scene.getWidth() / DESIGN_WIDTH, scene.getHeight() / DESIGN_HEIGHT);

        gameGroup.setScaleX(scale);
        gameGroup.setScaleY(scale);
        gameGroup.setLayoutX((scene.getWidth() - DESIGN_WIDTH * scale) / 2);
        gameGroup.setLayoutY((scene.getHeight() - DESIGN_HEIGHT * scale) / 2);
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
}
