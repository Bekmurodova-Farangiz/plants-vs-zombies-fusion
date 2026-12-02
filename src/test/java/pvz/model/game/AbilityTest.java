package pvz.model.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieType;

import static org.junit.jupiter.api.Assertions.*;

/** The cage and the shovel (AbilityManager + CageAbility). */
class AbilityTest {

    @Test
    @DisplayName("the cage costs 50 sun + 50 water and holds a zombie for 10 s")
    void cageTrapsZombie() {
        GameBoard board = Boards.withResources(1000, 1000);
        Zombie zombie = board.spawnZombie(ZombieType.NORMAL, 1);

        assertTrue(board.activateCageMode());
        assertTrue(board.tryUseCageOnZombie(zombie));

        assertTrue(zombie.isTrapped());
        assertEquals(950, board.getSunPoints());
        assertEquals(950, board.getWaterPoints());
        assertFalse(board.isCageModeActive(), "used once");

        double x = zombie.getX();
        board.update(9.9);
        assertEquals(x, zombie.getX(), "cannot move while trapped");
        board.update(0.2);
        assertFalse(zombie.isTrapped());
    }

    @Test
    @DisplayName("after use the cage needs 8 s before it can be armed again")
    void cageCooldown() {
        GameBoard board = Boards.simple();
        Zombie zombie = board.spawnZombie(ZombieType.NORMAL, 1);
        board.activateCageMode();
        board.tryUseCageOnZombie(zombie);

        assertFalse(board.activateCageMode(), "cooling down");
        board.update(8.0);
        assertTrue(board.activateCageMode());
    }

    @Test
    @DisplayName("the cage cannot be armed without enough sun and water")
    void cageNeedsResources() {
        GameBoard board = Boards.withResources(40, 100);

        assertFalse(board.activateCageMode());
    }

    @Test
    @DisplayName("clicking a zombie without the cage in the hand does nothing")
    void clickWithoutCage() {
        GameBoard board = Boards.simple();
        Zombie zombie = board.spawnZombie(ZombieType.NORMAL, 1);

        assertFalse(board.tryUseCageOnZombie(zombie));
        assertFalse(zombie.isTrapped());
    }

    @Test
    @DisplayName("only one tool in the hand: taking the shovel puts the cage away and back")
    void oneToolAtATime() {
        GameBoard board = Boards.simple();

        board.activateCageMode();
        board.activateShovelMode();
        assertFalse(board.isCageModeActive());
        assertTrue(board.isShovelModeActive());

        board.activateCageMode();
        assertTrue(board.isCageModeActive());
        assertFalse(board.isShovelModeActive());
    }
}
