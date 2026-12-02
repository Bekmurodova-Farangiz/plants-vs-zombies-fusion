package pvz.model.plant;

import pvz.model.entity.ResourceProducer;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;

/** Drops a water drop every 10 seconds; the player clicks it to collect 25 water. */
class WaterPlant extends Plant implements ResourceProducer {

    private static final double PRODUCTION_SECONDS = 10.0;

    private double secondsSinceLastDrop;

    public WaterPlant(int row, int col) {
        super(row, col, PlantType.WATER_PLANT);

        setShootingInterval(0);
        setCooldown(2.5);
        setWaterCost(0);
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

    @Override
    public double getSecondsUntilNextProduction() {
        return PRODUCTION_SECONDS - secondsSinceLastDrop;
    }

    @Override
    public void act(GameBoard board) {
        // Water plants do not shoot: they make water drops in onUpdate(...).
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing special when placed: the water counter starts at 0 by itself.
    }

    @Override
    public void produce(GameBoard board) {
        if (isDead() || isInfected() || board == null) {
            return;
        }

        board.spawnWaterDropFromPlant(this);
        GameLogger.info("WaterPlant produced water! +25");
    }
}
