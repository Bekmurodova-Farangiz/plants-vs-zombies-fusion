package pvz.model.plant;

import pvz.model.entity.Bullet;
import pvz.model.game.GameBoard;

/**
 * Shoots a pea at the first zombie in its lane every 2.5 seconds.
 * Fused (a second Pea Shooter placed on it) it becomes a tank that fires two peas.
 */
class PeaShooter extends Plant {

    private static final double SHOOTING_INTERVAL_SECONDS = 2.5;
    // The pea leaves the barrel 0.33 s after the shot starts (when the sprite shows the firing picture).
    static final double WIND_UP_SECONDS = 0.33;
    private static final int MAX_FUSION_LEVEL = 2;
    private static final double DOUBLE_SHOT_VERTICAL_OFFSET = 18.0;

    private int fusionLevel = 1;

    public PeaShooter(int row, int col) {
        super(row, col, PlantType.PEA_SHOOTER);

        setShootingInterval(SHOOTING_INTERVAL_SECONDS);
        setCooldown(1.5);
        setWaterCost(20);
    }

    /** Called by the board when a zombie is in this lane: the shot winds up, then leaves. */
    @Override
    public void act(GameBoard board) {
        startWindUp(WIND_UP_SECONDS);
    }

    @Override
    protected void releaseShot(GameBoard board) {
        if (fusionLevel <= 1) {
            board.fireBulletFromPlant(this);
            return;
        }

        double bulletX = getShootOriginX() - (Bullet.WIDTH / 2.0);
        double bulletY = getShootOriginY() - (Bullet.HEIGHT / 2.0);

        board.fireBullet(bulletX, bulletY - DOUBLE_SHOT_VERTICAL_OFFSET);
        board.fireBullet(bulletX, bulletY + DOUBLE_SHOT_VERTICAL_OFFSET);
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
        if (canFuse()) {
            fusionLevel++;
        }
    }

    @Override
    public int getFusionLevel() {
        return fusionLevel;
    }
}
