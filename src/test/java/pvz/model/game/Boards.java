package pvz.model.game;

import java.util.ArrayList;
import java.util.List;

import pvz.level.InvalidLevelFileException;
import pvz.level.Level;
import pvz.level.LevelLoader;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;

/**
 * Test helper: builds small GameBoards for the tests.
 * No JavaFX is needed: the model has no window, the tests just call update(seconds).
 */
final class Boards {

    /** Lots of sun and water, so cost never gets in the way unless a test wants it to. */
    static final int RICH = 100_000;

    private Boards() {
    }

    /** A day level with one wave of one normal zombie (the wave starts after 12 s). */
    static GameBoard simple() {
        return withLevel("name = Test\ntheme = DAY\nwave = 1 | 5.0 | NORMAL:1.0\n", RICH, RICH);
    }

    static GameBoard withResources(int sun, int water) {
        return withLevel("name = Test\ntheme = DAY\nwave = 1 | 5.0 | NORMAL:1.0\n", sun, water);
    }

    /** A board for any level text (see the level file format in LevelLoader). */
    static GameBoard withLevel(String levelText, int sun, int water) {
        try {
            Level level = LevelLoader.parse("test", 1, levelText);
            return new GameBoard(level, Difficulty.MEDIUM, new ResourceManager(sun, water),
                    new WaveManager(level.getWaves(), 1.0), new CageAbility());
        } catch (InvalidLevelFileException e) {
            throw new IllegalStateException("bad test level", e);
        }
    }

    /** Kills every zombie on the board (a huge blast over the whole board). */
    static void killAllZombies(GameBoard board) {
        board.damageZombiesInArea(2, 5, BlastArea.square(10), 1_000_000);
    }

    /** Puts a zombie so that its left edge is at the given x. */
    static Zombie at(Zombie zombie, double x) {
        zombie.setX(x);
        return zombie;
    }

    /** The left x of the cell, i.e. where a zombie standing ON this column starts. */
    static double columnX(int col) {
        return col * BoardMetrics.CELL_WIDTH;
    }

    /** Records every game event, to check the Observer notifications. */
    static final class EventLog implements GameEventListener {
        final List<String> events = new ArrayList<>();

        @Override
        public void onWaveStarted(int waveNumber, int totalWaves) {
            events.add("wave " + waveNumber + "/" + totalWaves);
        }

        @Override
        public void onZombieKilled(Zombie zombie) {
            events.add("killed " + zombie.getType());
        }

        @Override
        public void onPlantPlaced(Plant plant) {
            events.add("placed " + plant.getType());
        }

        @Override
        public void onPlantRemoved(Plant plant) {
            events.add("removed " + plant.getType());
        }

        @Override
        public void onGameWon() {
            events.add("won");
        }

        @Override
        public void onGameLost() {
            events.add("lost");
        }
    }
}
