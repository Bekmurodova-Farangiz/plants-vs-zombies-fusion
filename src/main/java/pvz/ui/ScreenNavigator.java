package pvz.ui;

import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import pvz.util.ImageAssets;

/**
 * Switches what the player sees: one screen at a time (menu, shop, a match ...)
 * on top of a full-size background picture.
 * Before, GameApp did this itself; now the screens are changed in one place.
 */
public final class ScreenNavigator {

    private final ImageView background;
    private final Pane contentLayer;
    private final double width;
    private final double height;

    ScreenNavigator(ImageView background, Pane contentLayer, double width, double height) {
        this.background = background;
        this.contentLayer = contentLayer;
        this.width = width;
        this.height = height;
    }

    /** Shows this screen with this background picture. */
    public void show(Node screen, String backgroundPath) {
        setBackground(backgroundPath);
        setContent(screen);
    }

    /** Shows this screen and keeps the current background (used by the mini games). */
    public void setContent(Node screen) {
        contentLayer.getChildren().setAll(screen);
    }

    public void setBackground(String backgroundPath) {
        background.setImage(ImageAssets.load(backgroundPath));
        background.setFitWidth(width);
        background.setFitHeight(height);
        background.setPreserveRatio(false);
        background.setMouseTransparent(true);
    }
}
