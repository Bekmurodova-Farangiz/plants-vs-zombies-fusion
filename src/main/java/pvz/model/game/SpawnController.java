package pvz.model.game;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import pvz.level.Level;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieFactory;
import pvz.model.zombie.ZombieType;
import pvz.util.GameLogger;

/**
 * Bringing zombies onto the board: the waves (break before each wave, one
 * zombie every few seconds, next wave when the board is clear, won after the
 * last wave), where a zombie appears (right edge or a grave) and its
 * difficulty stats. The wave counting itself stays in WaveManager.
 *
 * Time is counted in seconds by {@link #update(double)}, called every game step,
 * so the countdowns stop by themselves when the game is paused.
 */
final class SpawnController {

    private static final double INITIAL_PREPARATION_SECONDS = 12.0;
    private static final double BETWEEN_WAVES_BREAK_SECONDS = 5.0;
    private static final double NOT_COUNTING = -1;

    private final GameBoard board;
    private final BoardState state;
    private final Level level;
    private final DifficultySettings difficultySettings;
    private final WaveManager waveManager;
    private double secondsUntilWaveStarts = NOT_COUNTING;   // the break before a wave
    private double secondsUntilNextZombie = NOT_COUNTING;   // the spawner during a wave

    SpawnController(GameBoard board, BoardState state, Level level, DifficultySettings difficultySettings,
                    WaveManager waveManager) {
        this.board = board;
        this.state = state;
        this.level = level;
        this.difficultySettings = difficultySettings;
        this.waveManager = waveManager;
    }

    /** Called once when the match starts: wave 1 begins after the preparation time. */
    void start() {
        scheduleCurrentWaveStart(INITIAL_PREPARATION_SECONDS, "Prepare your defenses before Wave 1.");
    }

    /** One game step: count down the wave break and the time until the next zombie. */
    void update(double seconds) {
        if (secondsUntilWaveStarts != NOT_COUNTING) {
            secondsUntilWaveStarts -= seconds;
            if (secondsUntilWaveStarts <= 1e-9) {
                secondsUntilWaveStarts = NOT_COUNTING;
                beginCurrentWave();
            }
        }

        if (secondsUntilNextZombie != NOT_COUNTING) {
            secondsUntilNextZombie -= seconds;
            if (secondsUntilNextZombie <= 1e-9) {
                secondsUntilNextZombie += waveManager.getSpawnIntervalSeconds();
                if (board.isRunning() && waveManager.isWaveInProgress()) {
                    spawnNextZombieInWave();
                }
            }
        }
    }

    // ---------- waves ----------

    /** Game-loop check: when a wave is over and the board is clear, start the next one (or win). */
    void startNextWaveIfCleared() {
        if (waveManager.isWaveInProgress() || !state.getZombies().isEmpty()) {
            return;
        }

        if (waveManager.isLastWave()) {
            board.endGameAsWon();
            GameLogger.info("All waves completed! YOU WON!");
            return;
        }

        waveManager.advanceToNextWave();
        scheduleCurrentWaveStart(BETWEEN_WAVES_BREAK_SECONDS,
                "Wave " + waveManager.getCurrentWave() + " will start soon...");
    }

    private void scheduleCurrentWaveStart(double delaySeconds, String announcement) {
        waveManager.markWaveInProgress();
        GameLogger.info(announcement);
        secondsUntilWaveStarts = delaySeconds;
    }

    private void beginCurrentWave() {
        if (!board.isRunning()) {
            return;
        }

        int wave = waveManager.getCurrentWave();
        int total = waveManager.getTotalWaves();
        GameLogger.info("Starting wave " + wave);
        board.notifyListeners(listener -> listener.onWaveStarted(wave, total));
        startZombieSpawner();
    }

    private void startZombieSpawner() {
        secondsUntilNextZombie = NOT_COUNTING;

        if (!waveManager.isWaveInProgress() || !waveManager.hasMoreZombiesToSpawn()) {
            return;
        }

        spawnNextZombieInWave();

        if (!waveManager.isWaveInProgress()) {
            return;
        }

        // The first zombie came right away; the next ones every few seconds (see update).
        secondsUntilNextZombie = waveManager.getSpawnIntervalSeconds();
    }

    private void spawnNextZombieInWave() {
        if (board.isMatchEnded()) {
            return;
        }

        if (!waveManager.hasMoreZombiesToSpawn()) {
            finishWaveSpawning();
            return;
        }

        spawnZombie(waveManager.getCurrentWaveDefinition().pickZombieType(), chooseZombieSpawnLocation());
        waveManager.recordSpawn();
        GameLogger.info("Zombie spawned in wave " + waveManager.getCurrentWave() + ": "
                + waveManager.getZombiesSpawnedInWave() + "/" + waveManager.getZombiesPerWave());

        if (!waveManager.hasMoreZombiesToSpawn()) {
            finishWaveSpawning();
        }
    }

    private void finishWaveSpawning() {
        waveManager.finishSpawning();
        secondsUntilNextZombie = NOT_COUNTING;
        GameLogger.info("Wave " + waveManager.getCurrentWave() + " spawn completed.");
    }

    // ---------- one zombie ----------

    /** A zombie of this type at the right edge of this row (also used by the Summon Captain). */
    Zombie spawnZombie(ZombieType type, int row) {
        int safeRow = Math.max(0, Math.min(BoardMetrics.ROWS - 1, row));
        return spawnZombie(type, SpawnLocation.atEdge(safeRow));
    }

    private Zombie spawnZombie(ZombieType zombieType, SpawnLocation location) {
        if (board.isMatchEnded()) {
            return null;
        }

        Zombie zombie = ZombieFactory.createZombie(zombieType, location.row);
        zombie.applyStatMultipliers(
                difficultySettings.getZombieHealthMultiplier(),
                difficultySettings.getZombieSpeedMultiplier()
        );

        positionZombie(zombie, location);
        // Clicking a zombie uses the cage on it (if the cage is in the player's hand).
        zombie.getView().setOnMouseClicked(event -> {
            if (board.tryUseCageOnZombie(zombie)) {
                event.consume();
            }
        });

        zombie.onSpawn(board);
        state.getZombies().add(zombie);
        board.addView(zombie.getView());
        return zombie;
    }

    private void positionZombie(Zombie zombie, SpawnLocation location) {
        double zombieWidth = zombie.getVisualWidth();
        double x;

        if (location.fromGrave) {
            double cellCenterX = (location.column * BoardMetrics.CELL_WIDTH) + (BoardMetrics.CELL_WIDTH / 2.0);
            x = cellCenterX - (zombieWidth / 2.0);
        } else {
            x = (BoardMetrics.COLUMNS * BoardMetrics.CELL_WIDTH) - zombieWidth;
        }

        double y = (location.row * BoardMetrics.CELL_HEIGHT) + 10;

        zombie.getView().setTranslateX(x);
        zombie.getView().setTranslateY(y);
        zombie.getView().setMouseTransparent(false);
    }

    // ---------- where a zombie appears ----------

    private SpawnLocation chooseZombieSpawnLocation() {
        List<Grave> spawnableGraves = new ArrayList<>();
        for (Grave grave : state.getGraves()) {
            if (grave.isSpawnSource()) {
                spawnableGraves.add(grave);
            }
        }

        double graveChance = level.getGraveZombieSpawnChance(waveManager.getCurrentWave());
        boolean fromGrave = !spawnableGraves.isEmpty() && graveChance > 0.0
                && ThreadLocalRandom.current().nextDouble() < graveChance;

        if (fromGrave) {
            Grave grave = spawnableGraves.get(ThreadLocalRandom.current().nextInt(spawnableGraves.size()));
            return SpawnLocation.atGrave(grave.getRow(), grave.getCol());
        }

        return SpawnLocation.atEdge(ThreadLocalRandom.current().nextInt(BoardMetrics.ROWS));
    }

    /** Where a new zombie appears: the right edge of a row, or on a grave. (Small immutable value class.) */
    private static final class SpawnLocation {
        private final int row;
        private final int column;
        private final boolean fromGrave;

        private SpawnLocation(int row, int column, boolean fromGrave) {
            this.row = row;
            this.column = column;
            this.fromGrave = fromGrave;
        }

        static SpawnLocation atEdge(int row) {
            return new SpawnLocation(row, BoardMetrics.COLUMNS - 1, false);
        }

        static SpawnLocation atGrave(int row, int column) {
            return new SpawnLocation(row, column, true);
        }
    }
}
