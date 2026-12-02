package pvz.model.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import javafx.scene.Node;
import javafx.scene.layout.Pane;

import pvz.level.Level;
import pvz.model.entity.Damageable;
import pvz.model.entity.Movable;
import pvz.model.plant.Plant;
import pvz.model.plant.PlantType;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieType;
import pvz.shop.MatchModifiers;
import pvz.util.PolymorphismUtils;

/**
 * One match on the 5 x 10 board.
 *
 * GameBoard is a FACADE: the rest of the game (GameApp, the HUD, the plants and
 * zombies) only talks to this class, but GameBoard does not do the work itself.
 * It delegates each job to a small helper class (composition):
 * <ul>
 *   <li>{@link SpawnController}   - waves and new zombies</li>
 *   <li>{@link CombatSystem}      - shooting, bullets, collisions, damage</li>
 *   <li>{@link PlacementService}  - placing, fusing and removing plants</li>
 *   <li>{@link AbilityManager}    - the cage and the shovel</li>
 *   <li>{@link CollectibleSystem} - suns and water drops</li>
 * </ul>
 * The helpers share one {@link BoardState} (the lists of plants, zombies, ...)
 * and never call each other directly: when one needs another, it asks GameBoard
 * (for example CombatSystem calls board.removePlant(...) when a zombie eats a plant).
 * GameBoard itself keeps only the match state (running / paused / won / lost),
 * the event listeners and the game loop.
 *
 * Game loop: everything in a match happens in {@link #update(double)}, in small fixed
 * steps of {@link #TICK_SECONDS}. One GameLoop timer calls it; a test can call it
 * directly, e.g. update(5.0) simulates five seconds.
 */
public class GameBoard extends Pane {

    /** Length of one game step: 50 ms (20 steps per second). */
    public static final double TICK_SECONDS = 0.05;

    private final Level level;
    private final Difficulty difficulty;
    private final ResourceManager resources;
    private final WaveManager waveManager;
    private final GameLoop gameLoop;
    private final MatchModifiers modifiers;

    private final BoardState state;
    private final SpawnController spawner;
    private final CombatSystem combat;
    private final PlacementService placement;
    private final AbilityManager abilities;
    private final CollectibleSystem collectibles;

    private GameState gameState = GameState.RUNNING;
    private boolean disposed;
    private double unusedSeconds;   // time received by update(...) but not yet used for a full step
    // Observer pattern: GameBoard is the "subject"; these objects are notified of game events.
    private final List<GameEventListener> listeners = new ArrayList<>();

    // Constructor (Dependency Inversion Principle):
    // the client (GameApp) creates the shared services and injects them here.
    public GameBoard(Level level,
                     Difficulty difficulty,
                     ResourceManager resources,
                     WaveManager waveManager,
                     GameLoop gameLoop,
                     CageAbility cage) {
        // Constructor chaining: no upgrades -> default MatchModifiers.
        this(level, difficulty, resources, waveManager, gameLoop, cage, new MatchModifiers());
    }

    public GameBoard(Level level,
                     Difficulty difficulty,
                     ResourceManager resources,
                     WaveManager waveManager,
                     GameLoop gameLoop,
                     CageAbility cage,
                     MatchModifiers modifiers) {
        if (level == null || difficulty == null || resources == null
                || waveManager == null || gameLoop == null || cage == null || modifiers == null) {
            throw new IllegalArgumentException("GameBoard dependencies must not be null.");
        }
        this.level = level;
        this.difficulty = difficulty;
        this.resources = resources;
        this.waveManager = waveManager;
        this.gameLoop = gameLoop;
        this.modifiers = modifiers;

        // The helpers are PARTS of this board (composition): created here, they live and die with it.
        this.state = new BoardState(level);
        this.spawner = new SpawnController(this, state, level, difficulty.getSettings(), waveManager);
        this.combat = new CombatSystem(this, state, modifiers);
        this.placement = new PlacementService(this, state, resources);
        this.abilities = new AbilityManager(this, state, resources, cage);
        this.collectibles = new CollectibleSystem(this, state, resources);

        setPrefSize(BoardMetrics.COLUMNS * BoardMetrics.CELL_WIDTH, BoardMetrics.ROWS * BoardMetrics.CELL_HEIGHT);
        setPickOnBounds(false);

        spawner.start();
        gameLoop.start(() -> update(TICK_SECONDS));
    }

    // ---------- the game loop ----------

    /**
     * Moves the match forward by this many seconds, in fixed steps of TICK_SECONDS.
     * Nothing happens while the match is paused, won or lost.
     */
    public void update(double seconds) {
        if (!isRunning() || seconds <= 0) {
            return;
        }

        unusedSeconds += seconds;
        // The tiny tolerance avoids losing a step to rounding (0.05 is not exact in binary).
        while (unusedSeconds >= TICK_SECONDS - 1e-9 && isRunning()) {
            unusedSeconds -= TICK_SECONDS;
            step();
        }
    }

    /** One fixed game step, always in the same order. */
    private void step() {
        spawner.update(TICK_SECONDS);          // wave countdowns, new zombies
        combat.updateZombies();                // walk, eat, special abilities, reach the house
        combat.updatePlants(TICK_SECONDS);     // shoot, produce sun / water, bomb fuse
        combat.updateBullets();                // fly and hit
        collectibles.update();                 // suns fly to the counter, water drops fade
        spawner.startNextWaveIfCleared();      // next wave, or won
    }

    // ---------- Observer pattern: register listeners and notify them ----------

    public void addGameEventListener(GameEventListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Listener must not be null.");
        }
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeGameEventListener(GameEventListener listener) {
        listeners.remove(listener);
    }

    // Loops over a copy, so a listener may safely remove itself.
    void notifyListeners(Consumer<GameEventListener> event) {
        for (GameEventListener listener : new ArrayList<>(listeners)) {
            event.accept(listener);
        }
    }

    // ---------- the board's pictures (used by the helpers) ----------

    void addView(Node view) {
        getChildren().add(view);
    }

    void removeView(Node view) {
        getChildren().remove(view);
    }

    // ---------- zombies and waves (SpawnController) ----------

    /** Used by the Summon Captain to call extra zombies. */
    public Zombie spawnZombie(ZombieType type, int row) {
        return spawner.spawnZombie(type, row);
    }

    public int getCurrentWave() {
        return waveManager.getCurrentWave();
    }

    public int getTotalWaves() {
        return waveManager.getTotalWaves();
    }

    public double getWaveProgress() {
        return waveManager.getProgress();
    }

    // ---------- fighting (CombatSystem) ----------

    public void fireBulletFromPlant(Plant plant) {
        combat.fireBulletFromPlant(plant);
    }

    public void fireBullet(double bulletX, double bulletY) {
        combat.fireBullet(bulletX, bulletY);
    }

    public void fireIceBulletFromPlant(Plant plant) {
        combat.fireIceBulletFromPlant(plant);
    }

    public void damageZombiesInArea(int centerRow, int centerCol, BlastArea blastArea, int damage) {
        combat.damageZombiesInArea(centerRow, centerCol, blastArea, damage);
    }

    public int getBulletDamage() {
        return modifiers.getBulletDamage();
    }

    // ---------- plants (PlacementService) ----------

    public void setSelectedPlantType(PlantType type) {
        abilities.deactivateAll();   // choosing a plant card puts the cage / shovel away
        placement.setSelectedPlantType(type);
    }

    public PlantType getSelectedPlantType() {
        return placement.getSelectedPlantType();
    }

    public void setAllowedPlants(List<PlantType> plantTypes) {
        placement.setAllowedPlants(plantTypes);
    }

    public boolean isPlantAllowed(PlantType type) {
        return placement.isPlantAllowed(type);
    }

    /** The player clicked a cell: place the selected plant, fuse, or use the shovel. */
    public Plant placePlantAt(int row, int col) {
        return placement.placePlantAt(row, col);
    }

    // Overloading: same name, different parameter lists. The 3-parameter version
    // is a shortcut that calls the 4-parameter version with restorePreviousSelection = false.
    public Plant placePlant(PlantType type, int row, int col) {
        return placePlant(type, row, col, false);
    }

    public Plant placePlant(PlantType type, int row, int col, boolean restorePreviousSelection) {
        PlantType previousSelection = getSelectedPlantType();
        setSelectedPlantType(type);
        Plant placedPlant = placePlantAt(row, col);

        if (restorePreviousSelection) {
            setSelectedPlantType(previousSelection);
        }

        return placedPlant;
    }

    public void removePlant(Plant plant) {
        placement.removePlant(plant);
    }

    public void setPlantRemovedHandler(Consumer<Plant> plantRemovedHandler) {
        placement.setPlantRemovedHandler(plantRemovedHandler);
    }

    // ---------- cage and shovel (AbilityManager) ----------

    public boolean activateCageMode() {
        return abilities.activateCage();
    }

    public void deactivateCageMode() {
        abilities.deactivateCage();
    }

    public boolean isCageModeActive() {
        return abilities.isCageActive();
    }

    public long getRemainingCageCooldownMillis() {
        return abilities.getRemainingCageCooldownMillis();
    }

    boolean tryUseCageOnZombie(Zombie zombie) {
        return abilities.tryUseCageOnZombie(zombie);
    }

    public boolean activateShovelMode() {
        return abilities.activateShovel();
    }

    public void deactivateShovelMode() {
        abilities.deactivateShovel();
    }

    public boolean isShovelModeActive() {
        return abilities.isShovelActive();
    }

    // ---------- sun and water (CollectibleSystem + ResourceManager) ----------

    public int getSunPoints() {
        return resources.getSunPoints();
    }

    public int getWaterPoints() {
        return resources.getWaterPoints();
    }

    public void addSunPoints(int amount) {
        collectibles.addSunPoints(amount);
    }

    public void addWaterPoints(int amount) {
        collectibles.addWaterPoints(amount);
    }

    // Overloading: a normal sunflower makes 25 sun, the fused one passes another amount.
    public void spawnSunFromPlant(Plant plant) {
        spawnSunFromPlant(plant, 25);
    }

    public void spawnSunFromPlant(Plant plant, int amount) {
        collectibles.spawnSunFromPlant(plant, amount);
    }

    public void spawnWaterDropFromPlant(Plant plant) {
        collectibles.spawnWaterDropFromPlant(plant);
    }

    /** Sun price after upgrades (the HUD shows this number on the card). */
    public int getSunCost(PlantType plantType) {
        return resources.getSunCost(plantType);
    }

    public boolean isOnCooldown(PlantType plantType) {
        return resources.isOnCooldown(plantType);
    }

    public long getRemainingCooldownMillis(PlantType plantType) {
        return resources.getRemainingCooldownMillis(plantType);
    }

    // ---------- match information ----------

    public Level getLevel() {
        return level;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public List<Grave> getGraves() {
        return Collections.unmodifiableList(state.getGraves());
    }

    public List<Zombie> getZombiesSnapshot() {
        return PolymorphismUtils.snapshotEntities(state.getZombies());
    }

    public List<Plant> getPlantsSnapshot() {
        return PolymorphismUtils.snapshotEntities(state.getPlants());
    }

    // Note: the game loop does not need the next two methods; they exist to show
    // interface subtyping (and are used by the tests and in the report/oral exam).
    // Interface polymorphism: unrelated classes (Zombie, Bullet, Sun) all implement Movable,
    // so one List<Movable> can hold them together (like the Payable example in the slides).
    // WaterDrop is intentionally NOT Movable: it only fades, it never moves (ISP / LSP).
    public List<Movable> getMovableEntities() {
        List<Movable> movableEntities = new ArrayList<>();
        movableEntities.addAll(state.getZombies());
        movableEntities.addAll(state.getBullets());
        movableEntities.addAll(state.getSuns());
        return movableEntities;
    }

    // Same idea with Damageable: Plant and Zombie are different class trees,
    // but both are Damageable, so they fit in one List<Damageable>.
    public List<Damageable> getDamageableEntities() {
        List<Damageable> damageableEntities = new ArrayList<>();
        damageableEntities.addAll(state.getPlants());
        damageableEntities.addAll(state.getZombies());
        return damageableEntities;
    }

    // ---------- match state: running, paused, won, lost ----------

    public GameState getGameState() {
        return gameState;
    }

    public boolean isPaused() {
        return gameState == GameState.PAUSED;
    }

    public boolean isGameOver() {
        return gameState == GameState.LOST;
    }

    public boolean isGameWon() {
        return gameState == GameState.WON;
    }

    public void pauseGame() {
        if (!isRunning()) {
            return;
        }

        gameState = GameState.PAUSED;
        gameLoop.pause();

        // The game rules stop with the loop; plants and zombies only pause their animations.
        for (Plant plant : state.getPlants()) {
            plant.onGamePaused();
        }
        for (Zombie zombie : state.getZombies()) {
            zombie.pauseActions();
        }
    }

    public void resumeGame() {
        if (gameState != GameState.PAUSED) {
            return;
        }

        gameState = GameState.RUNNING;
        gameLoop.resume();

        for (Plant plant : state.getPlants()) {
            plant.onGameResumed(this);
        }
        for (Zombie zombie : state.getZombies()) {
            zombie.resumeActions();
        }
    }

    void endGameAsLost() {
        if (isMatchEnded()) {
            return;
        }

        gameState = GameState.LOST;
        stopAllGameplay();
        notifyListeners(GameEventListener::onGameLost);
    }

    void endGameAsWon() {
        if (isMatchEnded()) {
            return;
        }

        gameState = GameState.WON;
        stopAllGameplay();
        notifyListeners(GameEventListener::onGameWon);
    }

    private void stopAllGameplay() {
        waveManager.finishSpawning();
        abilities.deactivateAll();
        gameLoop.stop();

        for (Plant plant : state.getPlants()) {
            plant.onGameEnded();
        }

        for (Zombie zombie : state.getZombies()) {
            zombie.stopAllActions();
        }

        collectibles.disableClicks();
    }

    /**
     * Stops the game loop and every plant / zombie animation. Called when the player restarts or returns to the
     * menu, so an old match never keeps running in the background.
     */
    public void dispose() {
        if (disposed) {
            return;
        }

        disposed = true;
        stopAllGameplay();
        listeners.clear();
    }

    boolean isMatchEnded() {
        return disposed || gameState == GameState.WON || gameState == GameState.LOST;
    }

    boolean isRunning() {
        return !disposed && gameState == GameState.RUNNING;
    }
}
