package pvz.level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import pvz.util.GameLogger;

/**
 * All campaign levels, in order, split into two tracks: Day 1-5 and Night 1-5.
 * Each track is unlocked step by step (win Day 1 -> Day 2 opens, ...).
 *
 * A broken level file does not crash the game: the error is logged and
 * remembered, and that level is simply left out.
 */
public final class LevelCatalog {

    public static final int LEVELS_PER_TRACK = 5;

    private final Map<LevelType, List<Level>> tracks = new EnumMap<>(LevelType.class);
    private final List<String> loadErrors = new ArrayList<>();

    private LevelCatalog() {
        for (LevelType type : LevelType.values()) {
            tracks.put(type, new ArrayList<>());
        }
    }

    /** Loads day1..day5 and night1..night5 from src/assets/levels. */
    public static LevelCatalog loadDefault() {
        LevelCatalog catalog = new LevelCatalog();

        for (LevelType type : LevelType.values()) {
            String prefix = type.name().toLowerCase();

            for (int number = 1; number <= LEVELS_PER_TRACK; number++) {
                String levelId = prefix + number;

                try {
                    catalog.add(LevelLoader.loadFromResource(levelId, number));
                } catch (InvalidLevelFileException exception) {
                    // Catch the checked exception: log it, keep the rest of the game working.
                    GameLogger.error("Level file problem: " + exception.getMessage());
                    catalog.loadErrors.add(exception.getMessage());
                }
            }

            // Safety net: if every file of a track is broken, use the built-in level.
            if (catalog.tracks.get(type).isEmpty()) {
                catalog.add(Levels.create(type));
            }
        }

        return catalog;
    }

    private void add(Level level) {
        tracks.get(level.getType()).add(level);
    }

    public List<Level> getTrack(LevelType type) {
        return Collections.unmodifiableList(tracks.get(type));
    }

    /** The next level in the same track, if there is one. */
    public Optional<Level> getNextLevel(Level level) {
        List<Level> track = tracks.get(level.getType());
        int index = track.indexOf(level);

        if (index < 0 || index + 1 >= track.size()) {
            return Optional.empty();
        }
        return Optional.of(track.get(index + 1));
    }

    public List<String> getLoadErrors() {
        return Collections.unmodifiableList(loadErrors);
    }
}
