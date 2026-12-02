package pvz.ui.board;

import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.entity.Bullet;
import pvz.model.entity.IceBullet;
import pvz.util.ImageAssets;

/** A green pea, or a blue ice pea. */
final class BulletSprite extends Sprite<Bullet> {

    private static final Image PEA_IMAGE = ImageAssets.load("/assets/bullet.png");
    private static final Image ICE_IMAGE = ImageAssets.load("/assets/ice_bullet.png");

    private final ImageView view;

    BulletSprite(Bullet bullet) {
        super(bullet);
        view = new ImageView(bullet instanceof IceBullet ? ICE_IMAGE : PEA_IMAGE);
        view.setFitWidth(Bullet.WIDTH);
        view.setFitHeight(Bullet.HEIGHT);
        view.setPreserveRatio(true);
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
