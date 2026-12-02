package pvz.model.zombie;

import pvz.model.entity.Attackable;
import pvz.model.entity.Damageable;
import pvz.model.entity.Movable;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.model.plant.Plant;
import pvz.util.GameLogger;

/**
 * A zombie walking left along its row: position, health, speed, status effects.
 *
 * MODEL only: no pictures here. Its sprite in pvz.ui.board reads x, row, type,
 * isTrapped(), isSlowed(), getAnimationFrame(), ... and draws it.
 */
public abstract class Zombie implements Movable, Attackable, Damageable {

    /** Normal body size on the board (a zombie is drawn and collides as a 130 x 130 square). */
    public static final double BODY_SIZE = 130;
    private static final int DEFAULT_SCORE_VALUE = 10;
    private static final double HEAL_GLOW_SECONDS = 0.6;
    private static final double RISE_SECONDS = 0.8;

    private final ZombieType type;
    private double x;               // left edge of the zombie, in board pixels
    private double bodyWidth = BODY_SIZE;
    private double scale = 1.0;
    private int health;
    private int maxHealth;
    private boolean moving;
    private final int row;
    private double speed;
    private int attackDamage;
    private long trappedUntilMillis;
    private long pausedTrapRemainingMillis;
    // Slow status (from the Ice Plant)
    private double slowFactor = 1.0;
    private long slowedUntilMillis;
    private long pausedSlowRemainingMillis;
    // Short visual states (counted in game time, read by the sprite)
    private double healGlowSecondsLeft;
    private double riseSecondsLeft;

    public Zombie(int row, ZombieType type) {
        this.row = row;
        this.type = type;
        health = 100;
        maxHealth = health;
        moving = true;
        speed = 1.0;
        attackDamage = 1;
    }

    public ZombieType getType() {
        return type;
    }

    // ---------- position and size ----------

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    /** Top of the zombie's 130 x 130 box: 10 px below the top of its row. */
    public double getY() {
        return row * BoardMetrics.CELL_HEIGHT + 10;
    }

    public int getRow() {
        return row;
    }

    /** Drawing / body size factor: 1.0 normally, bigger for the Summon Captain. */
    public double getScale() {
        return scale;
    }

    /** Makes the zombie bigger or smaller, around its centre (picture AND body). */
    protected void setScale(double scale) {
        this.scale = scale;
    }

    /** A thinner zombie (the parasite) has a narrower body than its 130 px box. */
    protected void setBodyWidth(double bodyWidth) {
        this.bodyWidth = bodyWidth;
    }

    /** Left edge of the body used for collisions (bullets, plants). */
    public double getBodyLeft() {
        double grow = (BODY_SIZE * scale - BODY_SIZE) / 2.0;   // scaling grows the box around its centre
        return x - grow;
    }

    public double getBodyRight() {
        return getBodyLeft() + bodyWidth * scale;
    }

    // ---------- Damageable ----------

    @Override
    public void takeDamage(int damage) {
        if (damage <= 0) {
            return;
        }

        health -= damage;
        GameLogger.info("Zombie health: " + health);
    }

    public void heal(int amount) {
        if (amount <= 0 || !isAlive()) {
            return;
        }

        // A zombie can never be healed above the health it started with.
        health = Math.min(maxHealth, health + amount);
        healGlowSecondsLeft = HEAL_GLOW_SECONDS;
    }

    public int getMaxHealth() {
        return maxHealth;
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

    // ---------- moving ----------

    @Override
    public void move() {
        moveLeft();
    }

    public void moveLeft() {
        if (!moving || isTrapped()) {
            return;
        }

        x -= getCurrentSpeed();
    }

    public void stopMoving() {
        moving = false;
    }

    public void startMoving() {
        moving = true;
    }

    /** The match is over or the zombie died: it never moves again. */
    public void stopAllActions() {
        moving = false;
    }

    public void onSpawn(GameBoard board) {
        specialAbility(board);
    }

    public abstract void act(GameBoard board);

    public abstract void specialAbility(GameBoard board);

    public double getSpeed() {
        return speed;
    }

    protected void setSpeed(double speed) {
        this.speed = speed;
    }

    /** Speed after status effects (a frozen zombie walks slower). */
    public double getCurrentSpeed() {
        return isSlowed() ? speed * slowFactor : speed;
    }

    protected void setHealth(int health) {
        this.health = health;
        this.maxHealth = health;
    }

    /**
     * Points the player gets for killing this zombie.
     * Subclasses override it (dynamic binding): stronger zombies are worth more.
     */
    public int getScoreValue() {
        return DEFAULT_SCORE_VALUE;
    }

    // ---------- pause ----------

    public void pauseActions() {
        if (isTrapped()) {
            pausedTrapRemainingMillis = Math.max(0, trappedUntilMillis - System.currentTimeMillis());
        }
        if (isSlowed()) {
            pausedSlowRemainingMillis = Math.max(0, slowedUntilMillis - System.currentTimeMillis());
        }
    }

    public void resumeActions() {
        if (pausedTrapRemainingMillis > 0) {
            trappedUntilMillis = System.currentTimeMillis() + pausedTrapRemainingMillis;
            pausedTrapRemainingMillis = 0;
        }
        if (pausedSlowRemainingMillis > 0) {
            slowedUntilMillis = System.currentTimeMillis() + pausedSlowRemainingMillis;
            pausedSlowRemainingMillis = 0;
        }
    }

    // ---------- attacking ----------

    public int getAttackDamage() {
        return attackDamage;
    }

    @Override
    public void attack(Plant target) {
        if (target == null || target.isInfected()) {
            return;
        }

        target.takeDamage(getAttackDamage());
    }

    /**
     * Called by the board when this zombie touches a plant.
     * Each zombie type decides what contact means (polymorphism),
     * so the board never has to check the concrete zombie class.
     *
     * @return true if the zombie is blocked by the plant and stops moving
     */
    public boolean onPlantContact(Plant plant) {
        attack(plant);
        return true;
    }

    protected void setAttackDamage(int attackDamage) {
        this.attackDamage = attackDamage;
    }

    public void applyStatMultipliers(double healthMultiplier, double speedMultiplier) {
        // Coercion polymorphism: int health is widened to double during multiplication,
        // then the scaled result is explicitly narrowed back to int for gameplay state.
        health = Math.max(1, (int) Math.round(health * healthMultiplier));
        maxHealth = health;
        speed = Math.max(0.1, speed * speedMultiplier);
    }

    // ---------- status effects ----------

    public void trapForSeconds(double seconds) {
        long durationMillis = Math.max(0L, (long) (seconds * 1000));
        long now = System.currentTimeMillis();

        trappedUntilMillis = Math.max(trappedUntilMillis, now) + durationMillis;
    }

    public boolean isTrapped() {
        return System.currentTimeMillis() < trappedUntilMillis;
    }

    /** Slows the zombie: factor 0.5 = half speed, for the given seconds. */
    public void applySlow(double factor, double seconds) {
        if (seconds <= 0 || isDead()) {
            return;
        }

        slowFactor = Math.max(0.1, Math.min(1.0, factor));
        slowedUntilMillis = System.currentTimeMillis() + (long) (seconds * 1000);
    }

    public boolean isSlowed() {
        return System.currentTimeMillis() < slowedUntilMillis;
    }

    /** Called by the board every game step, also while the zombie is eating or trapped. */
    public void updateStatusEffects() {
        if (!isTrapped()) {
            pausedTrapRemainingMillis = 0;
        }
        if (!isSlowed() && slowedUntilMillis != 0 && pausedSlowRemainingMillis == 0) {
            slowedUntilMillis = 0;
            slowFactor = 1.0;
        }
        healGlowSecondsLeft = Math.max(0, healGlowSecondsLeft - GameBoard.TICK_SECONDS);
        riseSecondsLeft = Math.max(0, riseSecondsLeft - GameBoard.TICK_SECONDS);
    }

    // ---------- what the sprite needs to know ----------

    /** Which picture of this zombie's animation to show (0 = walking). Animated zombies override it. */
    public int getAnimationFrame() {
        return 0;
    }

    /** How high above the ground the zombie is (the Jumper in the air). 0 = on the ground. */
    public double getLiftHeight() {
        return 0;
    }

    /** 0..1: how strongly the green "I was healed" glow shows (0 = no glow). */
    public double getHealGlow() {
        if (healGlowSecondsLeft <= 0) {
            return 0;
        }
        double t = HEAL_GLOW_SECONDS - healGlowSecondsLeft;   // seconds since the heal
        return t < 0.2 ? t / 0.2 : Math.max(0, (HEAL_GLOW_SECONDS - t) / 0.4);
    }

    /** A summoned zombie climbs out of the ground: starts the 0.8 s rise. */
    public void startRisingFromGround() {
        riseSecondsLeft = RISE_SECONDS;
    }

    /** 0..1: how far it still is below the ground (1 = just started rising, 0 = fully up). */
    public double getRiseRemaining() {
        return riseSecondsLeft / RISE_SECONDS;
    }
}
