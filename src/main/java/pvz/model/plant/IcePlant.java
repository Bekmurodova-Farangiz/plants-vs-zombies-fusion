package pvz.model.plant;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.util.Duration;

import pvz.model.game.GameBoard;
import pvz.util.ImageAssets;

/**
 * Shoots ice peas that slow zombies down.
 *
 * It has the same 3-frame shooting animation as the PeaShooter:
 *   frame 1 = idle, frame 2 = charging (the barrel glows), frame 3 = firing (frost blast).
 * The ice pea leaves the barrel on frame 3 (counted in game time, see releaseShot).
 */
class IcePlant extends Plant {

    private static final Image[] ANIMATION_FRAMES = ImageAssets.loadAll(
        "/assets/iceplant_animation/iceplant1.png",
        "/assets/iceplant_animation/iceplant2.png",
        "/assets/iceplant_animation/iceplant3.png"
    );
    private static final double SHOOTING_INTERVAL_SECONDS = 2.0;
    private static final Duration FRAME_DURATION = Duration.millis(165);
    private static final int IDLE_FRAME_INDEX = 0;
    private static final int CHARGE_FRAME_INDEX = 1;
    private static final int FIRE_FRAME_INDEX = 2;
    private static final double WIND_UP_SECONDS = FRAME_DURATION.toSeconds() * FIRE_FRAME_INDEX;

    private Timeline animationTimeline;

    public IcePlant(int row, int col) {
        super(row, col);

        setShootingInterval(SHOOTING_INTERVAL_SECONDS);
        setCooldown(PlantType.ICE_PLANT.getCooldown());
        setWaterCost(PlantType.ICE_PLANT.getWaterCost());
        showFrame(IDLE_FRAME_INDEX);
    }

    /** Called by the board when a zombie is in this lane: start the pictures and the wind-up. */
    @Override
    public void act(GameBoard board) {
        playShootAnimation();
        startWindUp(WIND_UP_SECONDS);
    }

    /** The wind-up is over: the ice pea leaves the barrel (with the firing picture). */
    @Override
    protected void releaseShot(GameBoard board) {
        board.fireIceBulletFromPlant(this);
    }

    @Override
    public void specialAbility(GameBoard board) {
        // The ice effect is inside IceBullet, nothing happens on placement.
    }

    private void playShootAnimation() {
        if (isDead() || isInfected()) {
            return;
        }

        stopAnimation();
        showFrame(IDLE_FRAME_INDEX);

        animationTimeline = new Timeline(
            new KeyFrame(Duration.ZERO, e -> showFrame(IDLE_FRAME_INDEX)),
            new KeyFrame(FRAME_DURATION, e -> showFrame(CHARGE_FRAME_INDEX)),
            new KeyFrame(FRAME_DURATION.multiply(FIRE_FRAME_INDEX), e -> showFrame(FIRE_FRAME_INDEX)),
            // Keep the blast on screen briefly before going back to idle.
            new KeyFrame(FRAME_DURATION.multiply(FIRE_FRAME_INDEX + 1))
        );
        animationTimeline.setOnFinished(e -> {
            showFrame(IDLE_FRAME_INDEX);
            animationTimeline = null;
        });
        animationTimeline.playFromStart();
    }

    // ---------- lifecycle hooks (same rules as PeaShooter) ----------

    @Override
    public void onRemoved() {
        stopAnimation();
        showFrame(IDLE_FRAME_INDEX);
    }

    @Override
    public void onGamePaused() {
        if (animationTimeline != null) {
            animationTimeline.pause();
        }
    }

    @Override
    public void onGameResumed(GameBoard board) {
        if (!isInfected() && animationTimeline != null
                && animationTimeline.getStatus() == Timeline.Status.PAUSED) {
            animationTimeline.play();
        }
    }

    @Override
    protected void onInfected() {
        stopAnimation();
        showFrame(IDLE_FRAME_INDEX);
    }

    @Override
    public void onGameEnded() {
        super.onGameEnded();
        stopAnimation();
        showFrame(IDLE_FRAME_INDEX);
    }

    private void showFrame(int frameIndex) {
        getView().setImage(ANIMATION_FRAMES[frameIndex]);
    }

    private void stopAnimation() {
        if (animationTimeline != null) {
            animationTimeline.stop();
            animationTimeline = null;
        }
    }
}
