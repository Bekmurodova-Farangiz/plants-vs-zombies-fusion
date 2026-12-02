package pvz.model.game;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pvz.model.plant.Plant;
import pvz.model.plant.PlantType;

import static org.junit.jupiter.api.Assertions.*;

/** Placing, fusing and removing plants (PlacementService, through the GameBoard facade). */
class PlacementTest {

    @Test
    @DisplayName("placing a plant costs sun and water and starts its cooldown")
    void placingCostsResourcesAndStartsCooldown() {
        GameBoard board = Boards.withResources(1000, 1000);

        Plant plant = board.placePlant(PlantType.PEA_SHOOTER, 2, 3);

        assertNotNull(plant, "placed");
        assertEquals(2, plant.getRow());
        assertEquals(3, plant.getCol());
        assertEquals(1000 - 50, board.getSunPoints(), "50 sun");
        assertEquals(1000 - 20, board.getWaterPoints(), "20 water");
        assertTrue(board.isOnCooldown(PlantType.PEA_SHOOTER), "cooldown started");
        assertEquals(1, board.getPlantsSnapshot().size());
    }

    @Test
    @DisplayName("a plant type on cooldown can be placed again only after its cooldown")
    void cooldownBlocksUntilItIsOver() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 1, 0);   // cooldown 1.5 s

        assertNull(board.placePlant(PlantType.PEA_SHOOTER, 3, 0), "still on cooldown");
        board.update(1.45);
        assertNull(board.placePlant(PlantType.PEA_SHOOTER, 3, 0), "1.45 s is not enough");
        board.update(0.05);
        assertNotNull(board.placePlant(PlantType.PEA_SHOOTER, 3, 0), "ready after 1.5 s");
    }

    @Test
    @DisplayName("without enough sun nothing is placed and nothing is spent")
    void notEnoughResources() {
        GameBoard board = Boards.withResources(40, 100);

        assertNull(board.placePlant(PlantType.PEA_SHOOTER, 0, 0));
        assertEquals(40, board.getSunPoints());
        assertTrue(board.getPlantsSnapshot().isEmpty());
    }

    @Test
    @DisplayName("a different plant cannot be placed on an occupied cell")
    void occupiedCell() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.WALL_PLANT, 2, 2);

        assertNull(board.placePlant(PlantType.SUNFLOWER, 2, 2), "a sunflower does not fuse with a wall");
        assertEquals(1, board.getPlantsSnapshot().size());
    }

    @Test
    @DisplayName("only the plants chosen on the seed screen can be placed")
    void onlyChosenPlants() {
        GameBoard board = Boards.simple();
        board.setAllowedPlants(List.of(PlantType.SUNFLOWER));

        assertNull(board.placePlant(PlantType.PEA_SHOOTER, 0, 0), "not chosen");
        assertNotNull(board.placePlant(PlantType.SUNFLOWER, 0, 0), "chosen");
    }

    @Test
    @DisplayName("nothing can be planted on a grave")
    void noPlantOnAGrave() {
        GameBoard board = Boards.withLevel(
                "name = N\ntheme = NIGHT\ngraves = 3\ngraveColumns = 4-6\nwave = 1 | 5.0 | NORMAL:1.0\n",
                Boards.RICH, Boards.RICH);
        Grave grave = board.getGraves().get(0);

        assertNull(board.placePlant(PlantType.PEA_SHOOTER, grave.getRow(), grave.getCol()));
    }

    @Test
    @DisplayName("two Pea Shooters on one cell fuse into a tank")
    void peaShootersFuse() {
        GameBoard board = Boards.simple();
        Plant first = board.placePlant(PlantType.PEA_SHOOTER, 2, 2);
        board.update(1.5);   // wait for the cooldown

        Plant result = board.placePlant(PlantType.PEA_SHOOTER, 2, 2);

        assertSame(first, result, "the same plant, now fused");
        assertEquals(2, first.getFusionLevel());
        assertEquals(1, board.getPlantsSnapshot().size(), "still one plant");
    }

    @Test
    @DisplayName("the fused Pea Shooter fires two peas at once")
    void fusedPeaShooterFiresTwoPeas() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 2, 0);
        board.update(1.5);
        board.placePlant(PlantType.PEA_SHOOTER, 2, 0);   // fuse
        board.spawnZombie(pvz.model.zombie.ZombieType.TANK, 2);

        board.update(1.0);    // 2.5 s after placing: the shot starts
        assertEquals(0, board.getBullets().size(), "still winding up");
        board.update(0.35);   // the wind-up is over
        assertEquals(2, board.getBullets().size());
    }

    @Test
    @DisplayName("a fused Sunflower makes 50 sun instead of 25")
    void fusedSunflowerMakesDoubleSun() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.SUNFLOWER, 0, 0);
        board.update(2.5);   // cooldown
        board.placePlant(PlantType.SUNFLOWER, 0, 0);   // fuse

        board.update(7.5);   // 10 s after placing

        assertEquals(1, board.getSuns().size());
        assertEquals(50, board.getSuns().get(0).getValue());
    }

    @Test
    @DisplayName("the shovel digs up a plant (no refund) and is put away")
    void shovelDigsUp() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 1, 1);
        int sunAfterBuying = board.getSunPoints();

        board.activateShovelMode();
        assertNull(board.placePlantAt(1, 1), "a click with the shovel places nothing");

        assertTrue(board.getPlantsSnapshot().isEmpty(), "dug up");
        assertEquals(sunAfterBuying, board.getSunPoints(), "no refund");
        assertFalse(board.isShovelModeActive(), "used once");
    }

    @Test
    @DisplayName("an infected plant cannot be dug up; the shovel stays in the hand")
    void infectedPlantCannotBeDugUp() {
        GameBoard board = Boards.simple();
        Plant plant = board.placePlant(PlantType.PEA_SHOOTER, 1, 5);
        plant.infect();

        board.activateShovelMode();
        board.placePlantAt(1, 5);

        assertEquals(1, board.getPlantsSnapshot().size());
        assertTrue(board.isShovelModeActive());
    }

    @Test
    @DisplayName("choosing a plant card puts the shovel and the cage away")
    void choosingACardPutsToolsAway() {
        GameBoard board = Boards.simple();
        board.activateShovelMode();

        board.setSelectedPlantType(PlantType.SUNFLOWER);

        assertFalse(board.isShovelModeActive());
        assertFalse(board.isCageModeActive());
    }

    @Test
    @DisplayName("placing and removing plants notifies the listeners (Observer)")
    void placingNotifiesListeners() {
        GameBoard board = Boards.simple();
        Boards.EventLog log = new Boards.EventLog();
        board.addGameEventListener(log);

        Plant plant = board.placePlant(PlantType.WALL_PLANT, 0, 0);
        board.removePlant(plant);

        assertEquals(List.of("placed WALL_PLANT", "removed WALL_PLANT"), log.events);
    }
}
