package pvz.model.entity;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.game.BoardMetrics;
import pvz.model.zombie.Zombie;
import pvz.util.ImageAssets;

public class Bullet implements Movable {

    private static final Image BULLET_IMAGE = ImageAssets.load("/assets/bullet.png");

    public static final double WIDTH = 100;
    public static final double HEIGHT = 100;
    public static final int DEFAULT_DAMAGE = 10;

    private final ImageView view;
    private final int damage;

    public Bullet(double x, double y) {
        this(x, y, DEFAULT_DAMAGE);
    }

    public Bullet(double x, double y, int damage) {
        this(x, y, damage, BULLET_IMAGE);
    }

    // protected: only subclasses (like IceBullet) can choose another picture.
    protected Bullet(double x, double y, int damage, Image image) {
        view = new ImageView(image);
        view.setFitWidth(WIDTH);
        view.setFitHeight(HEIGHT);
        view.setPreserveRatio(true);

        view.setTranslateX(x);
        view.setTranslateY(y);

        this.damage = damage;
    }

    public ImageView getView() {
        return view;
    }

    public int getDamage() {
        return damage;
    }

    /**
     * What happens when this bullet hits a zombie.
     * GameBoard just calls bullet.hit(zombie); each bullet type decides the effect
     * (dynamic binding), so a new bullet type does not change GameBoard.
     */
    public void hit(Zombie zombie) {
        zombie.takeDamage(damage);
    }

    // Movable: a bullet always flies to the right, so move() delegates to moveRight().
    @Override
    public void move() {
        moveRight();
    }

    public void moveRight() {
        view.setTranslateX(view.getTranslateX() + 5);
    }

    public boolean isOffScreen() {
        return view.getTranslateX() > BoardMetrics.BULLET_DESPAWN_X;
    }
}
