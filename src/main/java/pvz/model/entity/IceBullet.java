package pvz.model.entity;

import javafx.scene.image.Image;

import pvz.model.zombie.Zombie;
import pvz.util.ImageAssets;

/**
 * An ice pea: it does normal damage AND slows the zombie down.
 * Inheritance + method overriding: hit() first runs the parent version (super.hit),
 * then adds the freezing effect.
 */
public class IceBullet extends Bullet {

    private static final Image ICE_IMAGE = ImageAssets.load("/assets/ice_bullet.png");
    public static final double SLOW_FACTOR = 0.5;

    private final double slowSeconds;

    public IceBullet(double x, double y, int damage, double slowSeconds) {
        super(x, y, damage, ICE_IMAGE);
        this.slowSeconds = slowSeconds;
    }

    @Override
    public void hit(Zombie zombie) {
        super.hit(zombie);
        zombie.applySlow(SLOW_FACTOR, slowSeconds);
    }

    public double getSlowSeconds() {
        return slowSeconds;
    }
}
