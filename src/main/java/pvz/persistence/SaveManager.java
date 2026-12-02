package pvz.persistence;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import pvz.util.GameLogger;

/**
 * Reads and writes the save file (Java I/O).
 *
 * The file is a simple "key=value" text file (java.util.Properties), saved in
 * the user's home folder:  ~/.plantz-vs-zombiie-fusion/progress.properties
 * so the progress stays even if the project folder is cleaned or rebuilt.
 */
public final class SaveManager {

    private static final String SAVE_FOLDER = ".plantz-vs-zombiie-fusion";
    private static final String SAVE_FILE = "progress.properties";

    private final Path saveFile;

    public SaveManager(Path saveFile) {
        if (saveFile == null) {
            throw new IllegalArgumentException("Save file path must not be null.");
        }
        this.saveFile = saveFile;
    }

    public static Path defaultSaveFile() {
        return Paths.get(System.getProperty("user.home"), SAVE_FOLDER, SAVE_FILE);
    }

    public Path getSaveFile() {
        return saveFile;
    }

    /**
     * Loads the progress. If there is no file yet (first start) or the file is
     * broken, the player simply starts with new progress instead of a crash.
     */
    public GameProgress load() {
        if (!Files.exists(saveFile)) {
            GameLogger.info("No save file yet, starting new progress.");
            return new GameProgress();
        }

        // try-with-resources: the reader is closed automatically.
        try (Reader reader = Files.newBufferedReader(saveFile, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(reader);
            GameLogger.info("Progress loaded from " + saveFile);
            return GameProgress.fromProperties(properties);
        } catch (IOException | IllegalArgumentException exception) {
            // Multi-catch: two unrelated exception types, one handler.
            GameLogger.error("Could not read the save file, starting new progress.", exception);
            return new GameProgress();
        }
    }

    /**
     * Saves the progress. "synchronized": if the AutoSaver thread and the JavaFX thread
     * save at the same moment, the second one waits, so the file is never half-written by two writers.
     *
     * We first write a temporary file and then move it over the real one,
     * so a crash in the middle of writing cannot destroy the old save.
     */
    public synchronized void save(GameProgress progress) throws IOException {
        Properties snapshot = progress.toProperties();
        Path folder = saveFile.toAbsolutePath().getParent();

        if (folder != null) {
            Files.createDirectories(folder);
        }

        Path temporaryFile = saveFile.resolveSibling(saveFile.getFileName() + ".tmp");

        try (Writer writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
            snapshot.store(writer, "Plantz Vs Zombiie Fusion - saved progress");
        }

        Files.move(temporaryFile, saveFile, StandardCopyOption.REPLACE_EXISTING);
    }
}
