package pvz.model.game;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import pvz.model.zombie.ZombieType;

class WaveManagerTest {

    private static Map<ZombieType, Double> onlyNormal() {
        Map<ZombieType, Double> chances = new EnumMap<>(ZombieType.class);
        chances.put(ZombieType.NORMAL, 1.0);
        return chances;
    }

    @Test
    @DisplayName("a wave manager needs at least one wave")
    void aWaveManagerNeedsAtLeastOneWave() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new WaveManager(List.of(), 1.0), "empty list must fail");
    }

    @Test
    @DisplayName("counts spawned zombies until the wave is full")
    void countsSpawnedZombiesUntilTheWaveIsFull() throws Exception {
        WaveManager manager = new WaveManager(List.of(new Wave(2, 3.0, onlyNormal())), 1.0);
        assertTrue(manager.hasMoreZombiesToSpawn(), "0 of 2 spawned");
        manager.recordSpawn();
        manager.recordSpawn();
        assertFalse(manager.hasMoreZombiesToSpawn(), "2 of 2 spawned");
    }

    @Test
    @DisplayName("advancing moves to the next wave and resets the counter")
    void advancingMovesToTheNextWaveAndResetsTheCounter() throws Exception {
        WaveManager manager = new WaveManager(
                List.of(new Wave(1, 3.0, onlyNormal()), new Wave(5, 2.0, onlyNormal())), 1.0);
        assertFalse(manager.isLastWave(), "wave 1 of 2");
        manager.recordSpawn();
        manager.advanceToNextWave();
        assertEquals(2, manager.getCurrentWave(), "now wave 2");
        assertEquals(0, manager.getZombiesSpawnedInWave(), "counter reset");
        assertTrue(manager.isLastWave(), "wave 2 is the last");
    }

    @Test
    @DisplayName("difficulty multiplier changes the spawn interval")
    void difficultyMultiplierChangesTheSpawnInterval() throws Exception {
        WaveManager manager = new WaveManager(List.of(new Wave(3, 4.0, onlyNormal())), 0.5);
        assertEquals(2.0, manager.getSpawnIntervalSeconds(), 0.0001, "4.0 * 0.5");
    }

    @Test
    @DisplayName("progress goes from 0 to 1 over all waves")
    void progressGoesFrom0To1OverAllWaves() throws Exception {
        WaveManager manager = new WaveManager(
                List.of(new Wave(2, 3.0, onlyNormal()), new Wave(2, 3.0, onlyNormal())), 1.0);
        assertEquals(0.0, manager.getProgress(), 0.0001, "start");
        manager.recordSpawn();
        assertEquals(0.25, manager.getProgress(), 0.0001, "1 of 4 zombies");
    }

    @Test
    @DisplayName("a wave whose chances do not add up to 1 is rejected")
    void aWaveWhoseChancesDoNotAddUpTo1IsRejected() throws Exception {
        Map<ZombieType, Double> wrong = new EnumMap<>(ZombieType.class);
        wrong.put(ZombieType.NORMAL, 0.5);
        assertThrows(IllegalArgumentException.class, () -> new Wave(3, 2.0, wrong), "0.5 total");
    }
}
