package pvz.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import pvz.model.game.GameEventListener;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;
import pvz.persistence.GameProgress;
import pvz.util.GameLogger;

/**
 * Plays the sound effects. It is a GameEventListener (Observer pattern):
 * it reacts to board events, and GameBoard has no sound code at all.
 *
 * Uses javax.sound.sampled (part of the normal JDK), so run.sh does not need
 * the extra javafx.media module.
 *
 * Sounds are played on a separate worker thread (ExecutorService), so opening
 * the audio line never freezes the game.
 *
 * If the computer has no audio device, the game keeps working without sound.
 */
public final class SoundManager implements GameEventListener {

    private static final long MIN_SHOOT_GAP_MILLIS = 90; // many plants shooting -> don't spam the speaker

    private final Map<SoundEffect, LoadedSound> sounds = new EnumMap<>(SoundEffect.class);
    private final ExecutorService player;
    private volatile double volume = GameProgress.DEFAULT_VOLUME;
    private volatile boolean available = true;
    private volatile boolean muted;
    private long lastShootMillis;

    public SoundManager() {
        player = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "sound-thread");
            thread.setDaemon(true);
            return thread;
        });

        for (SoundEffect effect : SoundEffect.values()) {
            LoadedSound sound = load(effect);
            if (sound != null) {
                sounds.put(effect, sound);
            }
        }
    }

    /** 0.0 = silent, 1.0 = full volume. */
    public void setVolume(double volume) {
        this.volume = Math.max(0.0, Math.min(1.0, volume));
    }

    public double getVolume() {
        return volume;
    }

    /** Mute switch from the Settings page: no sound at all, the volume is kept for later. */
    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isMuted() {
        return muted;
    }

    public void play(SoundEffect effect) {
        LoadedSound sound = sounds.get(effect);

        if (muted || !available || sound == null || volume <= 0.0) {
            return;
        }

        double playVolume = volume;
        player.submit(() -> playNow(sound, playVolume));
    }

    public void shutdown() {
        player.shutdownNow();
    }

    // ---------- GameEventListener: which sound for which event ----------

    @Override
    public void onBulletFired() {
        long now = System.currentTimeMillis();
        if (now - lastShootMillis >= MIN_SHOOT_GAP_MILLIS) {
            lastShootMillis = now;
            play(SoundEffect.SHOOT);
        }
    }

    @Override
    public void onPlantPlaced(Plant plant) {
        play(SoundEffect.PLANT);
    }

    @Override
    public void onPlantRemoved(Plant plant) {
        play(SoundEffect.SHOVEL);
    }

    @Override
    public void onZombieKilled(Zombie zombie) {
        play(SoundEffect.ZOMBIE_DIE);
    }

    @Override
    public void onWaveStarted(int waveNumber, int totalWaves) {
        play(SoundEffect.WAVE_START);
    }

    @Override
    public void onGameWon() {
        play(SoundEffect.WIN);
    }

    @Override
    public void onGameLost() {
        play(SoundEffect.LOSE);
    }

    // ---------- private helpers ----------

    /** Reads the whole WAV file into memory once, at start-up. */
    private LoadedSound load(SoundEffect effect) {
        InputStream resource = SoundManager.class.getResourceAsStream(effect.getResourcePath());

        if (resource == null) {
            GameLogger.error("Missing sound: " + effect.getResourcePath());
            return null;
        }

        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
            byte[] data = audio.readAllBytes();
            return new LoadedSound(audio.getFormat(), data);
        } catch (UnsupportedAudioFileException | IOException exception) {
            GameLogger.error("Could not load sound " + effect, exception);
            return null;
        }
    }

    /** Runs on the sound thread. */
    private void playNow(LoadedSound sound, double playVolume) {
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(sound.format, sound.data, 0, sound.data.length);
            applyVolume(clip, playVolume);
            // Close the clip when it finishes, otherwise audio lines would leak.
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException exception) {
            available = false; // no sound card / no permission: turn sound off for this session
            GameLogger.error("Sound is not available on this computer, continuing without sound.", exception);
        }
    }

    /** Volume 0..1 -> decibels (the ear hears loudness on a log scale). */
    private static void applyVolume(Clip clip, double playVolume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }

        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float decibels = (float) (20.0 * Math.log10(playVolume));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels)));
    }

    /** Small private holder class: the audio format and the raw sound bytes. */
    private static final class LoadedSound {
        private final AudioFormat format;
        private final byte[] data;

        private LoadedSound(AudioFormat format, byte[] data) {
            this.format = format;
            this.data = data;
        }
    }
}
