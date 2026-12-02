package pvz.model.plant;

import pvz.model.game.GameBoard;

/**
 * Shoots ice peas that slow zombies down (the slowing is inside IceBullet).
 * Like the Pea Shooter, the ice pea leaves the barrel after a short wind-up.
 */
class IcePlant extends Plant {

    private static final double SHOOTING_INTERVAL_SECONDS = 2.0;
    private static final double WIND_UP_SECONDS = 0.33;

    public IcePlant(int row, int col) {
        super(row, col, PlantType.ICE_PLANT);

        setShootingInterval(SHOOTING_INTERVAL_SECONDS);
        setCooldown(PlantType.ICE_PLANT.getCooldown());
        setWaterCost(PlantType.ICE_PLANT.getWaterCost());
    }

    /** Called by the board when a zombie is in this lane: the shot winds up, then leaves. */
    @Override
    public void act(GameBoard board) {
        startWindUp(WIND_UP_SECONDS);
    }

    @Override
    protected void releaseShot(GameBoard board) {
        board.fireIceBulletFromPlant(this);
    }

    @Override
    public void specialAbility(GameBoard board) {
        // The ice effect is inside IceBullet, nothing happens on placement.
    }
}
