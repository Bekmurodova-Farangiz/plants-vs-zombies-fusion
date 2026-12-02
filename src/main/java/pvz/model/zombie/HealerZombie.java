package pvz.model.zombie;

import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;

/**
 * A support zombie: every 3 seconds it heals the zombies close to it
 * in the same lane (including itself).
 *
 * It counts board ticks inside updateStatusEffects(), so pausing the game
 * also pauses the healing automatically.
 *
 * Healing animation (5 pictures, drawn by the sprite from getAnimationFrame()):
 *   0 = walking, 1 = reaching out, 2 = green healing burst (the heal happens here),
 *   3 = the aura fades, 4 = back to walking.
 */
class HealerZombie extends Zombie {

    private static final int TICK_MILLIS = (int) Math.round(GameBoard.TICK_SECONDS * 1000);
    private static final int HEAL_EVERY_TICKS = 3_000 / TICK_MILLIS;
    private static final int HEAL_AMOUNT = 20;
    private static final double HEAL_RANGE = BoardMetrics.CELL_WIDTH * 2.0;

    // How many ticks (50 ms each) each picture of the heal animation stays on screen.
    private static final int[] FRAME_TICKS = {0, 3, 5, 4, 2};
    private static final int WALK_FRAME = 0;
    private static final int BURST_FRAME = 2;

    private GameBoard board;
    private int ticks;
    private boolean animating;
    private int animFrame = WALK_FRAME;
    private int animTicksLeft;

    public HealerZombie(int row) {
        super(row, ZombieType.HEALER);

        setHealth(140);
        setSpeed(0.7);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    @Override
    public void specialAbility(GameBoard board) {
        this.board = board;
    }

    @Override
    public void updateStatusEffects() {
        super.updateStatusEffects();

        if (board == null || !isAlive()) {
            return;
        }

        if (animating) {
            continueAnimation();
        }

        ticks++;
        if (ticks >= HEAL_EVERY_TICKS) {
            ticks = 0;
            startAnimation(); // the heal itself happens when the burst picture appears
        }
    }

    @Override
    public int getAnimationFrame() {
        return animFrame;
    }

    @Override
    public int getScoreValue() {
        return 30;
    }

    private void startAnimation() {
        animating = true;
        showAnimFrame(1);
    }

    /** One tick of the heal animation: count down, then go to the next picture. */
    private void continueAnimation() {
        animTicksLeft--;
        if (animTicksLeft > 0) {
            return;
        }

        if (animFrame + 1 < FRAME_TICKS.length) {
            showAnimFrame(animFrame + 1);
        } else {
            animating = false;
            animFrame = WALK_FRAME;
        }
    }

    private void showAnimFrame(int frame) {
        animFrame = frame;
        animTicksLeft = FRAME_TICKS[frame];

        if (frame == BURST_FRAME) {
            healNeighbours();
        }
    }

    private void healNeighbours() {
        for (Zombie other : board.getZombiesSnapshot()) {
            boolean sameLane = other.getRow() == getRow();
            boolean closeEnough = Math.abs(other.getX() - getX()) <= HEAL_RANGE;

            if (sameLane && closeEnough && other.isAlive() && other.getHealth() < other.getMaxHealth()) {
                other.heal(HEAL_AMOUNT);   // heal() also starts the green glow on that zombie
            }
        }
    }
}
