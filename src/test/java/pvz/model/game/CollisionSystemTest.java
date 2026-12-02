package pvz.model.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pvz.model.entity.Bullet;
import pvz.model.plant.Plant;
import pvz.model.plant.PlantFactory;
import pvz.model.plant.PlantType;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieFactory;
import pvz.model.zombie.ZombieType;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Geometry only. This test is in the same package as CollisionSystem, so it can use
 * the package-private class directly (a test is allowed to see the package's insides).
 */
class CollisionSystemTest {

    private static Zombie zombie(ZombieType type, int row, double x) {
        return Boards.at(ZombieFactory.createZombie(type, row), x);
    }

    private static Plant plant(int row, int col) {
        return PlantFactory.createPlant(PlantType.WALL_PLANT, row, col, null);
    }

    @Test
    @DisplayName("two ranges overlap when they share at least one point")
    void overlaps() {
        assertTrue(CollisionSystem.overlaps(0, 10, 5, 20));
        assertTrue(CollisionSystem.overlaps(0, 10, 10, 20), "touching edges count");
        assertFalse(CollisionSystem.overlaps(0, 10, 11, 20));
    }

    @Test
    @DisplayName("a zombie touches a plant only in the same row")
    void zombieAndPlantSameRowOnly() {
        Plant plant = plant(2, 3);
        double x = plant.getLeft() - 100;   // the zombie's 130 px body reaches into the plant

        assertTrue(CollisionSystem.zombieTouchesPlant(zombie(ZombieType.NORMAL, 2, x), plant));
        assertFalse(CollisionSystem.zombieTouchesPlant(zombie(ZombieType.NORMAL, 1, x), plant));
    }

    @Test
    @DisplayName("the parasite is thinner: at the same place it does not touch the plant yet")
    void parasiteIsThinner() {
        Plant plant = plant(2, 3);
        double x = plant.getLeft() - 100;

        assertFalse(CollisionSystem.zombieTouchesPlant(zombie(ZombieType.PARASITE, 2, x), plant));
    }

    @Test
    @DisplayName("an infected plant no longer blocks zombies")
    void infectedPlantDoesNotBlock() {
        Plant plant = plant(2, 3);
        plant.infect();

        assertFalse(CollisionSystem.zombieTouchesPlant(zombie(ZombieType.NORMAL, 2, plant.getLeft()), plant));
    }

    @Test
    @DisplayName("a pea hits a zombie only in its own row")
    void bulletSameRowOnly() {
        Bullet pea = new Bullet(500, 2 * BoardMetrics.CELL_HEIGHT + 16);   // a pea flying in row 2

        assertEquals(2, pea.getRow());
        assertTrue(CollisionSystem.bulletHitsZombie(pea, zombie(ZombieType.NORMAL, 2, 550)));
        assertFalse(CollisionSystem.bulletHitsZombie(pea, zombie(ZombieType.NORMAL, 3, 550)));
        assertFalse(CollisionSystem.bulletHitsZombie(pea, zombie(ZombieType.NORMAL, 2, 700)), "too far away");
    }

    @Test
    @DisplayName("the Summon Captain is 1.35x bigger, around its centre")
    void captainIsBigger() {
        Zombie captain = zombie(ZombieType.SUMMONER, 2, 1000);

        assertEquals(1000 - 22.75, captain.getBodyLeft(), 1e-6);
        assertEquals(1000 + 152.75, captain.getBodyRight(), 1e-6);
    }
}
