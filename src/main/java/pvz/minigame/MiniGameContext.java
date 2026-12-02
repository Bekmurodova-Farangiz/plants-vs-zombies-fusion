package pvz.minigame;

import java.util.function.IntConsumer;

import pvz.audio.SoundEffect;
import pvz.audio.SoundManager;
import pvz.persistence.GameProgress;

/**
 * What a mini game gets from the main application: sound, a way to report the
 * final score, and a way to leave. The mini game never talks to GameApp directly,
 * only through this small object (low coupling, Dependency Inversion).
 */
public final class MiniGameContext {

    private final SoundManager sound;
    private final IntConsumer onFinished;
    private final Runnable onExit;
    private final GameProgress progress;

    public MiniGameContext(SoundManager sound, GameProgress progress, IntConsumer onFinished, Runnable onExit) {
        this.sound = sound;
        this.progress = progress;
        this.onFinished = onFinished;
        this.onExit = onExit;
    }

    public void play(SoundEffect effect) {
        if (sound != null) {
            sound.play(effect);
        }
    }

    /** Best score saved for a mini game (0 if never played). */
    public int getBestScore(MiniGame game) {
        return progress != null ? progress.getBestScore(game.getBestScoreKey()) : 0;
    }

    /** Called once when a round ends. GameApp pays the coins and saves the best score. */
    public void finish(int score) {
        if (onFinished != null) {
            onFinished.accept(score);
        }
    }

    /** Back to the Mini Games menu. */
    public void exit() {
        if (onExit != null) {
            onExit.run();
        }
    }
}
