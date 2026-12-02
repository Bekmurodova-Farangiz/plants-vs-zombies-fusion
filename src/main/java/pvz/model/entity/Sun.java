package pvz.model.entity;

/**
 * A sun made by a Sunflower. It flies by itself to the sun counter;
 * when it arrives, its value is added to the player's sun.
 */
public class Sun implements Movable {

    private double x;
    private double y;
    private final double targetX;
    private final double targetY;
    private final int value;

    public Sun(double x, double y, double targetX, double targetY) {
        this(x, y, targetX, targetY, 25);
    }

    public Sun(double x, double y, double targetX, double targetY, int value) {
        this.x = x;
        this.y = y;
        this.targetX = targetX;
        this.targetY = targetY;
        this.value = value;
    }

    // Movable: each tick the sun flies 3% of the remaining way to the sun counter.
    @Override
    public void move() {
        x += (targetX - x) * 0.03;
        y += (targetY - y) * 0.03;
    }

    public boolean hasReachedTarget() {
        double dx = targetX - x;
        double dy = targetY - y;
        return Math.sqrt(dx * dx + dy * dy) < 15;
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
}
