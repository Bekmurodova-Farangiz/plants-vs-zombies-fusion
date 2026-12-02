package pvz.model.zombie;

import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import pvz.model.entity.Attackable;
import pvz.model.entity.Damageable;
import pvz.model.entity.Movable;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.model.plant.Plant;
import pvz.util.GameLogger;
import pvz.util.ImageAssets;

public abstract class Zombie implements Movable, Attackable, Damageable {

    private static final Image DEFAULT_IMAGE = ImageAssets.load("/assets/zombie.png");
    private static final Image CAGE_IMAGE = ImageAssets.load("/assets/cage.png");
    private static final double VIEW_WIDTH = 130;
    private static final double VIEW_HEIGHT = 130;
    private static final int DEFAULT_SCORE_VALUE = 10;

    private final Pane view;
    private final ImageView bodyView;
    private final ImageView cageView;
    private int health;
    private int maxHealth;
    private boolean moving;
    private Timeline movementTimeline;
    private int row;
    private double speed;
    private int attackDamage;
    private long trappedUntilMillis;
    private long pausedTrapRemainingMillis;
    // Slow status (from the Ice Plant)
    private double slowFactor = 1.0;
    private long slowedUntilMillis;
    private long pausedSlowRemainingMillis;

    //constructor
    public Zombie(int row) {
        bodyView = new ImageView(DEFAULT_IMAGE);
        bodyView.setFitWidth(VIEW_WIDTH);
        bodyView.setFitHeight(VIEW_HEIGHT);
        bodyView.setPreserveRatio(true);

        cageView = new ImageView(CAGE_IMAGE);
        cageView.setFitWidth(BoardMetrics.CELL_WIDTH);
        cageView.setFitHeight(BoardMetrics.CELL_HEIGHT);
        cageView.setPreserveRatio(true);
        cageView.setVisible(false);
        cageView.setMouseTransparent(true);

        view = new Pane();
        view.setPrefSize(VIEW_WIDTH, VIEW_HEIGHT);
        view.setMinSize(VIEW_WIDTH, VIEW_HEIGHT);
        view.setMaxSize(VIEW_WIDTH, VIEW_HEIGHT);
        view.resize(VIEW_WIDTH, VIEW_HEIGHT);
        view.setPickOnBounds(false);
        view.setMouseTransparent(true);

        bodyView.setLayoutX(0);
        bodyView.setLayoutY(0);
        cageView.setLayoutX((VIEW_WIDTH - BoardMetrics.CELL_WIDTH) / 2.0);
        cageView.setLayoutY((VIEW_HEIGHT - BoardMetrics.CELL_HEIGHT) / 2.0);
        view.getChildren().addAll(bodyView, cageView);

        health = 100;
        maxHealth = health;
        moving = true;
        this.row = row;
        speed = 1.0;
        attackDamage = 1;
    }

    public Node getView() {
        return view;
    }

    public ImageView getBodyView() {
        return bodyView;
    }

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

    @Override
    public void move() {
        moveLeft();
    }

    public void moveLeft() {
        if (!moving || isTrapped()) {
            return;
        }

        view.setTranslateX(view.getTranslateX() - getCurrentSpeed());
    }
    public void stopMoving() {
        moving = false;
    }

    public void startMoving() {
        moving = true;
    }
    public void setMovementTimeline(Timeline movementTimeline) {
        this.movementTimeline = movementTimeline;
    }

    public void stopAllActions() {
        moving = false;

        if (movementTimeline != null) {
            movementTimeline.stop();
        }
    }

    public void onSpawn(GameBoard board) {
        specialAbility(board);
    }

    public abstract void act(GameBoard board);

    public abstract void specialAbility(GameBoard board);

    public int getRow() {
        return row;
    }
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

    protected void setZombieImage(Image image) {
        bodyView.setImage(image);
    }

    protected void setZombieImage(String imagePath) {
        setZombieImage(ImageAssets.load(imagePath));
    }
    public void pauseActions() {
        if (isTrapped()) {
            pausedTrapRemainingMillis = Math.max(0, trappedUntilMillis - System.currentTimeMillis());
        }
        if (isSlowed()) {
            pausedSlowRemainingMillis = Math.max(0, slowedUntilMillis - System.currentTimeMillis());
        }

        if (movementTimeline != null) {
            movementTimeline.pause();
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

        if (movementTimeline != null) {
            movementTimeline.play();
        }
    }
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
     * Called by GameBoard when this zombie touches a plant.
     * Each zombie type decides what contact means (polymorphism),
     * so GameBoard never has to check the concrete zombie class.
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

    public void trapForSeconds(double seconds) {
        long durationMillis = Math.max(0L, (long) (seconds * 1000));
        long now = System.currentTimeMillis();

        trappedUntilMillis = Math.max(trappedUntilMillis, now) + durationMillis;
        cageView.setVisible(durationMillis > 0);
    }

    public boolean isTrapped() {
        return System.currentTimeMillis() < trappedUntilMillis;
    }

    /**
     * Slows the zombie: factor 0.5 = half speed, for the given seconds.
     * The body gets a blue "frozen" tint while the effect lasts.
     */
    public void applySlow(double factor, double seconds) {
        if (seconds <= 0 || isDead()) {
            return;
        }

        slowFactor = Math.max(0.1, Math.min(1.0, factor));
        slowedUntilMillis = System.currentTimeMillis() + (long) (seconds * 1000);
        bodyView.setEffect(createFrozenTint());
    }

    public boolean isSlowed() {
        return System.currentTimeMillis() < slowedUntilMillis;
    }

    public void updateStatusEffects() {
        if (!isTrapped() && cageView.isVisible()) {
            cageView.setVisible(false);
            pausedTrapRemainingMillis = 0;
        }
        if (!isSlowed() && slowedUntilMillis != 0 && pausedSlowRemainingMillis == 0) {
            slowedUntilMillis = 0;
            slowFactor = 1.0;
            bodyView.setEffect(null);
        }
    }

    private static ColorAdjust createFrozenTint() {
        ColorAdjust frozen = new ColorAdjust();
        frozen.setHue(1.0);
        frozen.setSaturation(0.25);
        frozen.setBrightness(0.12);
        return frozen;
    }

    public double getVisualWidth() {
        return VIEW_WIDTH;
    }
}
