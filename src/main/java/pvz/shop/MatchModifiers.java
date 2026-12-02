package pvz.shop;

import java.util.EnumMap;
import java.util.Map;

import pvz.model.entity.Bullet;
import pvz.model.plant.PlantType;

/**
 * The numbers that upgrades can change for one match.
 * It starts with the normal values; each bought Upgrade changes some of them
 * (see Upgrade.apply). GameApp then gives these values to the match objects.
 */
public final class MatchModifiers {

    public static final double DEFAULT_CAGE_SECONDS = 10.0;
    public static final double DEFAULT_SLOW_SECONDS = 3.0;

    private int bulletDamage = Bullet.DEFAULT_DAMAGE;
    private double cageTrapSeconds = DEFAULT_CAGE_SECONDS;
    private double slowSeconds = DEFAULT_SLOW_SECONDS;
    private int bonusStartingSun;
    private final Map<PlantType, Integer> sunDiscounts = new EnumMap<>(PlantType.class);

    public void addBulletDamage(int extraDamage) {
        bulletDamage += extraDamage;
    }

    public void addCageSeconds(double extraSeconds) {
        cageTrapSeconds += extraSeconds;
    }

    public void addSlowSeconds(double extraSeconds) {
        slowSeconds += extraSeconds;
    }

    public void addStartingSun(int extraSun) {
        bonusStartingSun += extraSun;
    }

    public void addSunDiscount(PlantType type, int discount) {
        sunDiscounts.merge(type, discount, Integer::sum);
    }

    public int getBulletDamage() {
        return bulletDamage;
    }

    public double getCageTrapSeconds() {
        return cageTrapSeconds;
    }

    public double getSlowSeconds() {
        return slowSeconds;
    }

    public int getBonusStartingSun() {
        return bonusStartingSun;
    }

    public int getSunDiscount(PlantType type) {
        return sunDiscounts.getOrDefault(type, 0);
    }
}
