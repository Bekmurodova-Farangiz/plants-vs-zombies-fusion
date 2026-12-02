package pvz.model.zombie;

import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;

/**
 * A captain zombie that calls reinforcements: 10 seconds after it spawns,
 * four normal zombies rise from the ground in the neighbouring cells
 * (in front of it, behind it, above it and below it).
 *
 * Open-Closed principle: this new type only extends Zombie and overrides
 * inherited hooks. GameBoard is unchanged: it already calls zombie.onSpawn(this)
 * and updates every zombie each tick, and dynamic binding runs these versions.
 */
class SummonZombie extends Zombie {

    // The board updates each zombie every game step of 50 ms (see GameBoard.TICK_SECONDS).
    private static final int TICK_MILLIS = (int) Math.round(GameBoard.TICK_SECONDS * 1000);
    private static final int SUMMON_DELAY_MILLIS = 10_000;
    private static final int SUMMON_DELAY_TICKS = SUMMON_DELAY_MILLIS / TICK_MILLIS;

    // The captain is bigger than normal zombies (1.0 = normal size).
    private static final double CAPTAIN_SCALE = 1.35;

    // Each summoned zombie is one cell away: {row offset, column offset}.
    private static final int[][] SUMMON_OFFSETS = {
            {0, -1},  // in front (to the left, the direction zombies walk)
            {0, 1},   // behind (to the right)
            {-1, 0},  // the cell above
            {1, 0}    // the cell below
    };

    private GameBoard board;
    private int ticksSinceSpawn;
    private boolean hasSummoned;

    public SummonZombie(int row) {
        super(row, ZombieType.SUMMONER);

        setHealth(150);
        setSpeed(0.8);
        setAttackDamage(1);

        // The captain is bigger: drawn bigger AND a bigger body for collisions.
        setScale(CAPTAIN_SCALE);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    /** Called once by GameBoard.onSpawn(...): remember the board, the summon happens later. */
    @Override
    public void specialAbility(GameBoard board) {
        this.board = board;
    }

    /**
     * Called by the board every tick (50 ms), also while the zombie is eating a plant.
     * Counting ticks instead of starting a separate timer means the delay
     * automatically stops when the game is paused or the match ends.
     */
    @Override
    public void updateStatusEffects() {
        super.updateStatusEffects();

        if (hasSummoned || board == null || !isAlive()) {
            return;
        }

        ticksSinceSpawn++;
        if (ticksSinceSpawn >= SUMMON_DELAY_TICKS) {
            hasSummoned = true;
            summonAround();
        }
    }

    private void summonAround() {
        double summonerX = getX();

        for (int[] offset : SUMMON_OFFSETS) {
            int targetRow = getRow() + offset[0];

            // Skip cells outside the board (no row above the top row, no row below the bottom row).
            if (targetRow < 0 || targetRow >= BoardMetrics.ROWS) {
                continue;
            }

            Zombie minion = board.spawnZombie(ZombieType.NORMAL, targetRow);

            // spawnZombie returns null when the match has already ended.
            if (minion != null) {
                // The row (y) is already set by the board; we only move it next to the summoner (x).
                minion.setX(summonerX + offset[1] * BoardMetrics.CELL_WIDTH);
                minion.startRisingFromGround();
            }
        }
    }

    @Override
    public int getScoreValue() {
        return 50;
    }
}
