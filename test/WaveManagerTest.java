import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class WaveManagerTest {

    private WaveManagerTest() {
    }

    private static Map<ZombieType, Double> onlyNormal() {
        Map<ZombieType, Double> chances = new EnumMap<>(ZombieType.class);
        chances.put(ZombieType.NORMAL, 1.0);
        return chances;
    }

    public static void run(TestSuite t) {
        t.test("a wave manager needs at least one wave", () ->
                TestSuite.assertThrows(IllegalArgumentException.class,
                        () -> new WaveManager(List.of(), 1.0), "empty list must fail"));

        t.test("counts spawned zombies until the wave is full", () -> {
            WaveManager manager = new WaveManager(List.of(new Wave(2, 3.0, onlyNormal())), 1.0);
            TestSuite.assertTrue(manager.hasMoreZombiesToSpawn(), "0 of 2 spawned");
            manager.recordSpawn();
            manager.recordSpawn();
            TestSuite.assertFalse(manager.hasMoreZombiesToSpawn(), "2 of 2 spawned");
        });

        t.test("advancing moves to the next wave and resets the counter", () -> {
            WaveManager manager = new WaveManager(
                    List.of(new Wave(1, 3.0, onlyNormal()), new Wave(5, 2.0, onlyNormal())), 1.0);
            TestSuite.assertFalse(manager.isLastWave(), "wave 1 of 2");
            manager.recordSpawn();
            manager.advanceToNextWave();
            TestSuite.assertEquals(2, manager.getCurrentWave(), "now wave 2");
            TestSuite.assertEquals(0, manager.getZombiesSpawnedInWave(), "counter reset");
            TestSuite.assertTrue(manager.isLastWave(), "wave 2 is the last");
        });

        t.test("difficulty multiplier changes the spawn interval", () -> {
            WaveManager manager = new WaveManager(List.of(new Wave(3, 4.0, onlyNormal())), 0.5);
            TestSuite.assertEquals(2.0, manager.getSpawnIntervalSeconds(), 0.0001, "4.0 * 0.5");
        });

        t.test("progress goes from 0 to 1 over all waves", () -> {
            WaveManager manager = new WaveManager(
                    List.of(new Wave(2, 3.0, onlyNormal()), new Wave(2, 3.0, onlyNormal())), 1.0);
            TestSuite.assertEquals(0.0, manager.getProgress(), 0.0001, "start");
            manager.recordSpawn();
            TestSuite.assertEquals(0.25, manager.getProgress(), 0.0001, "1 of 4 zombies");
        });

        t.test("a wave whose chances do not add up to 1 is rejected", () -> {
            Map<ZombieType, Double> wrong = new EnumMap<>(ZombieType.class);
            wrong.put(ZombieType.NORMAL, 0.5);
            TestSuite.assertThrows(IllegalArgumentException.class, () -> new Wave(3, 2.0, wrong), "0.5 total");
        });
    }
}
