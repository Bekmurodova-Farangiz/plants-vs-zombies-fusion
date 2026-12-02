import java.util.Optional;

/**
 * Every kind of zombie, with the data the Almanac shows.
 * Adding a zombie = one new constant here + one line in ZombieFactory (Open/Closed Principle).
 */
public enum ZombieType {
    NORMAL("Zombie", "/assets/zombie.png",
            "A basic zombie. Slow and weak, but there are many of them."),
    FAST("Fast Zombie", "/assets/fast_zombie.png",
            "Runs much faster than a normal zombie."),
    FAT("Fat Zombie", "/assets/fat_zombie.png",
            "Very slow but has a lot of health."),
    TANK("Tank Zombie", "/assets/tank_zombie.png",
            "Strong armour and hits plants three times harder."),
    PARASITE("Parasite Zombie", "/assets/parasite.png",
            "Does not eat plants: it infects them, and an infected plant stops working."),
    SUMMONER("Summon Captain", "/assets/summon_zombie.png",
            "After 10 seconds it calls four zombies out of the ground around it."),
    JUMPER("Jumper Zombie", "/assets/jumper_zombie.png",
            "Jumps over the first plant it meets on its spring stilts, then walks slower."),
    HEALER("Healer Zombie", "/assets/healer_zombie.png",
            "Every 3 seconds it heals the zombies near it in the same lane.");

    private final String displayName;
    private final String imagePath;
    private final String description;

    ZombieType(String displayName, String imagePath, String description) {
        this.displayName = displayName;
        this.imagePath = imagePath;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getDescription() {
        return description;
    }

    public static ZombieType fromIdentifier(String identifier) {
        return tryFromIdentifier(identifier)
                .orElseThrow(() -> new IllegalArgumentException("Unknown zombie type: " + identifier));
    }

    public static Optional<ZombieType> tryFromIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }

        for (ZombieType type : values()) {
            if (type.name().equalsIgnoreCase(identifier.trim())) {
                return Optional.of(type);
            }
        }

        return Optional.empty();
    }
}
