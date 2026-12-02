package pvz.model.game;

import pvz.model.entity.Bullet;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;

/**
 * Answers geometry questions only: "do these two things touch?" and
 * "which column is this zombie in?". It never changes game state;
 * the board decides what a collision means.
 *
 * Everything happens inside one row, so "touching" means: same row, and the
 * left-right ranges of the two bodies overlap.
 */
final class CollisionSystem {

    private CollisionSystem() {
    }

    /** Do the ranges [left1, right1] and [left2, right2] overlap? */
    static boolean overlaps(double left1, double right1, double left2, double right2) {
        return left1 <= right2 && left2 <= right1;
    }

    static boolean zombieTouchesPlant(Zombie zombie, Plant plant) {
        return plant.blocksZombies()
                && zombie.getRow() == plant.getRow()
                && overlaps(zombie.getBodyLeft(), zombie.getBodyRight(), plant.getLeft(), plant.getRight());
    }

    static boolean bulletHitsZombie(Bullet bullet, Zombie zombie) {
        return bullet.getRow() == zombie.getRow()
                && overlaps(bullet.getX(), bullet.getX() + Bullet.WIDTH, zombie.getBodyLeft(), zombie.getBodyRight());
    }

    static int columnOf(Zombie zombie) {
        double zombieCenterX = zombie.getX() + (Zombie.BODY_SIZE / 2.0);
        return (int) Math.floor(zombieCenterX / BoardMetrics.CELL_WIDTH);
    }
}
