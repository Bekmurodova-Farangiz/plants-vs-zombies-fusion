package pvz.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import pvz.level.Level;
import pvz.level.LevelType;
import pvz.model.game.Difficulty;
import pvz.model.plant.PlantType;
import pvz.util.GameLogger;

/**
 * Everything the player keeps between game sessions:
 * unlocked levels, best scores, coins, bought upgrades and settings.
 *
 * Thread safety: the JavaFX thread changes this object (win, shop, settings)
 * while the AutoSaver thread reads it to write the file. Every public method is
 * "synchronized", so only one thread at a time can be inside this object.
 */
public final class GameProgress {

    public static final double DEFAULT_VOLUME = 0.7;

    private final Map<LevelType, Integer> unlockedLevels = new EnumMap<>(LevelType.class);
    private final Map<String, Integer> bestScores = new HashMap<>();
    // Ids of everything bought in the shop (upgrades AND mini games).
    private final Set<String> ownedItems = new LinkedHashSet<>();
    private int coins;
    private double volume = DEFAULT_VOLUME;
    private Difficulty difficulty = Difficulty.MEDIUM;
    private boolean muted;
    // The plants chosen on the seed screen last time (pre-selected next time).
    private final List<PlantType> lastLoadout = new ArrayList<>();
    // "dirty" = changed since the last save. The AutoSaver only writes when this is true.
    private boolean dirty;

    public GameProgress() {
        for (LevelType type : LevelType.values()) {
            unlockedLevels.put(type, 1); // level 1 of each track is always open
        }
    }

    // ---------- levels ----------

    public synchronized int getUnlockedCount(LevelType type) {
        return unlockedLevels.get(type);
    }

    public synchronized boolean isUnlocked(Level level) {
        return level.getNumber() <= unlockedLevels.get(level.getType());
    }

    /** Opens every level up to (and including) this number. Never locks a level again. */
    public synchronized void unlockUpTo(LevelType type, int levelNumber) {
        if (levelNumber > unlockedLevels.get(type)) {
            unlockedLevels.put(type, levelNumber);
            dirty = true;
        }
    }

    public synchronized int getBestScore(String levelId) {
        return bestScores.getOrDefault(levelId, 0);
    }

    /** @return true if this score is a new record */
    public synchronized boolean submitScore(String levelId, int score) {
        if (score > getBestScore(levelId)) {
            bestScores.put(levelId, score);
            dirty = true;
            return true;
        }
        return false;
    }

    // ---------- coins and shop items (upgrades + mini games) ----------

    public synchronized int getCoins() {
        return coins;
    }

    public synchronized void addCoins(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Use spendCoins to remove coins.");
        }
        coins += amount;
        dirty = true;
    }

    /** @return false (and changes nothing) if the player does not have enough coins */
    public synchronized boolean spendCoins(int amount) {
        if (amount < 0 || amount > coins) {
            return false;
        }
        coins -= amount;
        dirty = true;
        return true;
    }

    public synchronized boolean ownsItem(String itemId) {
        return ownedItems.contains(itemId);
    }

    public synchronized void addItem(String itemId) {
        if (ownedItems.add(itemId)) {
            dirty = true;
        }
    }

    // ---------- settings ----------

    public synchronized double getVolume() {
        return volume;
    }

    public synchronized void setVolume(double volume) {
        double clamped = Math.max(0.0, Math.min(1.0, volume));
        if (clamped != this.volume) {
            this.volume = clamped;
            dirty = true;
        }
    }

    public synchronized Difficulty getDifficulty() {
        return difficulty;
    }

    public synchronized void setDifficulty(Difficulty difficulty) {
        if (difficulty != null && difficulty != this.difficulty) {
            this.difficulty = difficulty;
            dirty = true;
        }
    }

    public synchronized boolean isMuted() {
        return muted;
    }

    public synchronized void setMuted(boolean muted) {
        if (muted != this.muted) {
            this.muted = muted;
            dirty = true;
        }
    }

    public synchronized List<PlantType> getLastLoadout() {
        return Collections.unmodifiableList(new ArrayList<>(lastLoadout));
    }

    public synchronized void setLastLoadout(List<PlantType> loadout) {
        if (!lastLoadout.equals(loadout)) {
            lastLoadout.clear();
            lastLoadout.addAll(loadout);
            dirty = true;
        }
    }

    // ---------- saving support ----------

    public synchronized boolean isDirty() {
        return dirty;
    }

    public synchronized void markDirty() {
        dirty = true;
    }

    /** Returns true if there were unsaved changes, and clears the flag (atomic "check and reset"). */
    public synchronized boolean takeDirtyFlag() {
        boolean wasDirty = dirty;
        dirty = false;
        return wasDirty;
    }

    /** A consistent snapshot for saving: copied while holding the lock. */
    public synchronized Properties toProperties() {
        Properties properties = new Properties();
        properties.setProperty("coins", String.valueOf(coins));
        properties.setProperty("volume", String.valueOf(volume));
        properties.setProperty("difficulty", difficulty.name());
        // The key is still called "upgrades" so old save files keep working.
        properties.setProperty("upgrades", String.join(",", ownedItems));
        properties.setProperty("muted", String.valueOf(muted));

        List<String> loadoutNames = new ArrayList<>();
        for (PlantType type : lastLoadout) {
            loadoutNames.add(type.name());
        }
        properties.setProperty("loadout", String.join(",", loadoutNames));

        for (Map.Entry<LevelType, Integer> entry : unlockedLevels.entrySet()) {
            properties.setProperty("unlocked." + entry.getKey().name(), String.valueOf(entry.getValue()));
        }
        for (Map.Entry<String, Integer> entry : bestScores.entrySet()) {
            properties.setProperty("best." + entry.getKey(), String.valueOf(entry.getValue()));
        }

        return properties;
    }

    /**
     * Rebuilds progress from a saved file. Bad values are ignored one by one
     * (a damaged line should not delete the whole save).
     */
    public static GameProgress fromProperties(Properties properties) {
        GameProgress progress = new GameProgress();

        progress.coins = Math.max(0, readInt(properties, "coins", 0));
        progress.volume = Math.max(0.0, Math.min(1.0, readDouble(properties, "volume", DEFAULT_VOLUME)));

        try {
            progress.difficulty = Difficulty.valueOf(properties.getProperty("difficulty", "MEDIUM"));
        } catch (IllegalArgumentException exception) {
            progress.difficulty = Difficulty.MEDIUM;
        }

        progress.muted = Boolean.parseBoolean(properties.getProperty("muted", "false"));

        for (String name : properties.getProperty("loadout", "").split(",")) {
            // Optional: an unknown plant name (e.g. from an old save) is simply skipped.
            PlantType.tryFromIdentifier(name.trim()).ifPresent(progress.lastLoadout::add);
        }

        String upgrades = properties.getProperty("upgrades", "");
        for (String id : upgrades.split(",")) {
            if (!id.isBlank()) {
                progress.ownedItems.add(id.trim());
            }
        }

        for (LevelType type : LevelType.values()) {
            int unlocked = readInt(properties, "unlocked." + type.name(), 1);
            progress.unlockedLevels.put(type, Math.max(1, unlocked));
        }

        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith("best.")) {
                int score = readInt(properties, key, 0);
                if (score > 0) {
                    progress.bestScores.put(key.substring("best.".length()), score);
                }
            }
        }

        progress.dirty = false;
        return progress;
    }

    private static int readInt(Properties properties, String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException exception) {
            GameLogger.error("Save file: bad number for '" + key + "', using " + defaultValue);
            return defaultValue;
        }
    }

    private static double readDouble(Properties properties, String key, double defaultValue) {
        try {
            return Double.parseDouble(properties.getProperty(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException exception) {
            GameLogger.error("Save file: bad number for '" + key + "', using " + defaultValue);
            return defaultValue;
        }
    }
}
