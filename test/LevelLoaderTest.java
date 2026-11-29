public final class LevelLoaderTest {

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

    private LevelLoaderTest() {
    }

    public static void run(TestSuite t) {
        t.test("a correct file is read into a Level", () -> {
            Level level = LevelLoader.parse("test1", 2, GOOD_LEVEL);
            TestSuite.assertEquals("Night 2 - Test Level", level.getDisplayName(), "display name");
            TestSuite.assertEquals(LevelType.NIGHT, level.getType(), "theme");
            TestSuite.assertEquals(33, level.getCoinReward(), "coins");
            TestSuite.assertEquals(2, level.getWaves().size(), "two waves");
            TestSuite.assertEquals(5, level.getWaves().get(1).getTotalZombies(), "zombies in wave 2");
            TestSuite.assertEquals(0.2, level.getGraveZombieSpawnChance(3), 0.0001, "later grave chance");
        });

        t.test("all 10 campaign files in src/assets/levels are valid", () -> {
            for (String track : new String[] {"day", "night"}) {
                for (int number = 1; number <= LevelCatalog.LEVELS_PER_TRACK; number++) {
                    Level level = LevelLoader.loadFromResource(track + number, number);
                    TestSuite.assertEquals(number, level.getNumber(), track + number + " number");
                }
            }
        });

        t.test("unknown zombie type -> InvalidLevelFileException with the line number", () -> {
            String text = "name = X\ntheme = DAY\nwave = 3 | 2.0 | DRAGON:1.0\n";
            InvalidLevelFileException error = TestSuite.assertThrows(InvalidLevelFileException.class,
                    () -> LevelLoader.parse("bad", 1, text), "DRAGON is not a zombie");
            TestSuite.assertEquals(3, error.getLineNumber(), "error is on line 3");
        });

        t.test("chances that do not sum to 1 are rejected", () ->
                TestSuite.assertThrows(InvalidLevelFileException.class,
                        () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\nwave = 3 | 2.0 | NORMAL:0.3\n"),
                        "0.3 total"));

        t.test("a level without waves is rejected", () ->
                TestSuite.assertThrows(InvalidLevelFileException.class,
                        () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\n"), "no wave"));

        t.test("a line without '=' is rejected", () ->
                TestSuite.assertThrows(InvalidLevelFileException.class,
                        () -> LevelLoader.parse("bad", 1, "name = X\nthis is wrong\n"), "no ="));

        t.test("graves in a DAY level are rejected", () ->
                TestSuite.assertThrows(InvalidLevelFileException.class,
                        () -> LevelLoader.parse("bad", 1, "name = X\ntheme = DAY\ngraves = 3\nwave = 1 | 1 | NORMAL:1\n"),
                        "day graves"));

        t.test("a missing file gives a clear error", () ->
                TestSuite.assertThrows(InvalidLevelFileException.class,
                        () -> LevelLoader.loadFromResource("does_not_exist", 1), "missing file"));
    }
}
