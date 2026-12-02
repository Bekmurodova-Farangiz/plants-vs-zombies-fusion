package pvz.model.entity;

import pvz.model.game.BoardMetrics;
import pvz.model.zombie.Zombie;

/**
 * A pea flying to the right along its row. MODEL only: position and damage;
 * BulletSprite in pvz.ui.board draws it.
 */
public class Bullet implements Movable {

    /** Size of the pea's picture box; also its hitbox width. */
    public static final double WIDTH = 100;
    public static final double HEIGHT = 100;
    public static final int DEFAULT_DAMAGE = 10;
    private static final double SPEED = 5;   // pixels per game step

    private double x;
    private final double y;
    private final int damage;

    public Bullet(double x, double y) {
        this(x, y, DEFAULT_DAMAGE);
    }

    public Bullet(double x, double y, int damage) {
        this.x = x;
        this.y = y;
        this.damage = damage;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** The row the pea flies in (from the middle of its picture box). */
    public int getRow() {
        return (int) Math.floor((y + HEIGHT / 2.0) / BoardMetrics.CELL_HEIGHT);
    }

    public int getDamage() {
        return damage;
    }

    /**
     * What happens when this bullet hits a zombie.
     * The board just calls bullet.hit(zombie); each bullet type decides the effect
     * (dynamic binding), so a new bullet type does not change the board.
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
        x += SPEED;
    }

    public boolean isOffScreen() {
        return x > BoardMetrics.BULLET_DESPAWN_X;
    }
}
