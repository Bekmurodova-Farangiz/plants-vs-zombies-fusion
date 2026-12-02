package pvz.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import pvz.model.game.GameBoard;
import pvz.ui.board.BoardRenderer;

/**
 * Drives one match: every 50 ms (GameBoard.TICK_SECONDS) it moves the model forward
 * one step and then lets the view draw the result.
 *
 * This is the only timer of a match. It belongs to the UI: the model (GameBoard) has
 * no timer at all, it only has update(seconds), so tests can drive it by hand.
 */
public final class GameLoop {

    private Timeline loop;

    public void start(GameBoard board, BoardRenderer renderer) {
        stop();
        loop = new Timeline(new KeyFrame(Duration.seconds(GameBoard.TICK_SECONDS), e -> {
            boolean running = !board.isPaused() && !board.isGameOver() && !board.isGameWon();
            board.update(GameBoard.TICK_SECONDS);
            renderer.render(running ? GameBoard.TICK_SECONDS : 0);
        }));
        loop.setCycleCount(Timeline.INDEFINITE);
        loop.play();
    }

    public void stop() {
        if (loop != null) {
            loop.stop();
            loop = null;
        }
    }
}
