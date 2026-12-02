package pvz.level;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LevelLoaderTest {

    private static final String GOOD_LEVEL =
            "# a comment\n" +
            "name  = Test Level\n" +
            "theme = NIGHT\n" +
            "coins = 33\n" +
            "graves = 2\n" +
            "graveColumns = 4-6\n" +
            "graveChance = 0.1, 0.2\n" +
            "wave = 3 | 4.0 | NORMAL:0.5, FAST:0.5\n" +
            "wave = 5 | 2.5 | JUMPER:1.0\n";

    @Test
    @DisplayName("a correct file is read into a Level")
    void aCorrectFileIsReadIntoALevel() throws Exception {
        Level level = LevelLoader.parse("test1", 2, GOOD_LEVEL);
        assertEquals("Night 2 - Test Level", level.getDisplayName(), "display name");
        assertEquals(LevelType.NIGHT, level.getType(), "theme");
        assertEquals(33, level.getCoinReward(), "coins");
        assertEquals(2, level.getWaves().size(), "two waves");
        assertEquals(5, level.getWaves().get(1).getTotalZombies(), "zombies in wave 2");
        assertEquals(0.2, level.getGraveZombieSpawnChance(3), 0.0001, "later grave chance");
    }

    @Test
    @DisplayName("all 10 campaign level files (src/main/resources/assets/levels) are valid")
    void allCampaignLevelFilesAreValid() throws Exception {
        for (String track : new String[] {"day", "night"}) {
            for (int number = 1; number <= LevelCatalog.LEVELS_PER_TRACK; number++) {
                Level level = LevelLoader.loadFromResource(track + number, number);
                assertEquals(number, level.getNumber(), track + number + " number");
            }
        }
    }

    @Test
    @DisplayName("unknown zombie type -> InvalidLevelFileException with the line number")
    void unknownZombieTypeReportsTheLineNumber() throws Exception {
        String text = "name = X\ntheme = DAY\nwave = 3 | 2.0 | DRAGON:1.0\n";
        InvalidLevelFileException error = assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.parse("bad", 1, text), "DRAGON is not a zombie");
        assertEquals(3, error.getLineNumber(), "error is on line 3");
    }

    @Test
    @DisplayName("chances that do not sum to 1 are rejected")
    void chancesThatDoNotSumTo1AreRejected() throws Exception {
        assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\nwave = 3 | 2.0 | NORMAL:0.3\n"),
                "0.3 total");
    }

    @Test
    @DisplayName("a level without waves is rejected")
    void aLevelWithoutWavesIsRejected() throws Exception {
        assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\n"), "no wave");
    }

    @Test
    @DisplayName("a line without '=' is rejected")
    void aLineWithoutEqualsSignIsRejected() throws Exception {
        assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.parse("bad", 1, "name = X\nthis is wrong\n"), "no =");
    }

    @Test
    @DisplayName("graves in a DAY level are rejected")
    void gravesInADayLevelAreRejected() throws Exception {
        assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\ngraves = 3\nwave = 1 | 1 | NORMAL:1\n"),
                "day graves");
    }

    @Test
    @DisplayName("a missing file gives a clear error")
    void aMissingFileGivesAClearError() throws Exception {
        assertThrows(InvalidLevelFileException.class,
                () -> LevelLoader.loadFromResource("does_not_exist", 1), "missing file");
    }
}
