package pvz.model.game;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pvz.level.Level;
import pvz.level.LevelLoader;
import pvz.model.plant.PlantType;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieType;

import static org.junit.jupiter.api.Assertions.*;

/** Waves, winning, pausing and difficulty (SpawnController + GameBoard match state). */
class WaveAndMatchTest {

    private static final String TWO_WAVES =
            "name = Two\ntheme = DAY\nwave = 2 | 3.0 | NORMAL:1.0\nwave = 2 | 3.0 | NORMAL:1.0\n";

    @Test
    @DisplayName("wave 1 starts after 12 s of preparation and the listeners are told")
    void firstWaveAfterTwelveSeconds() {
        GameBoard board = Boards.simple();
        Boards.EventLog log = new Boards.EventLog();
        board.addGameEventListener(log);

        board.update(11.95);
        assertTrue(board.getZombiesSnapshot().isEmpty());
        board.update(0.05);
        assertEquals(1, board.getZombiesSnapshot().size());
        assertEquals(List.of("wave 1/1"), log.events);
    }

    @Test
    @DisplayName("zombies of a wave come one every few seconds; the next wave follows a 5 s break")
    void zombiesAndWavesFollowTheTimetable() {
        GameBoard board = Boards.withLevel(TWO_WAVES, Boards.RICH, Boards.RICH);

        board.update(12.0);
        assertEquals(1, board.getZombiesSnapshot().size(), "first zombie of wave 1");
        board.update(3.0);
        assertEquals(2, board.getZombiesSnapshot().size(), "second zombie 3 s later");

        Boards.killAllZombies(board);
        board.update(4.9);
        assertTrue(board.getZombiesSnapshot().isEmpty(), "5 s break");
        board.update(0.2);
        assertEquals(2, board.getCurrentWave());
        assertEquals(1, board.getZombiesSnapshot().size(), "wave 2 has started");
    }

    @Test
    @DisplayName("the match is won when the last wave is over and the board is clear")
    void winAfterLastWave() {
        GameBoard board = Boards.simple();
        Boards.EventLog log = new Boards.EventLog();
        board.addGameEventListener(log);

        board.update(12.0);
        assertFalse(board.isGameWon(), "a zombie is still on the board");
        Boards.killAllZombies(board);
        board.update(0.05);

        assertTrue(board.isGameWon());
        assertEquals("won", log.events.get(log.events.size() - 1));
    }

    @Test
    @DisplayName("while paused, nothing happens: no zombie moves, no cooldown runs out")
    void pauseFreezesEverything() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 0, 0);
        Zombie zombie = board.spawnZombie(ZombieType.NORMAL, 3);
        double x = zombie.getX();
        long cooldown = board.getRemainingCooldownMillis(PlantType.PEA_SHOOTER);

        board.pauseGame();
        board.update(10.0);

        assertEquals(x, zombie.getX());
        assertEquals(cooldown, board.getRemainingCooldownMillis(PlantType.PEA_SHOOTER));
        assertTrue(board.getZombiesSnapshot().size() == 1, "the wave timer did not run either");

        board.resumeGame();
        board.update(1.0);
        assertTrue(zombie.getX() < x, "moves again after resume");
    }

    @Test
    @DisplayName("HARD difficulty gives zombies 20% more health")
    void hardDifficulty() throws Exception {
        Level level = LevelLoader.parse("t", 1, "name = T\ntheme = DAY\nwave = 1 | 5.0 | NORMAL:1.0\n");
        GameBoard board = new GameBoard(level, Difficulty.HARD, new ResourceManager(0, 0),
                new WaveManager(level.getWaves(), 1.0), new CageAbility());

        Zombie zombie = board.spawnZombie(ZombieType.NORMAL, 0);

        assertEquals(120, zombie.getHealth());
    }
}
