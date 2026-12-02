package pvz.model.plant;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.util.Duration;

import pvz.model.entity.ResourceProducer;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;
import pvz.util.ImageAssets;

class Sunflower extends Plant implements ResourceProducer {

    private static final Image[] ANIMATION_FRAMES = ImageAssets.loadAll(
        "/assets/sunplant_animation/sunflower1.png",
        "/assets/sunplant_animation/sunflower2.png",
        "/assets/sunplant_animation/sunflower3.png",
        "/assets/sunplant_animation/sunflower4.png",
        "/assets/sunplant_animation/sunflower5.png"
    );
    private static final Image FUSED_IMAGE = ImageAssets.load("/assets/sunflower_double.png");
    private static final double PRODUCTION_SECONDS = 10.0;
    private static final Duration FRAME_DURATION = Duration.millis(150);
    // The "making a sun" animation starts just before the sun appears, so it ends exactly then.
    private static final double ANIMATION_START_SECONDS =
        PRODUCTION_SECONDS - FRAME_DURATION.toSeconds() * ANIMATION_FRAMES.length;
    private static final int BASE_PRODUCTION_AMOUNT = 25;
    private static final int MAX_FUSION_LEVEL = 2;

    private Timeline animationTimeline;   // only the pictures; the game rules use the counter below
    private double secondsSinceLastSun;
    private boolean animationStarted;
    private int fusionLevel = 1;

    public Sunflower(int row, int col) {
        super(row, col);

        setShootingInterval(0);
        setCooldown(2.5);
        resetToIdleFrame();
        setWaterCost(10);
    }

    /** Every game step: count to 10 seconds, play the animation near the end, then make a sun. */
    @Override
    protected void onUpdate(GameBoard board, double seconds) {
        secondsSinceLastSun += seconds;

        if (!animationStarted && secondsSinceLastSun >= ANIMATION_START_SECONDS - 1e-9) {
            animationStarted = true;
            playProductionAnimation();
        }

        if (secondsSinceLastSun >= PRODUCTION_SECONDS - 1e-9) {
            secondsSinceLastSun -= PRODUCTION_SECONDS;
            animationStarted = false;
            produce(board);
        }
    }

    private void playProductionAnimation() {
        if (isDead() || isInfected()) {
            return;
        }

        stopAnimation();
        resetToAnimationStart();

        animationTimeline = new Timeline();

        for (int frameIndex = 1; frameIndex < ANIMATION_FRAMES.length; frameIndex++) {
            final int nextFrameIndex = frameIndex;
            animationTimeline.getKeyFrames().add(
                new KeyFrame(
                    FRAME_DURATION.multiply(frameIndex),
                    e -> applyAnimationFrame(nextFrameIndex)
                )
            );
        }

        animationTimeline.setCycleCount(1);
        animationTimeline.setOnFinished(e -> animationTimeline = null);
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
        if (animationTimeline != null && animationTimeline.getStatus() == Timeline.Status.PAUSED) {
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
        // Sunflowers do not shoot: they make sun in update(...).
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing special when placed: the sun counter starts at 0 by itself.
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

        board.spawnSunFromPlant(this, getProductionAmount());
        resetToIdleFrame();
        GameLogger.info("Sunflower produced sun!");
    }

    private void applyAnimationFrame(int frameIndex) {
        getView().setImage(ANIMATION_FRAMES[frameIndex]);
    }

    private void resetToAnimationStart() {
        applyAnimationFrame(0);
    }

    private void resetToIdleFrame() {
        getView().setImage(getIdleImage());
    }

    private Image getIdleImage() {
        return fusionLevel > 1 ? FUSED_IMAGE : ANIMATION_FRAMES[0];
    }

    private void stopAnimation() {
        if (animationTimeline != null) {
            animationTimeline.stop();
            animationTimeline = null;
        }
    }

    public boolean canFuse() {
        return fusionLevel < MAX_FUSION_LEVEL;
    }

    @Override
    public boolean canFuseWith(PlantType type) {
        return type == PlantType.SUNFLOWER && canFuse();
    }

    @Override
    public void fuse() {
        if (!canFuse()) {
            return;
        }

        fusionLevel++;
        resetToIdleFrame();
    }

    public int getProductionAmount() {
        return BASE_PRODUCTION_AMOUNT * fusionLevel;
    }

    public int getFusionLevel() {
        return fusionLevel;
    }
}
