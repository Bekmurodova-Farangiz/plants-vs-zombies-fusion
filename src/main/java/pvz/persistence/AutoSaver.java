package pvz.persistence;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javafx.application.Platform;

import pvz.util.GameLogger;

/**
 * Saves the progress in the BACKGROUND, on its own thread, every few seconds
 * (only if something changed). Writing a file is slow compared to drawing a frame,
 * so doing it here keeps the game smooth.
 *
 * JavaFX rule: only the JavaFX Application Thread may touch the UI.
 * So after saving, this thread does NOT change the label itself: it sends the
 * work to the JavaFX thread with Platform.runLater(...).
 */
public final class AutoSaver implements Runnable {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final GameProgress progress;
    private final SaveManager saveManager;
    private final long intervalMillis;
    private final Consumer<String> statusListener;
    // volatile: when the JavaFX thread sets it to false, the saver thread sees the new value at once.
    private volatile boolean running;
    private Thread thread;

    public AutoSaver(GameProgress progress, SaveManager saveManager, long intervalMillis, Consumer<String> statusListener) {
        if (progress == null || saveManager == null || intervalMillis <= 0) {
            throw new IllegalArgumentException("AutoSaver needs progress, a save manager and a positive interval.");
        }
        this.progress = progress;
        this.saveManager = saveManager;
        this.intervalMillis = intervalMillis;
        this.statusListener = statusListener;
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this, "autosave-thread");
        thread.setDaemon(true); // a daemon thread does not keep the program alive after the window closes
        thread.start();
    }

    /** The code the background thread runs (Runnable). */
    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException exception) {
                // stop() interrupts the sleep: restore the flag and leave the loop.
                Thread.currentThread().interrupt();
                break;
            }

            saveIfChanged();
        }
    }

    /** Stops the thread and saves one last time (called when the game closes). */
    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
        saveIfChanged();
    }

    /** Saves right now on the caller's thread if something changed. */
    public void saveIfChanged() {
        if (!progress.takeDirtyFlag()) {
            return;
        }

        try {
            saveManager.save(progress);
            report("Progress saved " + LocalTime.now().format(TIME_FORMAT));
        } catch (IOException exception) {
            progress.markDirty(); // try again next time
            GameLogger.error("Autosave failed.", exception);
            report("Autosave failed");
        }
    }

    private void report(String message) {
        if (statusListener == null) {
            return;
        }

        if (Platform.isFxApplicationThread()) {
            statusListener.accept(message);
        } else {
            Platform.runLater(() -> statusListener.accept(message));
        }
    }
}
