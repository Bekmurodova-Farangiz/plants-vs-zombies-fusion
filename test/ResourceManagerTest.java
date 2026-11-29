import static java.lang.Math.max;

public final class ResourceManagerTest {

    private ResourceManagerTest() {
    }

    public static void run(TestSuite t) {
        t.test("starts with the given sun and water", () -> {
            ResourceManager resources = new ResourceManager(250, 100);
            TestSuite.assertEquals(250, resources.getSunPoints(), "sun");
            TestSuite.assertEquals(100, resources.getWaterPoints(), "water");
        });

        t.test("can afford a plant only with enough sun AND water", () -> {
            ResourceManager resources = new ResourceManager(50, 10);
            TestSuite.assertTrue(resources.canAfford(PlantType.SUNFLOWER), "sunflower costs 50 sun / 10 water");
            TestSuite.assertFalse(resources.canAfford(PlantType.PEA_SHOOTER), "pea shooter needs 20 water");
        });

        t.test("spendFor removes the plant's price", () -> {
            ResourceManager resources = new ResourceManager(200, 100);
            resources.spendFor(PlantType.ICE_PLANT);
            TestSuite.assertEquals(200 - PlantType.ICE_PLANT.getSunCost(), resources.getSunPoints(), "sun after buying");
            TestSuite.assertEquals(100 - PlantType.ICE_PLANT.getWaterCost(), resources.getWaterPoints(), "water after buying");
        });

        t.test("a discount lowers the sun cost but never below zero", () -> {
            ResourceManager resources = new ResourceManager(100, 100);
            resources.setSunDiscount(PlantType.SUNFLOWER, 25);
            TestSuite.assertEquals(25, resources.getSunCost(PlantType.SUNFLOWER), "50 - 25");
            resources.setSunDiscount(PlantType.SUNFLOWER, 500);
            TestSuite.assertEquals(max(0, 50 - 500), resources.getSunCost(PlantType.SUNFLOWER), "never negative");
        });

        t.test("cooldown starts after placing and is reported", () -> {
            ResourceManager resources = new ResourceManager(100, 100);
            TestSuite.assertFalse(resources.isOnCooldown(PlantType.BOMB_PLANT), "no cooldown at the start");
            resources.startCooldown(PlantType.BOMB_PLANT);
            TestSuite.assertTrue(resources.isOnCooldown(PlantType.BOMB_PLANT), "cooldown after placing");
            long maxMillis = (long) (PlantType.BOMB_PLANT.getCooldown() * 1000);
            TestSuite.assertTrue(resources.getRemainingCooldownMillis(PlantType.BOMB_PLANT) <= maxMillis,
                    "never longer than the bomb's cooldown");
        });
    }
}
