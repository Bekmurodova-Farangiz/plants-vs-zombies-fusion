package pvz.persistence;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import pvz.level.LevelType;
import pvz.model.game.Difficulty;
import pvz.model.plant.PlantType;

class SaveManagerTest {

    @Test
    @DisplayName("progress survives a save and a load")
    void progressSurvivesASaveAndALoad() throws Exception {
        Path folder = Files.createTempDirectory("pvz-test");
        SaveManager saveManager = new SaveManager(folder.resolve("progress.properties"));

        GameProgress progress = new GameProgress();
        progress.addCoins(42);
        progress.unlockUpTo(LevelType.DAY, 3);
        progress.submitScore("day1", 777);
        progress.addItem("deep_freeze");
        progress.setVolume(0.25);
        progress.setDifficulty(Difficulty.HARD);
        progress.setMuted(true);
        progress.setLastLoadout(java.util.List.of(PlantType.ICE_PLANT, PlantType.SUNFLOWER));
        saveManager.save(progress);

        GameProgress loaded = saveManager.load();
        assertEquals(42, loaded.getCoins(), "coins");
        assertEquals(3, loaded.getUnlockedCount(LevelType.DAY), "day unlocked");
        assertEquals(1, loaded.getUnlockedCount(LevelType.NIGHT), "night unchanged");
        assertEquals(777, loaded.getBestScore("day1"), "best score");
        assertTrue(loaded.ownsItem("deep_freeze"), "upgrade");
        assertEquals(0.25, loaded.getVolume(), 0.0001, "volume");
        assertEquals(Difficulty.HARD, loaded.getDifficulty(), "difficulty");
        assertTrue(loaded.isMuted(), "muted");
        assertEquals(java.util.List.of(PlantType.ICE_PLANT, PlantType.SUNFLOWER),
                loaded.getLastLoadout(), "chosen plants, in order");
    }

    @Test
    @DisplayName("no save file -> fresh progress")
    void missingSaveFileGivesFreshProgress() throws Exception {
        Path folder = Files.createTempDirectory("pvz-test");
        GameProgress loaded = new SaveManager(folder.resolve("missing.properties")).load();
        assertEquals(0, loaded.getCoins(), "no coins");
        assertEquals(1, loaded.getUnlockedCount(LevelType.DAY), "only level 1");
    }

    @Test
    @DisplayName("a damaged value is ignored, the rest is kept")
    void aDamagedValueIsIgnoredTheRestIsKept() throws Exception {
        Path folder = Files.createTempDirectory("pvz-test");
        Path file = folder.resolve("progress.properties");
        Files.writeString(file, "coins=abc\nunlocked.DAY=4\n");

        GameProgress loaded = new SaveManager(file).load();
        assertEquals(0, loaded.getCoins(), "bad coins -> 0");
        assertEquals(4, loaded.getUnlockedCount(LevelType.DAY), "good value kept");
    }

    @Test
    @DisplayName("a new best score is kept, a lower one is ignored")
    void aNewBestScoreIsKeptALowerOneIsIgnored() throws Exception {
        GameProgress progress = new GameProgress();
        assertTrue(progress.submitScore("night1", 100), "first score is a record");
        assertFalse(progress.submitScore("night1", 50), "lower score is not a record");
        assertEquals(100, progress.getBestScore("night1"), "best stays 100");
    }

    @Test
    @DisplayName("dirty flag: set by changes, cleared after taking it")
    void dirtyFlagSetByChangesClearedAfterTakingIt() throws Exception {
        GameProgress progress = new GameProgress();
        assertFalse(progress.isDirty(), "new progress is clean");
        progress.addCoins(1);
        assertTrue(progress.takeDirtyFlag(), "changed");
        assertFalse(progress.isDirty(), "cleared");
    }
}
