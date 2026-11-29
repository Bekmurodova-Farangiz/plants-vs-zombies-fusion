import java.nio.file.Files;
import java.nio.file.Path;

public final class SaveManagerTest {

    private SaveManagerTest() {
    }

    public static void run(TestSuite t) {
        t.test("progress survives a save and a load", () -> {
            Path folder = Files.createTempDirectory("pvz-test");
            SaveManager saveManager = new SaveManager(folder.resolve("progress.properties"));

            GameProgress progress = new GameProgress();
            progress.addCoins(42);
            progress.unlockUpTo(LevelType.DAY, 3);
            progress.submitScore("day1", 777);
            progress.addUpgrade("deep_freeze");
            progress.setVolume(0.25);
            progress.setDifficulty(Difficulty.HARD);
            progress.setMuted(true);
            progress.setLastLoadout(java.util.List.of(PlantType.ICE_PLANT, PlantType.SUNFLOWER));
            saveManager.save(progress);

            GameProgress loaded = saveManager.load();
            TestSuite.assertEquals(42, loaded.getCoins(), "coins");
            TestSuite.assertEquals(3, loaded.getUnlockedCount(LevelType.DAY), "day unlocked");
            TestSuite.assertEquals(1, loaded.getUnlockedCount(LevelType.NIGHT), "night unchanged");
            TestSuite.assertEquals(777, loaded.getBestScore("day1"), "best score");
            TestSuite.assertTrue(loaded.ownsUpgrade("deep_freeze"), "upgrade");
            TestSuite.assertEquals(0.25, loaded.getVolume(), 0.0001, "volume");
            TestSuite.assertEquals(Difficulty.HARD, loaded.getDifficulty(), "difficulty");
            TestSuite.assertTrue(loaded.isMuted(), "muted");
            TestSuite.assertEquals(java.util.List.of(PlantType.ICE_PLANT, PlantType.SUNFLOWER),
                    loaded.getLastLoadout(), "chosen plants, in order");
        });

        t.test("no save file -> fresh progress", () -> {
            Path folder = Files.createTempDirectory("pvz-test");
            GameProgress loaded = new SaveManager(folder.resolve("missing.properties")).load();
            TestSuite.assertEquals(0, loaded.getCoins(), "no coins");
            TestSuite.assertEquals(1, loaded.getUnlockedCount(LevelType.DAY), "only level 1");
        });

        t.test("a damaged value is ignored, the rest is kept", () -> {
            Path folder = Files.createTempDirectory("pvz-test");
            Path file = folder.resolve("progress.properties");
            Files.writeString(file, "coins=abc\nunlocked.DAY=4\n");

            GameProgress loaded = new SaveManager(file).load();
            TestSuite.assertEquals(0, loaded.getCoins(), "bad coins -> 0");
            TestSuite.assertEquals(4, loaded.getUnlockedCount(LevelType.DAY), "good value kept");
        });

        t.test("a new best score is kept, a lower one is ignored", () -> {
            GameProgress progress = new GameProgress();
            TestSuite.assertTrue(progress.submitScore("night1", 100), "first score is a record");
            TestSuite.assertFalse(progress.submitScore("night1", 50), "lower score is not a record");
            TestSuite.assertEquals(100, progress.getBestScore("night1"), "best stays 100");
        });

        t.test("dirty flag: set by changes, cleared after taking it", () -> {
            GameProgress progress = new GameProgress();
            TestSuite.assertFalse(progress.isDirty(), "new progress is clean");
            progress.addCoins(1);
            TestSuite.assertTrue(progress.takeDirtyFlag(), "changed");
            TestSuite.assertFalse(progress.isDirty(), "cleared");
        });
    }
}
