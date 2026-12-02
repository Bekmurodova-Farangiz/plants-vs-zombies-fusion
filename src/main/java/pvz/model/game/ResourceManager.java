package pvz.model.game;

import java.util.EnumMap;
import java.util.Map;

import pvz.model.plant.PlantType;

/**
 * Owns the player's economy: sun, water and the per-plant cooldowns.
 * GameBoard asks this class "can I afford it?" and "spend it" instead of
 * changing the numbers itself (single responsibility, information hiding).
 *
 * Cooldowns are counted in GAME time: the board calls update(seconds) every step,
 * so a cooldown stops while the game is paused (and a test can skip time by hand).
 */
public final class ResourceManager {

    private int sunPoints;
    private int waterPoints;
    private final Map<PlantType, Double> cooldownSecondsLeft = new EnumMap<>(PlantType.class);
    private final Map<PlantType, Integer> sunDiscounts = new EnumMap<>(PlantType.class);

    public ResourceManager(int startingSun, int startingWater) {
        this.sunPoints = startingSun;
        this.waterPoints = startingWater;
    }

    public int getSunPoints() {
        return sunPoints;
    }

    public int getWaterPoints() {
        return waterPoints;
    }

    public void addSun(int amount) {
        sunPoints += amount;
    }

    public void addWater(int amount) {
        waterPoints += amount;
    }

    public boolean canAfford(int sunCost, int waterCost) {
        return sunPoints >= sunCost && waterPoints >= waterCost;
    }

    /** Lowers the sun price of one plant type (used by the shop upgrades). */
    public void setSunDiscount(PlantType plantType, int discount) {
        sunDiscounts.put(plantType, Math.max(0, discount));
    }

    /** The real sun price: base price from PlantType minus any discount, never below 0. */
    public int getSunCost(PlantType plantType) {
        return Math.max(0, plantType.getSunCost() - sunDiscounts.getOrDefault(plantType, 0));
    }

    public boolean canAfford(PlantType plantType) {
        return canAfford(getSunCost(plantType), plantType.getWaterCost());
    }

    public void spend(int sunCost, int waterCost) {
        sunPoints -= sunCost;
        waterPoints -= waterCost;
    }

    public void spendFor(PlantType plantType) {
        spend(getSunCost(plantType), plantType.getWaterCost());
    }

    public void startCooldown(PlantType plantType) {
        cooldownSecondsLeft.put(plantType, plantType.getCooldown());
    }

    /** Game time passes: every cooldown gets shorter. */
    public void update(double seconds) {
        cooldownSecondsLeft.replaceAll((type, left) -> Math.max(0, left - seconds));
    }

    public boolean isOnCooldown(PlantType plantType) {
        return cooldownSecondsLeft.getOrDefault(plantType, 0.0) > 1e-9;
    }

    public long getRemainingCooldownMillis(PlantType plantType) {
        return Math.round(cooldownSecondsLeft.getOrDefault(plantType, 0.0) * 1000);
    }
}
