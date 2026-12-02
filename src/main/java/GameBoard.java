import javafx.scene.layout.Pane;
//timelien imports
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
// list of plants to GameBoard.
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
public class GameBoard extends Pane {

    private static final int ROWS = BoardMetrics.ROWS;
    private static final int COLUMNS = BoardMetrics.COLUMNS;
    private static final int CELL_WIDTH = BoardMetrics.CELL_WIDTH;
    private static final int CELL_HEIGHT = BoardMetrics.CELL_HEIGHT;
    private static final double INITIAL_PREPARATION_SECONDS = 12.0;
    private static final double BETWEEN_WAVES_BREAK_SECONDS = 5.0;
    private final Level level;
    private final Difficulty difficulty;
    private final DifficultySettings difficultySettings;
    private List<Plant> plants = new ArrayList<>();   
    private List<Zombie> zombies = new ArrayList<>(); 
    private List<Bullet> bullets = new ArrayList<>(); 
    private List<Sun> suns = new ArrayList<>();
    private List<WaterDrop> waterDrops = new ArrayList<>();
    private GameState gameState = GameState.RUNNING;
    private PlantType selectedPlantType = PlantType.PEA_SHOOTER;
    private final MatchTimers timers;
    private final CageAbility cage;
    private final ResourceManager resources;
    private final WaveManager waveManager;
    private BoardCell[][] cells = new BoardCell[ROWS][COLUMNS];
    private final List<Grave> graves = new ArrayList<>();
    private Consumer<Plant> plantRemovedHandler;
    private boolean disposed;
    private final MatchModifiers modifiers;
    private boolean shovelModeActive;
    // The plants the player chose on the seed screen. Empty = every plant is allowed.
    private final java.util.Set<PlantType> allowedPlants = java.util.EnumSet.noneOf(PlantType.class);
    // Observer pattern: GameBoard is the "subject"; these objects are notified of game events.
    private final List<GameEventListener> listeners = new ArrayList<>();
    
    // Constructor (Dependency Inversion Principle):
    // GameBoard does NOT create its helpers with "new". The client (GameApp)
    // creates them and injects them here, so GameBoard only uses them.
    public GameBoard(Level level,
                     Difficulty difficulty,
                     ResourceManager resources,
                     WaveManager waveManager,
                     MatchTimers timers,
                     CageAbility cage) {
        // Constructor chaining: no upgrades -> default MatchModifiers.
        this(level, difficulty, resources, waveManager, timers, cage, new MatchModifiers());
    }

    public GameBoard(Level level,
                     Difficulty difficulty,
                     ResourceManager resources,
                     WaveManager waveManager,
                     MatchTimers timers,
                     CageAbility cage,
                     MatchModifiers modifiers) {
        if (level == null || difficulty == null || resources == null
                || waveManager == null || timers == null || cage == null || modifiers == null) {
            throw new IllegalArgumentException("GameBoard dependencies must not be null.");
        }
        this.level = level;
        this.difficulty = difficulty;
        this.difficultySettings = difficulty.getSettings();
        this.resources = resources;
        this.waveManager = waveManager;
        this.timers = timers;
        this.cage = cage;
        this.modifiers = modifiers;
        setPrefSize(COLUMNS * CELL_WIDTH, ROWS * CELL_HEIGHT);
        setPickOnBounds(false);
        initializeCells();
        initializeMatchGraves();
        applyLevelLayout();
        scheduleCurrentWaveStart(INITIAL_PREPARATION_SECONDS, "Prepare your defenses before Wave 1.");
        startGlobalLoop();
    }
    private void initializeCells() {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                cells[row][col] = new BoardCell(row, col);
            }
        }
    }

    private void applyLevelLayout() {
        for (Grave grave : graves) {
            cells[grave.getRow()][grave.getCol()].setGrave(grave);
        }
    }

    private void initializeMatchGraves() {
        graves.clear();
        graves.addAll(level.generateGravesForMatch());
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

    // Each notify method loops over a copy, so a listener may safely remove itself.
    private void notifyListeners(Consumer<GameEventListener> event) {
        for (GameEventListener listener : new ArrayList<>(listeners)) {
            event.accept(listener);
        }
    }

    // Overloading polymorphism: same method name, different parameter lists.
    public Zombie spawnZombie() {
        ZombieSpawnLocation spawnLocation = chooseZombieSpawnLocation();
        return spawnZombie(waveManager.pickZombieType(), spawnLocation);
    }

    public Zombie spawnZombie(int row) {
        return spawnZombie(waveManager.pickZombieType(), ZombieSpawnLocation.forEdge(normalizeRow(row)));
    }

    public Zombie spawnZombie(ZombieType type, int row) {
        return spawnZombie(type, ZombieSpawnLocation.forEdge(normalizeRow(row)));
    }

    private Zombie spawnZombie(Wave wave) {
        ZombieSpawnLocation spawnLocation = chooseZombieSpawnLocation();
        return spawnZombie(wave.pickZombieType(), spawnLocation);
    }

    private Zombie spawnZombie(ZombieType zombieType, ZombieSpawnLocation spawnLocation) {
        if (isMatchEnded()) {
            return null;
        }

        Zombie zombie = ZombieFactory.createZombie(zombieType, spawnLocation.getRow());
        applyDifficultySettings(zombie);

        positionZombie(zombie, spawnLocation);
        configureZombieInteractions(zombie);
        zombie.onSpawn(this);
        zombies.add(zombie);
        getChildren().add(zombie.getView());
        startGameLoop(zombie);
        return zombie;
    }
    private void applyDifficultySettings(Zombie zombie) {
        zombie.applyStatMultipliers(
                difficultySettings.getZombieHealthMultiplier(),
                difficultySettings.getZombieSpeedMultiplier()
        );
    }
    private void spawnNextZombieInWave() {
        if (isMatchEnded()) {
            return;
        }

        if (!waveManager.hasMoreZombiesToSpawn()) {
            finishWaveSpawning();
            return;
        }

        spawnZombie(waveManager.getCurrentWaveDefinition());
        waveManager.recordSpawn();
        GameLogger.info("Zombie spawned in wave " + waveManager.getCurrentWave() + ": "
                + waveManager.getZombiesSpawnedInWave() + "/" + waveManager.getZombiesPerWave());

        if (!waveManager.hasMoreZombiesToSpawn()) {
            finishWaveSpawning();
        }
    }
    private void finishWaveSpawning() {
        waveManager.finishSpawning();
        timers.stopSpawner();

        GameLogger.info("Wave " + waveManager.getCurrentWave() + " spawn completed.");
    }
    public void startGameLoop(Zombie zombie) {
        Timeline timeline = new Timeline(
            new KeyFrame(Duration.millis(50), e -> {
                if (isMatchEnded()) {
                    zombie.stopAllActions();
                    return;
                }

                zombie.updateStatusEffects();

                if (zombie.isTrapped()) {
                    return;
                }

                boolean colliding = checkCollisions(zombie);

                if (colliding) {
                    zombie.stopMoving();  //	if touching a plant → no movement happens
                } else {
                    zombie.startMoving();  //	if not touching → movement happens
                    zombie.act(this);
                    checkGameOver(zombie);
                }
            })
        );

        timeline.setCycleCount(Timeline.INDEFINITE);
        zombie.setMovementTimeline(timeline);
        timeline.play();
    }
    
    public boolean checkCollisions(Zombie zombie) {
        Iterator<Plant> iterator = plants.iterator();

        while (iterator.hasNext()) {
            Plant plant = iterator.next();

            if (CollisionSystem.zombieTouchesPlant(zombie, plant)) {
                return handlePlantCollision(zombie, plant, iterator);
            }
        }

        return false;
    }
    private boolean handlePlantCollision(Zombie zombie, Plant plant, Iterator<Plant> iterator) {
        // Dynamic dispatch: each zombie subclass decides what touching a plant means.
        boolean blocked = zombie.onPlantContact(plant);

        if (plant.isDead()) {
            removePlant(plant, iterator);
            zombie.startMoving();
            GameLogger.info("Plant destroyed by zombie!");
        }
        return blocked;
    }
    public void fireBulletFromPlant(Plant plant) {
        if (isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        double bulletX = plant.getShootOriginX() - (Bullet.WIDTH / 2.0);
        double bulletY = plant.getShootOriginY() - (Bullet.HEIGHT / 2.0);

        fireBullet(bulletX, bulletY);
    }

    public void fireBullet(double bulletX, double bulletY) {
        if (isMatchEnded()) {
            return;
        }

        addBullet(new Bullet(bulletX, bulletY, modifiers.getBulletDamage()));
    }

    /** Ice Plant shot: same position as a pea, but an IceBullet that also slows. */
    public void fireIceBulletFromPlant(Plant plant) {
        if (isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        double bulletX = plant.getShootOriginX() - (Bullet.WIDTH / 2.0);
        double bulletY = plant.getShootOriginY() - (Bullet.HEIGHT / 2.0);

        addBullet(new IceBullet(bulletX, bulletY, modifiers.getBulletDamage(), modifiers.getSlowSeconds()));
    }

    /** Every kind of bullet enters the board here (one place for the list, the view and the event). */
    public void addBullet(Bullet bullet) {
        if (isMatchEnded() || bullet == null) {
            return;
        }

        bullet.getView().setMouseTransparent(true);
        bullets.add(bullet);
        getChildren().add(bullet.getView());
        notifyListeners(GameEventListener::onBulletFired);
    }
    public void shootFromPlant(Plant plant) {
        if (isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        plant.act(this);
    }
    // auto shooting system 
    public void startShooting(Plant plant) {
        if (plant == null || plant.isInfected() || plant.getShootingInterval() <= 0 || isMatchEnded()) {
            return;
        }
        Timeline shooter = new Timeline(
            new KeyFrame(Duration.seconds(plant.getShootingInterval()), e -> {
                if (isMatchEnded() || plant.isDead() || plant.isInfected() || !plants.contains(plant)) {
                    return;
                }

                if (hasZombieInLane(plant.getRow())) {
                    shootFromPlant(plant);
                }
            })
        );

        shooter.setCycleCount(Timeline.INDEFINITE);
        plant.setShootingTimeline(shooter);
        shooter.play();
    }
    public void checkBulletHits() {
        for (int i = bullets.size() - 1; i >= 0; i--) { //We loop backward through bullets so we can safely remove them.
            Bullet bullet = bullets.get(i);

            for (int j = zombies.size() - 1; j >= 0; j--) { //We also loop through zombies.
                Zombie zombie = zombies.get(j);

                if (CollisionSystem.bulletHitsZombie(bullet, zombie)) {
                    // Dynamic binding: a Bullet only damages, an IceBullet also slows.
                    bullet.hit(zombie);

                    getChildren().remove(bullet.getView());
                    bullets.remove(i);

                    GameLogger.info("Bullet hit zombie!");

                    if (zombie.isDead()) {
                        removeZombieAt(j);
                    }
                    break;
                }
            }
        }
    }
    public void damageZombiesInArea(int centerRow, int centerCol, int rowRadius, int colRadius, int damage) {
        damageZombiesInArea(centerRow, centerCol, BlastArea.rectangle(rowRadius, colRadius), damage);
    }

    public void damageZombiesInArea(int centerRow, int centerCol, BlastArea blastArea, int damage) {
        for (int i = zombies.size() - 1; i >= 0; i--) {
            Zombie zombie = zombies.get(i);
            int zombieCol = CollisionSystem.columnOf(zombie);

            if (!blastArea.contains(centerRow, centerCol, zombie.getRow(), zombieCol)) {
                continue;
            }

            zombie.takeDamage(damage);

            if (zombie.isDead()) {
                removeZombieAt(i);
            }
        }
    }

    private void removeZombieAt(int zombieIndex) {
        Zombie zombie = zombies.get(zombieIndex);
        zombie.stopAllActions();
        getChildren().remove(zombie.getView());
        zombies.remove(zombieIndex);
        GameLogger.info("Zombie died!");
        notifyListeners(listener -> listener.onZombieKilled(zombie));
    }
    private void scheduleCurrentWaveStart(double delaySeconds, String announcement) {
        stopWaveStartDelay();
        waveManager.markWaveInProgress();

        if (announcement != null && !announcement.isEmpty()) {
            GameLogger.info(announcement);
        }

        timers.scheduleWaveStart(delaySeconds, this::beginCurrentWave);
    }

    private void beginCurrentWave() {
        if (!isRunning()) {
            return;
        }

        GameLogger.info("Starting wave " + waveManager.getCurrentWave());
        int wave = waveManager.getCurrentWave();
        int total = waveManager.getTotalWaves();
        notifyListeners(listener -> listener.onWaveStarted(wave, total));
        startZombieSpawner();
    }

    private void stopWaveStartDelay() {
        timers.stopWaveStartDelay();
    }

    public void startZombieSpawner() {
        timers.stopSpawner();

        if (!waveManager.isWaveInProgress() || !waveManager.hasMoreZombiesToSpawn()) {
            return;
        }

        spawnNextZombieInWave();

        if (!waveManager.isWaveInProgress()) {
            return;
        }

        timers.startSpawner(waveManager.getSpawnIntervalSeconds(), () -> {
            if (!isRunning()) {
                return;
            }
            if (!waveManager.isWaveInProgress()) {
                return;
            }

            spawnNextZombieInWave();
        });
    }
    public boolean hasZombieInLane(int row) {
        for (Zombie zombie : zombies) {
            if (zombie.getRow() == row) {
                return true;
            }
        }

        return false;
    }
    public void checkGameOver(Zombie zombie) {
        if (zombie.getView().getTranslateX() <= 0) {
            endGameAsLost();
            GameLogger.info("GAME OVER! A zombie reached the house.");
        }
    }

    public void startSunGenerator() {
        if (isMatchEnded()) {
            return;
        }

        timers.startSunGenerator(5, () -> {
            if (isMatchEnded()) {
                return;
            }

            resources.addSun(25);
            GameLogger.info("Sun points: " + resources.getSunPoints());
        });
    }
    public int getSunPoints() {
        return resources.getSunPoints();
    }

    public Level getLevel() {
        return level;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public List<Grave> getGraves() {
        return Collections.unmodifiableList(graves);
    }

    public GameState getGameState() {
        return gameState;
    }

    public boolean hasGraveAt(int row, int col) {
        return cells[row][col].hasGrave();
    }

    public Grave getGraveAt(int row, int col) {
        return cells[row][col].getGrave();
    }

    public boolean isGameOver() {
        return gameState == GameState.LOST;
    }
    public void setSelectedPlantType(PlantType type) {
        deactivateCageMode();
        deactivateShovelMode();
        this.selectedPlantType = type;
        GameLogger.info("Selected plant: " + type.getIdentifier());
    }
    public void setSelectedPlantType(String type) {
        PlantType.tryFromIdentifier(type).ifPresentOrElse(
                this::setSelectedPlantType,
                () -> GameLogger.error("Unknown plant type selection '" + type + "'. Keeping current selection.")
        );
    }
    public PlantType getSelectedPlantType() {
        return selectedPlantType;
    }
    public boolean isOnCooldown(PlantType plantType) {
        return resources.isOnCooldown(plantType);
    }
    public boolean isOnCooldown(String plantType) {
        return PlantType.tryFromIdentifier(plantType)
                .map(this::isOnCooldown)
                .orElseGet(() -> {
                    GameLogger.error("Unknown plant type cooldown lookup '" + plantType + "'. Returning false.");
                    return false;
                });
    }
    public void addSunPoints(int amount) {
        if (isMatchEnded()) {
            return;
        }

        resources.addSun(amount);
        GameLogger.info("Sun points: " + resources.getSunPoints());
    }
    public void spawnSunFromPlant(Plant plant) {
        spawnSunFromPlant(plant, 25);
    }
    public void spawnSunFromPlant(Plant plant, int amount) {
        if (isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        double x = plant.getCenterX();
        double y = plant.getCenterY();

        // target near the sun counter area
        double targetX = BoardMetrics.SUN_COUNTER_X;
        double targetY = BoardMetrics.SUN_COUNTER_Y;

        Sun sun = new Sun(x, y, targetX, targetY, amount);
        sun.getView().setMouseTransparent(true);
        suns.add(sun);
        getChildren().add(sun.getView());
    }
    public int getWaterPoints() {
        return resources.getWaterPoints();
    }
    public void addWaterPoints(int amount) {
        if (isMatchEnded()) {
            return;
        }

        resources.addWater(amount);
        GameLogger.info("Water points: " + resources.getWaterPoints());
    }
    public void spawnWaterDropFromPlant(Plant plant) {
        if (isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        double x = plant.getCenterX();
        double y = plant.getCenterY();

        WaterDrop drop = new WaterDrop(x, y);

        // click behavior
        drop.getView().setOnMouseClicked(e -> {
            if (isMatchEnded()) {
                return;
            }

            if (!drop.isCollected()) {
                drop.collect();
                addWaterPoints(drop.getValue());
            }
        });

        waterDrops.add(drop);
        getChildren().add(drop.getView());
    }
    public long getRemainingCooldownMillis(PlantType plantType) {
        return resources.getRemainingCooldownMillis(plantType);
    }
    public long getRemainingCooldownMillis(String plantType) {
        return PlantType.tryFromIdentifier(plantType)
                .map(this::getRemainingCooldownMillis)
                .orElseGet(() -> {
                    GameLogger.error("Unknown plant type cooldown lookup '" + plantType + "'. Returning 0.");
                    return 0L;
                });
    }
    public boolean activateCageMode() {
        if (!isRunning() || !cage.isReady()) {
            return false;
        }

        if (!hasEnoughResources(CageAbility.SUN_COST, CageAbility.WATER_COST)) {
            return false;
        }

        deactivateShovelMode();
        cage.activate();
        return true;
    }

    public void deactivateCageMode() {
        cage.deactivate();
    }

    public boolean isCageModeActive() {
        return cage.isActive();
    }

    /** Only these plant types can be placed in this match (the seed-screen choice). */
    public void setAllowedPlants(List<PlantType> plantTypes) {
        allowedPlants.clear();
        allowedPlants.addAll(plantTypes);

        if (!allowedPlants.isEmpty() && !allowedPlants.contains(selectedPlantType)) {
            selectedPlantType = plantTypes.get(0);
        }
    }

    public boolean isPlantAllowed(PlantType type) {
        return allowedPlants.isEmpty() || allowedPlants.contains(type);
    }

    // ---------- Shovel: dig up a plant to free its cell ----------

    public boolean activateShovelMode() {
        if (!isRunning()) {
            return false;
        }

        cage.deactivate();
        shovelModeActive = true;
        return true;
    }

    public void deactivateShovelMode() {
        shovelModeActive = false;
    }

    public boolean isShovelModeActive() {
        return shovelModeActive;
    }

    /**
     * Removes the plant in this cell (no refund). The shovel is used once, then put away.
     * An INFECTED plant cannot be dug up: the parasite's damage stays on the board,
     * so the shovel stays in the player's hand to choose another plant.
     */
    public boolean digUpPlantAt(int row, int col) {
        BoardCell cell = cells[row][col];

        if (!cell.isOccupied()) {
            shovelModeActive = false;
            GameLogger.info("Nothing to dig up here.");
            return false;
        }

        if (cell.getOccupant().isInfected()) {
            GameLogger.info("An infected plant cannot be removed with the shovel.");
            return false;
        }

        shovelModeActive = false;
        removePlant(cell.getOccupant());
        GameLogger.info("Dug up the plant at row " + row + ", col " + col);
        return true;
    }

    public long getRemainingCageCooldownMillis() {
        return cage.getRemainingCooldownMillis();
    }

    public boolean tryUseCageOnZombie(Zombie zombie) {
        if (!cage.isActive() || zombie == null || zombie.isDead() || !zombies.contains(zombie)) {
            return false;
        }

        if (!hasEnoughResources(CageAbility.SUN_COST, CageAbility.WATER_COST)) {
            cage.deactivate();
            return false;
        }

        resources.spend(CageAbility.SUN_COST, CageAbility.WATER_COST);
        cage.trap(zombie);
        return true;
    }
    public boolean isWaveCleared() {
        return !waveManager.isWaveInProgress() && zombies.isEmpty();
    }
    public void startNextWave() {
        if (waveManager.isLastWave()) {
            endGameAsWon();
            GameLogger.info("All waves completed! YOU WON!");
            return;
        }

        waveManager.advanceToNextWave();

        scheduleCurrentWaveStart(BETWEEN_WAVES_BREAK_SECONDS, "Wave " + waveManager.getCurrentWave() + " will start soon...");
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
    public void startGlobalLoop() {
        timers.startGameLoop(this::updateFrame);
    }

    /** One 50 ms tick: move bullets, suns and water drops, then check the wave. */
    private void updateFrame() {
        if (!isRunning()) {
            return;
        }

        // Update bullets: move them all, drop off-screen ones,
        // then check hits once per tick.
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);
            bullet.move();

            if (bullet.isOffScreen()) {
                getChildren().remove(bullet.getView());
                bullets.remove(i);
            }
        }
        checkBulletHits();

        // Update suns
        for (int i = suns.size() - 1; i >= 0; i--) {
            Sun sun = suns.get(i);

            sun.move();

            if (sun.hasReachedTarget()) {
                addSunPoints(sun.getValue());
                getChildren().remove(sun.getView());
                suns.remove(i);
            }
        }

        // Update water drops
        for (int i = waterDrops.size() - 1; i >= 0; i--) {
            WaterDrop drop = waterDrops.get(i);

            drop.update();

            if (drop.isFinished()) {
                getChildren().remove(drop.getView());
                waterDrops.remove(i);
            }
        }

        // Check if wave ended and next wave should start
        if (isWaveCleared()) {
            startNextWave();
        }
    }

    public boolean isPaused() {
        return gameState == GameState.PAUSED;
    }

    public void pauseGame() {
        if (!isRunning()) {
            return;
        }

        gameState = GameState.PAUSED;

        timers.pauseAll();

        for (Plant plant : plants) {
            plant.stopShooting();
            plant.onGamePaused();
        }
        for (Zombie zombie : zombies) {
            zombie.pauseActions();
        }
    }

    public void resumeGame() {
        if (gameState != GameState.PAUSED) {
            return;
        }

        gameState = GameState.RUNNING;

        timers.resumeAll(waveManager.isWaveInProgress());

        for (Plant plant : plants) {
            startShooting(plant);
            plant.onGameResumed(this);
        }
        for (Zombie zombie : zombies) {
            zombie.resumeActions();
        }
    }

    public boolean isGameWon(){
        return gameState == GameState.WON;
    }

    public void setPlantRemovedHandler(Consumer<Plant> plantRemovedHandler) {
        this.plantRemovedHandler = plantRemovedHandler;
    }
    // Overloading polymorphism: the board can place plants from enum or String input.
    public Plant placePlant(PlantType type, int row, int col) {
        return placePlant(type, row, col, false);
    }

    public Plant placePlant(String type, int row, int col) {
        return PlantType.tryFromIdentifier(type)
                .map(plantType -> placePlant(plantType, row, col, false))
                .orElseGet(() -> {
                    GameLogger.error("Unknown plant type '" + type + "'. Plant placement cancelled.");
                    return null;
                });
    }

    public Plant placePlant(PlantType type, int row, int col, boolean restorePreviousSelection) {
        PlantType previousSelection = selectedPlantType;
        setSelectedPlantType(type);
        Plant placedPlant = placePlantAt(row, col);

        if (restorePreviousSelection) {
            setSelectedPlantType(previousSelection);
        }

        return placedPlant;
    }

    public Plant placePlantAt(int row, int col) {
        if (!isRunning()) {
            return null;
        }

        if (shovelModeActive) {
            digUpPlantAt(row, col);
            return null;
        }

        if (cage.isActive()) {
            return null;
        }

        BoardCell cell = cells[row][col];

        if (cell.hasGrave()) {
            GameLogger.info("Cannot place a plant on a grave.");
            return null;
        }

        if (cell.isOccupied()) {
            if (cell.getOccupant().isInfected()) {
                GameLogger.info("Cannot place or fuse on an infected plant.");
                return null;
            }
            return tryFusePlant(cell);
        }

        if (!isPlantAllowed(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " was not chosen for this level.");
            return null;
        }

        if (isOnCooldown(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " is on cooldown!");
            return null;
        }

        if (!hasEnoughResources(selectedPlantType)) {
            return null;
        }

        Plant plant = PlantFactory.createPlant(selectedPlantType, row, col, this);

        consumeResourcesFor(selectedPlantType);
        applyCooldownFor(selectedPlantType);

        cell.setOccupant(plant);
        plants.add(plant);

        startShooting(plant);
        plant.onPlaced(this);
        notifyListeners(listener -> listener.onPlantPlaced(plant));

        GameLogger.info("Placed " + selectedPlantType.getIdentifier() + " at row " + row + ", col " + col);

        return plant;
    }

    private Plant tryFusePlant(BoardCell cell) {
        Plant occupant = cell.getOccupant();

        // Polymorphism: the plant itself says whether it accepts this fusion.
        if (!occupant.canFuseWith(selectedPlantType)) {
            GameLogger.info("This plant cannot be fused with " + selectedPlantType.getIdentifier() + ".");
            return null;
        }

        if (isOnCooldown(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " is on cooldown!");
            return null;
        }

        if (!hasEnoughResources(selectedPlantType)) {
            return null;
        }

        consumeResourcesFor(selectedPlantType);
        applyCooldownFor(selectedPlantType);
        occupant.fuse();
        notifyListeners(listener -> listener.onPlantPlaced(occupant));

        GameLogger.info("Fused " + selectedPlantType.getIdentifier() + " at row " + cell.getRow() + ", col " + cell.getCol());
        return occupant;
    }

    /** Sun price after upgrades (the HUD shows this number on the card). */
    public int getSunCost(PlantType plantType) {
        return resources.getSunCost(plantType);
    }

    public int getBulletDamage() {
        return modifiers.getBulletDamage();
    }

    private boolean hasEnoughResources(PlantType plantType) {
        if (!resources.canAfford(plantType)) {
            GameLogger.info("Not enough resources!");
            return false;
        }

        return true;
    }

    private boolean hasEnoughResources(int sunCost, int waterCost) {
        if (!resources.canAfford(sunCost, waterCost)) {
            GameLogger.info("Not enough resources!");
            return false;
        }

        return true;
    }

    private void consumeResourcesFor(PlantType plantType) {
        resources.spendFor(plantType);
    }

    private void applyCooldownFor(PlantType plantType) {
        resources.startCooldown(plantType);
    }

    public void removePlant(Plant plant) {
        if (plant == null) {
            return;
        }

        if (!plants.remove(plant)) {
            return;
        }

        cleanupRemovedPlant(plant);
    }

    private void removePlant(Plant plant, Iterator<Plant> iterator) {
        iterator.remove();
        cleanupRemovedPlant(plant);
    }

    private void cleanupRemovedPlant(Plant plant) {
        plant.stopShooting();
        cells[plant.getRow()][plant.getCol()].clearOccupant();
        plant.onRemoved();

        if (plantRemovedHandler != null) {
            plantRemovedHandler.accept(plant);
        }
        notifyListeners(listener -> listener.onPlantRemoved(plant));
    }

    private void endGameAsLost() {
        if (isMatchEnded()) {
            return;
        }

        gameState = GameState.LOST;
        stopAllGameplay();
        notifyListeners(GameEventListener::onGameLost);
    }

    private void endGameAsWon() {
        if (isMatchEnded()) {
            return;
        }

        gameState = GameState.WON;
        stopAllGameplay();
        notifyListeners(GameEventListener::onGameWon);
    }

    private void stopAllGameplay() {
        waveManager.finishSpawning();
        cage.deactivate();
        shovelModeActive = false;
        timers.stopAll();

        for (Plant plant : plants) {
            plant.onGameEnded();
        }

        for (Zombie zombie : zombies) {
            zombie.stopAllActions();
        }

        for (WaterDrop drop : waterDrops) {
            drop.getView().setOnMouseClicked(null);
            drop.getView().setMouseTransparent(true);
        }
    }

    /**
     * Stops every Timeline owned by this board (game loop, spawner,
     * plants, zombies). Called when the player restarts or returns to the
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

    private boolean isMatchEnded() {
        return disposed || gameState == GameState.WON || gameState == GameState.LOST;
    }

    private boolean isRunning() {
        return !disposed && gameState == GameState.RUNNING;
    }

    private int normalizeRow(int row) {
        return Math.max(0, Math.min(ROWS - 1, row));
    }

    public List<Zombie> getZombiesSnapshot() {
        return PolymorphismUtils.snapshotEntities(zombies);
    }

    public List<Plant> getPlantsSnapshot() {
        return PolymorphismUtils.snapshotEntities(plants);
    }

    // Interface polymorphism: unrelated classes (Zombie, Bullet, Sun) all implement Movable,
    // so one List<Movable> can hold them together (like the Payable example in the slides).
    // WaterDrop is intentionally NOT Movable: it only fades, it never moves (ISP / LSP).
    public List<Movable> getMovableEntities() {
        List<Movable> movableEntities = new ArrayList<>();
        movableEntities.addAll(zombies);
        movableEntities.addAll(bullets);
        movableEntities.addAll(suns);
        return movableEntities;
    }

    // Same idea with Damageable: Plant and Zombie are different class trees,
    // but both are Damageable, so they fit in one List<Damageable>.
    public List<Damageable> getDamageableEntities() {
        List<Damageable> damageableEntities = new ArrayList<>();
        damageableEntities.addAll(plants);
        damageableEntities.addAll(zombies);
        return damageableEntities;
    }

    public void printEntityCollections() {
        PolymorphismUtils.printEntities(getZombiesSnapshot());
        PolymorphismUtils.printEntities(getPlantsSnapshot());
        PolymorphismUtils.printEntities(getMovableEntities());
    }

    private ZombieSpawnLocation chooseZombieSpawnLocation() {
        if (shouldSpawnFromGrave()) {
            return createGraveSpawnLocation();
        }

        return createEdgeSpawnLocation();
    }

    private boolean shouldSpawnFromGrave() {
        double spawnChance = level.getGraveZombieSpawnChance(waveManager.getCurrentWave());

        if (spawnChance <= 0.0) {
            return false;
        }

        for (Grave grave : graves) {
            if (grave.isSpawnSource()) {
                return ThreadLocalRandom.current().nextDouble() < spawnChance;
            }
        }

        return false;
    }

    private ZombieSpawnLocation createEdgeSpawnLocation() {
        int row = ThreadLocalRandom.current().nextInt(ROWS);
        return ZombieSpawnLocation.forEdge(row);
    }

    private ZombieSpawnLocation createGraveSpawnLocation() {
        List<Grave> spawnableGraves = new ArrayList<>();

        for (Grave grave : graves) {
            if (grave.isSpawnSource()) {
                spawnableGraves.add(grave);
            }
        }

        if (spawnableGraves.isEmpty()) {
            return createEdgeSpawnLocation();
        }

        Grave grave = spawnableGraves.get(ThreadLocalRandom.current().nextInt(spawnableGraves.size()));
        return ZombieSpawnLocation.forGrave(grave.getRow(), grave.getCol());
    }

    private void positionZombie(Zombie zombie, ZombieSpawnLocation spawnLocation) {
        double zombieWidth = zombie.getVisualWidth();
        double x;

        if (spawnLocation.isFromGrave()) {
            double cellCenterX = (spawnLocation.getColumn() * CELL_WIDTH) + (CELL_WIDTH / 2.0);
            x = cellCenterX - (zombieWidth / 2.0);
        } else {
            x = (COLUMNS * CELL_WIDTH) - zombieWidth;
        }

        double y = (spawnLocation.getRow() * CELL_HEIGHT) + 10;

        zombie.getView().setTranslateX(x);
        zombie.getView().setTranslateY(y);
        zombie.getView().setMouseTransparent(false);
    }

    private void configureZombieInteractions(Zombie zombie) {
        zombie.getView().setOnMouseClicked(event -> {
            if (tryUseCageOnZombie(zombie)) {
                event.consume();
            }
        });
    }

    private static final class ZombieSpawnLocation {

        private final int row;
        private final int column;
        private final boolean fromGrave;

        private ZombieSpawnLocation(int row, int column, boolean fromGrave) {
            this.row = row;
            this.column = column;
            this.fromGrave = fromGrave;
        }

        private static ZombieSpawnLocation forEdge(int row) {
            return new ZombieSpawnLocation(row, COLUMNS - 1, false);
        }

        private static ZombieSpawnLocation forGrave(int row, int column) {
            return new ZombieSpawnLocation(row, column, true);
        }

        private int getRow() {
            return row;
        }

        private int getColumn() {
            return column;
        }

        private boolean isFromGrave() {
            return fromGrave;
        }
    }
}
