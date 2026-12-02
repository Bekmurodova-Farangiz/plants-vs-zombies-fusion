package pvz.model.plant;

import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.entity.Damageable;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.util.GameLogger;
import pvz.util.ImageAssets;

public abstract class Plant implements Damageable {

    private static final double DEFAULT_VIEW_SIZE = Math.min(BoardMetrics.CELL_WIDTH, BoardMetrics.CELL_HEIGHT) * 0.83;
    private static final Image DEFAULT_IMAGE = ImageAssets.load("/assets/peashooter.png");
    private static final double INFECTED_OPACITY = 0.6;
    private static final double INFECTED_ROTATION_DEGREES = -7.0;
    private static final double NO_SHOT_ON_THE_WAY = -1;

    private final ImageView view;
    private int health;
    private int row;
    private int col;
    private double secondsSinceLastShot;
    private double windUpSecondsLeft = NO_SHOT_ON_THE_WAY;
    private int cost;
    private double shootingInterval;
    private double cooldown;
    private int waterCost;
    private boolean infected;
    // constructor
    public Plant(int row, int col) {
        view = new ImageView(DEFAULT_IMAGE);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(DEFAULT_VIEW_SIZE);
        view.setFitHeight(DEFAULT_VIEW_SIZE);

        health = 100;
        this.row = row;
        this.col = col;
        cost = 50;
        shootingInterval = 2.0;
        cooldown = 2.0;
        waterCost = 0;
        infected = false;

    }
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
    public ImageView getView() {
        return view;
    }
    public final void configureView() {
        view.setPreserveRatio(shouldPreserveAspectRatio());
        view.setSmooth(true);
        view.setFitWidth(getVisualFitWidth());
        view.setFitHeight(getVisualFitHeight());
        view.setTranslateX(getVisualOffsetX());
        view.setTranslateY(getVisualOffsetY());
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

    public double getShootOriginX() {
        double plantWidth = view.getFitWidth() > 0 ? view.getFitWidth() : view.getBoundsInLocal().getWidth();
        return getCenterX() + (plantWidth / 2.0);
    }

    public double getShootOriginY() {
        return getCenterY();
    }
    public double getVisualFitWidth() {
        return DEFAULT_VIEW_SIZE;
    }

    public double getVisualFitHeight() {
        return DEFAULT_VIEW_SIZE;
    }

    public double getVisualOffsetX() {
        return 0;
    }

    public double getVisualOffsetY() {
        return 0;
    }
    public boolean shouldPreserveAspectRatio() {
        return true;
    }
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
        applyInfectedVisualEffect();
    }
    public void onPlaced(GameBoard board) {
        specialAbility(board);
    }
    public void onRemoved() {
    }
    protected void onInfected() {
    }
    public void onShotFired() {
    }
    public void onGamePaused() {
    }
    public void onGameResumed(GameBoard board) {
    }
    public void onGameEnded() {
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

    /**
     * A shooter calls this from act(): the bullet leaves the barrel after this many
     * seconds of game time (while the "charging" pictures are shown).
     */
    protected void startWindUp(double seconds) {
        windUpSecondsLeft = seconds;
    }

    /** Hook: the wind-up is over, create the bullet(s). Default: nothing. */
    protected void releaseShot(GameBoard board) {
    }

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

    protected void setPlantImage(Image image) {
        view.setViewport(null);
        view.setImage(image);
    }

    protected void setPlantImage(String imagePath) {
        setPlantImage(ImageAssets.load(imagePath));
    }

    public int getWaterCost() {
        return waterCost;
    }

    protected void setWaterCost(int waterCost) {
        this.waterCost = waterCost;
    }

    private void applyInfectedVisualEffect() {
        ColorAdjust infectedTint = new ColorAdjust();
        infectedTint.setHue(0.45);
        infectedTint.setSaturation(0.75);
        infectedTint.setBrightness(-0.18);
        infectedTint.setContrast(0.2);

        Glow infectedGlow = new Glow(0.35);
        infectedGlow.setInput(infectedTint);

        view.setEffect(infectedGlow);
        view.setOpacity(INFECTED_OPACITY);
        view.setRotate(INFECTED_ROTATION_DEGREES);
    }
}
