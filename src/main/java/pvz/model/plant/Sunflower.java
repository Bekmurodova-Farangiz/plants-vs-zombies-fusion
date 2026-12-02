package pvz.model.plant;

import pvz.model.entity.ResourceProducer;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;

/** Makes 25 sun every 10 seconds (50 when fused with a second Sunflower). */
class Sunflower extends Plant implements ResourceProducer {

    private static final double PRODUCTION_SECONDS = 10.0;
    private static final int BASE_PRODUCTION_AMOUNT = 25;
    private static final int MAX_FUSION_LEVEL = 2;

    private double secondsSinceLastSun;
    private int fusionLevel = 1;

    public Sunflower(int row, int col) {
        super(row, col, PlantType.SUNFLOWER);

        setShootingInterval(0);
        setCooldown(2.5);
        setWaterCost(10);
    }

    /** Every game step: count to 10 seconds, then make a sun. */
    @Override
    protected void onUpdate(GameBoard board, double seconds) {
        secondsSinceLastSun += seconds;

        if (secondsSinceLastSun >= PRODUCTION_SECONDS - 1e-9) {
            secondsSinceLastSun -= PRODUCTION_SECONDS;
            produce(board);
        }
    }

    @Override
    public double getSecondsUntilNextProduction() {
        return PRODUCTION_SECONDS - secondsSinceLastSun;
    }

    @Override
    public void act(GameBoard board) {
        // Sunflowers do not shoot: they make sun in onUpdate(...).
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing special when placed: the sun counter starts at 0 by itself.
    }

    @Override
    public void produce(GameBoard board) {
        if (isDead() || isInfected() || board == null) {
            return;
        }

        board.spawnSunFromPlant(this, getProductionAmount());
        GameLogger.info("Sunflower produced sun!");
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
        if (canFuse()) {
            fusionLevel++;
        }
    }

    public int getProductionAmount() {
        return BASE_PRODUCTION_AMOUNT * fusionLevel;
    }

    @Override
    public int getFusionLevel() {
        return fusionLevel;
    }
}
