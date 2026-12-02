package pvz.model.plant;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.util.Duration;

import pvz.model.entity.ResourceProducer;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;
import pvz.util.ImageAssets;

class WaterPlant extends Plant implements ResourceProducer {

    private static final Image[] ANIMATION_FRAMES = ImageAssets.loadAll(
        "/assets/waterplant1.png",
        "/assets/waterplant2.png",
        "/assets/waterplant3.png",
        "/assets/waterplant4.png"
    );
    private static final double PRODUCTION_SECONDS = 10.0;
    private static final Duration FRAME_DURATION = Duration.seconds(0.3);

    private Timeline animationTimeline;   // only the pictures (an endless loop); the rules use the counter
    private double secondsSinceLastDrop;
    private int currentFrame;

    public WaterPlant(int row, int col) {
        super(row, col);

        setShootingInterval(0);
        setCooldown(2.5);
        setWaterCost(0);
        resetToIdleFrame();
        startAnimation();
    }

    /** Every game step: count to 10 seconds, then make a water drop. */
    @Override
    protected void onUpdate(GameBoard board, double seconds) {
        secondsSinceLastDrop += seconds;

        if (secondsSinceLastDrop >= PRODUCTION_SECONDS - 1e-9) {
            secondsSinceLastDrop -= PRODUCTION_SECONDS;
            produce(board);
        }
    }

    private void startAnimation() {
        if (isInfected()) {
            return;
        }

        stopAnimation();

        animationTimeline = new Timeline(
            new KeyFrame(FRAME_DURATION, e -> advanceAnimationFrame())
        );
        animationTimeline.setCycleCount(Timeline.INDEFINITE);
        animationTimeline.playFromStart();
    }

    @Override
    public void onGamePaused() {
        if (animationTimeline != null && animationTimeline.getStatus() == Timeline.Status.RUNNING) {
            animationTimeline.pause();
        }
    }

    @Override
    public void onGameResumed(GameBoard board) {
        if (isDead() || isInfected()) {
            return;
        }

        if (animationTimeline == null || animationTimeline.getStatus() == Timeline.Status.STOPPED) {
            startAnimation();
        } else if (animationTimeline.getStatus() == Timeline.Status.PAUSED) {
            animationTimeline.play();
        }
    }

    @Override
    protected void onInfected() {
        stopAnimation();
        resetToIdleFrame();
    }

    @Override
    public void onGameEnded() {
        super.onGameEnded();
        stopAnimation();
    }

    @Override
    public void act(GameBoard board) {
        // Water plants do not shoot: they make water drops in update(...).
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing special when placed: the water counter starts at 0 by itself.
    }

    @Override
    public void onRemoved() {
        stopAnimation();
    }

    @Override
    public void produce(GameBoard board) {
        if (isDead() || isInfected() || board == null) {
            return;
        }

        board.spawnWaterDropFromPlant(this);
        GameLogger.info("WaterPlant produced water! +25");
    }

    private void advanceAnimationFrame() {
        if (isInfected()) {
            return;
        }

        currentFrame = (currentFrame + 1) % ANIMATION_FRAMES.length;
        getView().setImage(ANIMATION_FRAMES[currentFrame]);
    }

    private void resetToIdleFrame() {
        currentFrame = 0;
        getView().setImage(ANIMATION_FRAMES[currentFrame]);
    }

    private void stopAnimation() {
        if (animationTimeline != null) {
            animationTimeline.stop();
            animationTimeline = null;
        }
    }
}
