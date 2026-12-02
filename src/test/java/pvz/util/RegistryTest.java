package pvz.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import pvz.level.LevelType;
import pvz.model.plant.PlantFactory;
import pvz.model.plant.PlantType;
import pvz.model.zombie.ZombieFactory;
import pvz.model.zombie.ZombieType;

class RegistryTest {

    @Test
    @DisplayName("register and get a value")
    void registerAndGetAValue() throws Exception {
        Registry<LevelType, String> registry = new Registry<>(LevelType.class, "test");
        registry.register(LevelType.DAY, "sunny");
        assertEquals("sunny", registry.get(LevelType.DAY), "value for DAY");
        assertTrue(registry.contains(LevelType.DAY), "contains DAY");
        assertFalse(registry.contains(LevelType.NIGHT), "no NIGHT");
    }

    @Test
    @DisplayName("getting a missing key fails fast")
    void gettingAMissingKeyFailsFast() throws Exception {
        Registry<LevelType, Integer> registry = new Registry<>(LevelType.class, "test");
        assertThrows(IllegalArgumentException.class, () -> registry.get(LevelType.NIGHT), "missing key");
    }

    @Test
    @DisplayName("null keys and values are refused")
    void nullKeysAndValuesAreRefused() throws Exception {
        Registry<LevelType, Integer> registry = new Registry<>(LevelType.class, "test");
        assertThrows(IllegalArgumentException.class, () -> registry.register(null, 1), "null key");
        assertThrows(IllegalArgumentException.class, () -> registry.register(LevelType.DAY, null), "null value");
    }

    @Test
    @DisplayName("every PlantType and ZombieType has a factory entry")
    void everyPlantAndZombieTypeHasAFactoryEntry() throws Exception {
        for (PlantType type : PlantType.values()) {
            assertTrue(PlantFactory.isRegistered(type), type + " registered");
        }
        for (ZombieType type : ZombieType.values()) {
            assertTrue(ZombieFactory.isRegistered(type), type + " registered");
        }
    }
}
