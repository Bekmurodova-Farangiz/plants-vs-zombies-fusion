package pvz.model.plant;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.Image;
import javafx.util.Duration;

import pvz.model.entity.Bullet;
import pvz.model.game.GameBoard;
import pvz.util.ImageAssets;

class PeaShooter extends Plant {

    private static final Image[] ANIMATION_FRAMES = ImageAssets.loadAll(
        "/assets/peashooter_animation/peashooter1.png",
        "/assets/peashooter_animation/peashooter2.png",
        "/assets/peashooter_animation/peashooter3.png"
    );
    // After fusion the plant becomes a tank: its own 4 pictures
    // (idle, charging, firing, smoking barrel).
    private static final Image[] FUSED_FRAMES = ImageAssets.loadAll(
        "/assets/peashooter_fusion_animation/peashooter_fused1.png",
        "/assets/peashooter_fusion_animation/peashooter_fused2.png",
        "/assets/peashooter_fusion_animation/peashooter_fused3.png",
        "/assets/peashooter_fusion_animation/peashooter_fused4.png"
    );
    private static final double SHOOTING_INTERVAL_SECONDS = 2.5;
    private static final Duration FRAME_DURATION = Duration.millis(165);
    private static final int IDLE_FRAME_INDEX = 0;
    private static final int FIRE_FRAME_INDEX = 2;
    private static final int MAX_FUSION_LEVEL = 2;
    private static final double DOUBLE_SHOT_VERTICAL_OFFSET = 18.0;
    // The pea leaves the barrel when the firing picture appears (2 pictures after the start).
    private static final double WIND_UP_SECONDS = FRAME_DURATION.toSeconds() * FIRE_FRAME_INDEX;

    private Timeline animationTimeline;
    private int currentFrame = IDLE_FRAME_INDEX;
    private int fusionLevel = 1;

    public PeaShooter(int row, int col) {
        super(row, col);

        setShootingInterval(SHOOTING_INTERVAL_SECONDS);
        setCooldown(1.5);
        setWaterCost(20);
        resetToIdleFrame();
    }

    private void playShootAnimation() {
        if (isDead() || isInfected()) {
            return;
        }

        stopAnimation();
        resetToIdleFrame();

        // One KeyFrame per picture, so it works for 3 pictures (normal) and 4 pictures (fused).
        Image[] frames = currentFrames();
        animationTimeline = new Timeline();
        for (int i = 0; i < frames.length; i++) {
            final int frameIndex = i;
            animationTimeline.getKeyFrames().add(new KeyFrame(FRAME_DURATION.multiply(i), e -> applyFrame(frameIndex)));
        }
        // Keep the last frame on screen briefly before returning to idle.
        animationTimeline.getKeyFrames().add(new KeyFrame(FRAME_DURATION.multiply(frames.length)));

        animationTimeline.setCycleCount(1);
        animationTimeline.setOnFinished(e -> {
            resetToIdleFrame();
            animationTimeline = null;
        });
        animationTimeline.playFromStart();
    }

    @Override
    public void onRemoved() {
        stopAnimation();
        resetToIdleFrame();
    }

    @Override
    public void onGamePaused() {
        if (animationTimeline != null) {
            animationTimeline.pause();
        }
    }

    @Override
    public void onGameResumed(GameBoard board) {
        if (isInfected()) {
            return;
        }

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
        resetToIdleFrame();
    }

    /** Called by the board when a zombie is in this lane: start the pictures and the wind-up. */
    @Override
    public void act(GameBoard board) {
        playShootAnimation();
        startWindUp(WIND_UP_SECONDS);
    }

    @Override
    protected void releaseShot(GameBoard board) {
        fireShots(board);
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Pea shooters rely on their regular attack cycle rather than a placement ability.
    }

    public boolean canFuse() {
        return fusionLevel < MAX_FUSION_LEVEL;
    }

    @Override
    public boolean canFuseWith(PlantType type) {
        return type == PlantType.PEA_SHOOTER && canFuse();
    }

    @Override
    public void fuse() {
        if (!canFuse()) {
            return;
        }

        fusionLevel++;
        stopAnimation();
        resetToIdleFrame(); // show the tank picture right away
    }

    public int getFusionLevel() {
        return fusionLevel;
    }

    private void resetToIdleFrame() {
        applyFrame(IDLE_FRAME_INDEX);
    }

    private void applyFrame(int frameIndex) {
        Image[] frames = currentFrames();
        currentFrame = Math.min(frameIndex, frames.length - 1);
        getView().setImage(frames[currentFrame]);
    }

    /** Normal pictures before fusion, tank pictures after. */
    private Image[] currentFrames() {
        return fusionLevel > 1 ? FUSED_FRAMES : ANIMATION_FRAMES;
    }

    private void fireShots(GameBoard board) {
        if (isInfected()) {
            return;
        }

        if (fusionLevel <= 1) {
            board.fireBulletFromPlant(this);
            return;
        }

        double bulletX = getShootOriginX() - (Bullet.WIDTH / 2.0);
        double bulletY = getShootOriginY() - (Bullet.HEIGHT / 2.0);

        board.fireBullet(bulletX, bulletY - DOUBLE_SHOT_VERTICAL_OFFSET);
        board.fireBullet(bulletX, bulletY + DOUBLE_SHOT_VERTICAL_OFFSET);
    }

    private void stopAnimation() {
        if (animationTimeline != null) {
            animationTimeline.stop();
            animationTimeline = null;
        }
    }
}
