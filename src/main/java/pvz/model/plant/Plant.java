package pvz.model.plant;

import pvz.model.entity.Damageable;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;

/**
 * A plant on the board: its cell, health, costs and rules.
 *
 * MODEL only: no pictures here. How a plant looks (images, animations, the green
 * "infected" tint) is decided by its sprite in pvz.ui.board, which reads this
 * object's state (type, infected, fusion level, shot count, ...).
 */
public abstract class Plant implements Damageable {

    /** Size of a plant's body on the board (its hitbox), centred in its cell. */
    public static final double BODY_SIZE = Math.min(BoardMetrics.CELL_WIDTH, BoardMetrics.CELL_HEIGHT) * 0.83;
    private static final double NO_SHOT_ON_THE_WAY = -1;

    private final PlantType type;
    private int health;
    private final int row;
    private final int col;
    private int cost;
    private double shootingInterval;
    private double cooldown;
    private int waterCost;
    private boolean infected;
    private double secondsSinceLastShot;
    private double windUpSecondsLeft = NO_SHOT_ON_THE_WAY;
    private int shotCount;

    public Plant(int row, int col, PlantType type) {
        this.type = type;
        this.row = row;
        this.col = col;
        health = 100;
        cost = 50;
        shootingInterval = 2.0;
        cooldown = 2.0;
        waterCost = 0;
        infected = false;
    }

    // ---------- Damageable ----------

    @Override
    public void takeDamage(int damage) {
        if (damage <= 0) {
            return;
        }

        health -= damage;
        GameLogger.info("Plant health: " + health);
    }

    public void heal(int amount) {
        if (amount <= 0 || !isAlive()) {
            return;
        }

        health += amount;
    }

    @Override
    public int getHealth() {
        return health;
    }

    @Override
    public boolean isAlive() {
        return health > 0;
    }

    @Override
    public boolean isDead() {
        return !isAlive();
    }

    // ---------- position on the board ----------

    public PlantType getType() {
        return type;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public double getCenterX() {
        return (col * BoardMetrics.CELL_WIDTH) + (BoardMetrics.CELL_WIDTH / 2.0);
    }

    public double getCenterY() {
        return (row * BoardMetrics.CELL_HEIGHT) + (BoardMetrics.CELL_HEIGHT / 2.0);
    }

    /** Left edge of the plant's body (used for collisions with zombies). */
    public double getLeft() {
        return getCenterX() - BODY_SIZE / 2.0;
    }

    /** Right edge of the plant's body. */
    public double getRight() {
        return getCenterX() + BODY_SIZE / 2.0;
    }

    /** Where a pea leaves the barrel: the right edge of the plant, at its middle height. */
    public double getShootOriginX() {
        return getRight();
    }

    public double getShootOriginY() {
        return getCenterY();
    }

    // ---------- infection, fusion ----------

    public boolean blocksZombies() {
        return !infected;
    }

    public boolean isInfected() {
        return infected;
    }

    public void infect() {
        if (infected || isDead()) {
            return;
        }

        infected = true;
        onInfected();
    }

    /** Hook: a subclass can react to being infected (for example the bomb is defused). */
    protected void onInfected() {
    }

    /**
     * Fusion hooks. By default a plant cannot be fused;
     * fusable plants (PeaShooter, Sunflower) override these.
     */
    public boolean canFuseWith(PlantType type) {
        return false;
    }

    public void fuse() {
    }

    /** 1 = normal, 2 = fused. Plants that cannot fuse always stay at 1. */
    public int getFusionLevel() {
        return 1;
    }

    // ---------- life cycle ----------

    public void onPlaced(GameBoard board) {
        specialAbility(board);
    }

    public abstract void act(GameBoard board);

    public abstract void specialAbility(GameBoard board);

    /**
     * Called by the board every game step (TICK_SECONDS) while the plant is alive and
     * not infected. Template Method: the fixed part (a shot that is winding up) is here
     * and cannot be overridden; each plant adds its own timing in onUpdate(...).
     */
    public final void update(GameBoard board, double seconds) {
        if (windUpSecondsLeft != NO_SHOT_ON_THE_WAY) {
            windUpSecondsLeft -= seconds;
            if (windUpSecondsLeft <= 1e-9) {
                windUpSecondsLeft = NO_SHOT_ON_THE_WAY;
                releaseShot(board);
            }
        }

        onUpdate(board, seconds);
    }

    /** Hook for plants with their own timing (sun, water, the bomb's fuse). Default: nothing. */
    protected void onUpdate(GameBoard board, double seconds) {
    }

    // ---------- shooting ----------

    /**
     * Counts the time for automatic shooting.
     * @return true once every getShootingInterval() seconds (never for plants that do not shoot)
     */
    public boolean tickShotTimer(double seconds) {
        if (shootingInterval <= 0) {
            return false;
        }

        secondsSinceLastShot += seconds;
        if (secondsSinceLastShot < shootingInterval - 1e-9) {
            return false;
        }

        secondsSinceLastShot -= shootingInterval;
        return true;
    }

    /**
     * A shooter calls this from act(): the bullet leaves the barrel after this many
     * seconds of game time (while the sprite shows the "charging" pictures).
     */
    protected void startWindUp(double seconds) {
        windUpSecondsLeft = seconds;
        shotCount++;
    }

    /** Hook: the wind-up is over, create the bullet(s). Default: nothing. */
    protected void releaseShot(GameBoard board) {
    }

    /** How many shots this plant has started. The sprite plays the shoot animation when it changes. */
    public int getShotCount() {
        return shotCount;
    }

    // ---------- numbers ----------

    public int getCost() {
        return cost;
    }

    public double getShootingInterval() {
        return shootingInterval;
    }

    protected void setShootingInterval(double shootingInterval) {
        this.shootingInterval = shootingInterval;
    }

    protected void setHealth(int health) {
        this.health = health;
    }

    public double getCooldown() {
        return cooldown;
    }

    protected void setCooldown(double cooldown) {
        this.cooldown = cooldown;
    }

    public int getWaterCost() {
        return waterCost;
    }

    protected void setWaterCost(int waterCost) {
        this.waterCost = waterCost;
    }
}
