package pvz.ui.board;

import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.entity.Sun;
import pvz.util.ImageAssets;

/** A sun flying to the sun counter. */
final class SunSprite extends Sprite<Sun> {

    private static final Image SUN_IMAGE = ImageAssets.load("/assets/sun.png");

    private final ImageView view = new ImageView(SUN_IMAGE);

    SunSprite(Sun sun) {
        super(sun);
        view.setFitWidth(90);
        view.setFitHeight(60);
        view.setMouseTransparent(true);
    }

    @Override
    Node getNode() {
        return view;
    }

    @Override
    void update(double seconds) {
        view.setTranslateX(model.getX());
        view.setTranslateY(model.getY());
    }
}
