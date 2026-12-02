package pvz.model.game;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

/**
 * The match's only game timer: it calls one method every 50 ms (see {@link GameBoard#TICK_SECONDS}).
 * Everything in the match (zombies walking, plants shooting, suns, waves, the bomb's fuse)
 * is driven from that one call, so pausing this loop pauses the whole match at once.
 *
 * Plants and zombies still use their own small timers for animations (changing pictures);
 * those are only drawing, not game rules.
 */
public final class GameLoop {

    private Timeline loop;

    public void start(Runnable onTick) {
        stop();
        loop = new Timeline(new KeyFrame(Duration.seconds(GameBoard.TICK_SECONDS), e -> onTick.run()));
        loop.setCycleCount(Timeline.INDEFINITE);
        loop.play();
    }

    public void pause() {
        if (loop != null) {
            loop.pause();
        }
    }

    public void resume() {
        if (loop != null) {
            loop.play();
        }
    }

    public void stop() {
        if (loop != null) {
            loop.stop();
        }
    }
}
