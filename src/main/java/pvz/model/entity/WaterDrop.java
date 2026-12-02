package pvz.model.entity;

/**
 * A water drop made by a Water Plant. The player clicks it to collect it;
 * then it "evaporates" for a few game steps and disappears.
 * (WaterDrop is not Movable: it never moves.)
 */
public class WaterDrop {

    private static final int EVAPORATE_STEPS = 8;

    private final double x;
    private final double y;
    private final int value = 25;
    private boolean collected;
    private int stepsSinceCollected;

    public WaterDrop(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getValue() {
        return value;
    }

    public boolean isCollected() {
        return collected;
    }

    public void collect() {
        collected = true;
    }

    /** One game step: a collected drop evaporates. */
    public void update() {
        if (collected) {
            stepsSinceCollected++;
        }
    }

    /** How many game steps ago it was collected (the sprite shrinks and fades it). */
    public int getStepsSinceCollected() {
        return stepsSinceCollected;
    }

    public boolean isFinished() {
        return collected && stepsSinceCollected > EVAPORATE_STEPS;
    }
}
