import java.util.Optional;

public enum PlantType {
    PEA_SHOOTER("PeaShooter", "Pea Shooter", 50, 20, 1.5, "/assets/peashooter.png",
            "Shoots a pea at the first zombie in its lane. Fuse a second Pea Shooter on it to fire two peas."),
    WALL_PLANT("WallPlant", "Wall Plant", 50, 40, 3.0, "/assets/wallplant.png",
            "A tough wall with lots of health. It does not attack, it just holds zombies back."),
    SUNFLOWER("Sunflower", "Sunflower", 50, 10, 2.5, "/assets/sunflower.png",
            "Makes 25 sun every 10 seconds. Fuse a second Sunflower on it to double the sun."),
    WATER_PLANT("WaterPlant", "Water Plant", 50, 0, 2.5, "/assets/waterplant1.png",
            "Drops water every 10 seconds. Click the drop to collect it."),
    BOMB_PLANT("BombPlant", "Bomb Plant", 150, 0, 30.0, "/assets/bombplant.png",
            "Explodes after a short fuse: 150 damage to every zombie in the 3x3 square around it. Recharges in 30 s."),
    ICE_PLANT("IcePlant", "Ice Plant", 75, 25, 3.0, "/assets/iceplant.png",
            "Shoots ice peas. A frozen zombie walks at half speed for a few seconds.");

    private final String identifier;
    private final String displayName;
    private final int sunCost;
    private final int waterCost;
    private final double cooldown;
    private final String imagePath;
    private final String description;

    PlantType(String identifier, String displayName, int sunCost, int waterCost, double cooldown,
              String imagePath, String description) {
        this.identifier = identifier;
        this.displayName = displayName;
        this.sunCost = sunCost;
        this.waterCost = waterCost;
        this.cooldown = cooldown;
        this.imagePath = imagePath;
        this.description = description;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getSunCost() {
        return sunCost;
    }

    public int getWaterCost() {
        return waterCost;
    }

    public double getCooldown() {
        return cooldown;
    }

    public String getImagePath() {
        return imagePath;
    }

    /** Text shown in the Almanac. */
    public String getDescription() {
        return description;
    }

    public static PlantType fromIdentifier(String identifier) {
        return tryFromIdentifier(identifier)
                .orElseThrow(() -> new IllegalArgumentException("Unknown plant type: " + identifier));
    }

    public static Optional<PlantType> tryFromIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }

        for (PlantType type : values()) {
            if (type.identifier.equalsIgnoreCase(identifier) || type.name().equalsIgnoreCase(identifier)) {
                return Optional.of(type);
            }
        }

        return Optional.empty();
    }
}
