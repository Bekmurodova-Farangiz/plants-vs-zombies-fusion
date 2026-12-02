package pvz.model.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static java.lang.Math.max;
import static org.junit.jupiter.api.Assertions.*;

import pvz.model.plant.PlantType;

class ResourceManagerTest {

    @Test
    @DisplayName("starts with the given sun and water")
    void startsWithTheGivenSunAndWater() throws Exception {
        ResourceManager resources = new ResourceManager(250, 100);
        assertEquals(250, resources.getSunPoints(), "sun");
        assertEquals(100, resources.getWaterPoints(), "water");
    }

    @Test
    @DisplayName("can afford a plant only with enough sun AND water")
    void canAffordAPlantOnlyWithEnoughSunAndWater() throws Exception {
        ResourceManager resources = new ResourceManager(50, 10);
        assertTrue(resources.canAfford(PlantType.SUNFLOWER), "sunflower costs 50 sun / 10 water");
        assertFalse(resources.canAfford(PlantType.PEA_SHOOTER), "pea shooter needs 20 water");
    }

    @Test
    @DisplayName("spendFor removes the plant's price")
    void spendForRemovesThePlantsPrice() throws Exception {
        ResourceManager resources = new ResourceManager(200, 100);
        resources.spendFor(PlantType.ICE_PLANT);
        assertEquals(200 - PlantType.ICE_PLANT.getSunCost(), resources.getSunPoints(), "sun after buying");
        assertEquals(100 - PlantType.ICE_PLANT.getWaterCost(), resources.getWaterPoints(), "water after buying");
    }

    @Test
    @DisplayName("a discount lowers the sun cost but never below zero")
    void aDiscountLowersTheSunCostButNeverBelowZero() throws Exception {
        ResourceManager resources = new ResourceManager(100, 100);
        resources.setSunDiscount(PlantType.SUNFLOWER, 25);
        assertEquals(25, resources.getSunCost(PlantType.SUNFLOWER), "50 - 25");
        resources.setSunDiscount(PlantType.SUNFLOWER, 500);
        assertEquals(max(0, 50 - 500), resources.getSunCost(PlantType.SUNFLOWER), "never negative");
    }

    @Test
    @DisplayName("cooldown starts after placing and is reported")
    void cooldownStartsAfterPlacingAndIsReported() throws Exception {
        ResourceManager resources = new ResourceManager(100, 100);
        assertFalse(resources.isOnCooldown(PlantType.BOMB_PLANT), "no cooldown at the start");
        resources.startCooldown(PlantType.BOMB_PLANT);
        assertTrue(resources.isOnCooldown(PlantType.BOMB_PLANT), "cooldown after placing");
        long maxMillis = (long) (PlantType.BOMB_PLANT.getCooldown() * 1000);
        assertTrue(resources.getRemainingCooldownMillis(PlantType.BOMB_PLANT) <= maxMillis,
                "never longer than the bomb's cooldown");
    }
}
