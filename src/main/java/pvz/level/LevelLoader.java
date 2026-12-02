package pvz.level;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pvz.model.game.BoardMetrics;
import pvz.model.game.Wave;
import pvz.model.zombie.ZombieType;

/**
 * Reads a level from a text file (data-driven design).
 * The levels are DATA in src/assets/levels/*.txt, not Java code:
 * a new level = a new text file, no class changes (Open/Closed Principle).
 *
 * File format (one "key = value" per line, # starts a comment):
 *
 *   name         = First Steps
 *   theme        = DAY                  (DAY or NIGHT)
 *   coins        = 15                   (coins for winning)
 *   graves       = 0                    (how many graves, NIGHT only)
 *   graveColumns = 3-8                  (columns where graves can appear)
 *   graveChance  = 0.25, 0.40           (chance a zombie comes from a grave: wave 2, later waves)
 *   wave         = 6 | 4.5 | NORMAL:0.85, FAST:0.15
 *                  zombies | seconds between zombies | type:chance, ...
 */
public final class LevelLoader {

    public static final String LEVELS_FOLDER = "/assets/levels/";

    private LevelLoader() {
    }

    /** Loads src/assets/levels/<levelId>.txt from the class path. */
    public static Level loadFromResource(String levelId, int number) throws InvalidLevelFileException {
        String fileName = levelId + ".txt";
        InputStream input = LevelLoader.class.getResourceAsStream(LEVELS_FOLDER + fileName);

        if (input == null) {
            throw new InvalidLevelFileException(fileName, 0, "file not found in " + LEVELS_FOLDER);
        }

        // try-with-resources: the reader (and the stream inside it) is closed automatically,
        // even if parse() throws an exception.
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return parse(levelId, number, fileName, reader);
        } catch (IOException exception) {
            throw new InvalidLevelFileException(fileName, 0, "could not be read", exception);
        }
    }

    /** Parses level text that is already in memory (used by the tests). */
    public static Level parse(String levelId, int number, String text) throws InvalidLevelFileException {
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            return parse(levelId, number, levelId + ".txt", reader);
        } catch (IOException exception) {
            throw new InvalidLevelFileException(levelId + ".txt", 0, "could not be read", exception);
        }
    }

    private static Level parse(String levelId, int number, String fileName, BufferedReader reader)
            throws IOException, InvalidLevelFileException {
        String name = null;
        LevelType theme = null;
        int coins = 0;
        int graveCount = 0;
        int graveMinColumn = 3;
        int graveMaxColumn = 8;
        double waveTwoGraveChance = 0.0;
        double laterGraveChance = 0.0;
        List<Wave> waves = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        String line;
        int lineNumber = 0;

        while ((line = reader.readLine()) != null) {
            lineNumber++;
            String trimmed = stripComment(line).trim();

            if (trimmed.isEmpty()) {
                continue;
            }

            int equalsIndex = trimmed.indexOf('=');
            if (equalsIndex <= 0) {
                throw new InvalidLevelFileException(fileName, lineNumber, "expected 'key = value' but found '" + trimmed + "'");
            }

            String key = trimmed.substring(0, equalsIndex).trim().toLowerCase();
            String value = trimmed.substring(equalsIndex + 1).trim();

            if (!key.equals("wave") && !seenKeys.add(key)) {
                throw new InvalidLevelFileException(fileName, lineNumber, "'" + key + "' is written twice");
            }

            try {
                switch (key) {
                    case "name":
                        name = value;
                        break;
                    case "theme":
                        theme = parseTheme(value);
                        break;
                    case "coins":
                        coins = parseNonNegativeInt(value, "coins");
                        break;
                    case "graves":
                        graveCount = parseNonNegativeInt(value, "graves");
                        break;
                    case "gravecolumns": {
                        String[] range = value.split("-");
                        if (range.length != 2) {
                            throw new IllegalArgumentException("graveColumns must look like 3-8");
                        }
                        graveMinColumn = Integer.parseInt(range[0].trim());
                        graveMaxColumn = Integer.parseInt(range[1].trim());
                        if (graveMinColumn < 0 || graveMaxColumn >= BoardMetrics.COLUMNS || graveMinColumn > graveMaxColumn) {
                            throw new IllegalArgumentException("graveColumns must be inside 0-" + (BoardMetrics.COLUMNS - 1));
                        }
                        break;
                    }
                    case "gravechance": {
                        String[] chances = value.split(",");
                        if (chances.length != 2) {
                            throw new IllegalArgumentException("graveChance needs two numbers: wave 2, later waves");
                        }
                        waveTwoGraveChance = parseChance(chances[0]);
                        laterGraveChance = parseChance(chances[1]);
                        break;
                    }
                    case "wave":
                        waves.add(parseWave(value));
                        break;
                    default:
                        throw new IllegalArgumentException("unknown key '" + key + "'");
                }
            } catch (IllegalArgumentException exception) {
                // NumberFormatException is a subclass of IllegalArgumentException, so it is caught here too.
                // We turn the low-level problem into our own exception with the file name and line.
                throw new InvalidLevelFileException(fileName, lineNumber, exception.getMessage(), exception);
            }
        }

        if (name == null || name.isEmpty()) {
            throw new InvalidLevelFileException(fileName, 0, "missing 'name'");
        }
        if (theme == null) {
            throw new InvalidLevelFileException(fileName, 0, "missing 'theme'");
        }
        if (waves.isEmpty()) {
            throw new InvalidLevelFileException(fileName, 0, "a level needs at least one 'wave'");
        }
        if (graveCount > 0 && Levels.graveImagesFor(theme).isEmpty()) {
            throw new InvalidLevelFileException(fileName, 0, "graves are only allowed in NIGHT levels");
        }

        String displayName = trackName(theme) + " " + number + " - " + name;

        return new Level(
                levelId,
                number,
                theme,
                displayName,
                Levels.themeFor(theme),
                graveCount,
                graveMinColumn,
                graveMaxColumn,
                Levels.graveImagesFor(theme),
                waveTwoGraveChance,
                laterGraveChance,
                waves,
                coins
        );
    }

    public static String trackName(LevelType type) {
        return type == LevelType.NIGHT ? "Night" : "Day";
    }

    private static String stripComment(String line) {
        int hashIndex = line.indexOf('#');
        return hashIndex >= 0 ? line.substring(0, hashIndex) : line;
    }

    private static LevelType parseTheme(String value) {
        for (LevelType type : LevelType.values()) {
            if (type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("theme must be DAY or NIGHT, not '" + value + "'");
    }

    private static int parseNonNegativeInt(String value, String what) {
        int number = Integer.parseInt(value.trim());
        if (number < 0) {
            throw new IllegalArgumentException(what + " must not be negative");
        }
        return number;
    }

    private static double parseChance(String value) {
        double chance = Double.parseDouble(value.trim());
        if (chance < 0.0 || chance > 1.0) {
            throw new IllegalArgumentException("a chance must be between 0 and 1");
        }
        return chance;
    }

    /** "6 | 4.5 | NORMAL:0.85, FAST:0.15" -> new Wave(6, 4.5, {NORMAL=0.85, FAST=0.15}) */
    private static Wave parseWave(String value) {
        String[] parts = value.split("\\|");
        if (parts.length != 3) {
            throw new IllegalArgumentException("wave must look like: count | seconds | TYPE:chance, ...");
        }

        int zombieCount = Integer.parseInt(parts[0].trim());
        double spawnInterval = Double.parseDouble(parts[1].trim());
        Map<ZombieType, Double> probabilities = new EnumMap<>(ZombieType.class);

        for (String entry : parts[2].split(",")) {
            String[] typeAndChance = entry.trim().split(":");
            if (typeAndChance.length != 2) {
                throw new IllegalArgumentException("zombie chance must look like TYPE:0.5, not '" + entry.trim() + "'");
            }

            ZombieType type = ZombieType.tryFromIdentifier(typeAndChance[0])
                    .orElseThrow(() -> new IllegalArgumentException("unknown zombie type '" + typeAndChance[0].trim() + "'"));
            probabilities.put(type, parseChance(typeAndChance[1]));
        }

        // The Wave constructor checks the numbers itself (count > 0, chances sum to 1)
        // and throws IllegalArgumentException, which parse() turns into InvalidLevelFileException.
        return new Wave(zombieCount, spawnInterval, probabilities);
    }
}
