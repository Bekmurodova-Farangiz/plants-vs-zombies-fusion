package pvz.model.game;

import java.util.ArrayList;
import java.util.List;

import pvz.level.Level;
import pvz.model.entity.Bullet;
import pvz.model.entity.Sun;
import pvz.model.entity.WaterDrop;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;

/**
 * Everything that is ON the board during a match: the 5 x 10 cells, the graves
 * and the lists of plants, zombies, bullets, suns and water drops.
 *
 * It only stores things, it has no game rules. GameBoard and its helper classes
 * (CombatSystem, PlacementService, SpawnController, ...) share one BoardState,
 * so there is exactly one list of zombies, one list of plants, and so on.
 */
final class BoardState {

    private final BoardCell[][] cells = new BoardCell[BoardMetrics.ROWS][BoardMetrics.COLUMNS];
    private final List<Grave> graves = new ArrayList<>();
    private final List<Plant> plants = new ArrayList<>();
    private final List<Zombie> zombies = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private final List<Sun> suns = new ArrayList<>();
    private final List<WaterDrop> waterDrops = new ArrayList<>();

    BoardState(Level level) {
        for (int row = 0; row < BoardMetrics.ROWS; row++) {
            for (int col = 0; col < BoardMetrics.COLUMNS; col++) {
                cells[row][col] = new BoardCell(row, col);
            }
        }

        // Every match gets its own random graves (night levels only).
        graves.addAll(level.generateGravesForMatch());
        for (Grave grave : graves) {
            cells[grave.getRow()][grave.getCol()].setGrave(grave);
        }
    }

    BoardCell cellAt(int row, int col) {
        return cells[row][col];
    }

    List<Grave> getGraves() {
        return graves;
    }

    List<Plant> getPlants() {
        return plants;
    }

    List<Zombie> getZombies() {
        return zombies;
    }

    List<Bullet> getBullets() {
        return bullets;
    }

    List<Sun> getSuns() {
        return suns;
    }

    List<WaterDrop> getWaterDrops() {
        return waterDrops;
    }

    boolean hasZombieInLane(int row) {
        for (Zombie zombie : zombies) {
            if (zombie.getRow() == row) {
                return true;
            }
        }
        return false;
    }
}
