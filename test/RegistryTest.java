public final class RegistryTest {

    private RegistryTest() {
    }

    public static void run(TestSuite t) {
        t.test("register and get a value", () -> {
            Registry<LevelType, String> registry = new Registry<>(LevelType.class, "test");
            registry.register(LevelType.DAY, "sunny");
            TestSuite.assertEquals("sunny", registry.get(LevelType.DAY), "value for DAY");
            TestSuite.assertTrue(registry.contains(LevelType.DAY), "contains DAY");
            TestSuite.assertFalse(registry.contains(LevelType.NIGHT), "no NIGHT");
        });

        t.test("getting a missing key fails fast", () -> {
            Registry<LevelType, Integer> registry = new Registry<>(LevelType.class, "test");
            TestSuite.assertThrows(IllegalArgumentException.class, () -> registry.get(LevelType.NIGHT), "missing key");
        });

        t.test("null keys and values are refused", () -> {
            Registry<LevelType, Integer> registry = new Registry<>(LevelType.class, "test");
            TestSuite.assertThrows(IllegalArgumentException.class, () -> registry.register(null, 1), "null key");
            TestSuite.assertThrows(IllegalArgumentException.class, () -> registry.register(LevelType.DAY, null), "null value");
        });

        t.test("every PlantType and ZombieType has a factory entry", () -> {
            for (PlantType type : PlantType.values()) {
                TestSuite.assertTrue(PlantFactory.isRegistered(type), type + " registered");
            }
            for (ZombieType type : ZombieType.values()) {
                TestSuite.assertTrue(ZombieFactory.isRegistered(type), type + " registered");
            }
        });
    }
}
