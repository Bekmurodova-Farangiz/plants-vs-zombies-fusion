package pvz.model.plant;

import pvz.model.game.BlastArea;
import pvz.model.game.GameBoard;

/**
 * Explodes 2 seconds after being placed: 150 damage to every zombie in the 3 x 3 square
 * around it. Then the explosion is shown (3 pictures, 0.1 s each) and the bomb leaves the board.
 */
class BombPlant extends Plant implements Explosive {

    private static final double FUSE_SECONDS = 2.0;
    private static final double EXPLOSION_FRAME_SECONDS = 0.1;
    private static final int EXPLOSION_FRAME_COUNT = 3;
    // Balance: a rare emergency tool. 150 damage kills normal / fast / jumper zombies,
    // but Fat, Tank and Healer zombies survive. Area = its own cell + 1 cell around it (3x3).
    private static final int BLAST_DAMAGE = 150;
    private static final BlastArea BLAST_AREA = BlastArea.square(1);

    // Both the fuse and the explosion are counted in game time, so pausing freezes the bomb.
    private double fuseSecondsLeft = FUSE_SECONDS;
    private double secondsOnFrame;
    private boolean exploding;
    private boolean detonated;
    private int currentExplosionFrame;

    public BombPlant(int row, int col) {
        super(row, col, PlantType.BOMB_PLANT);

        setShootingInterval(0);
        setCooldown(PlantType.BOMB_PLANT.getCooldown());
        setWaterCost(0);
    }

    @Override
    public boolean blocksZombies() {
        return !isInfected() && !exploding;
    }

    /** Every game step: burn the fuse, then show the explosion pictures, then leave the board. */
    @Override
    protected void onUpdate(GameBoard board, double seconds) {
        if (!detonated) {
            fuseSecondsLeft -= seconds;
            if (fuseSecondsLeft <= 1e-9) {
                explode(board);
            }
            return;
        }

        if (exploding) {
            secondsOnFrame += seconds;
            if (secondsOnFrame >= EXPLOSION_FRAME_SECONDS - 1e-9) {
                secondsOnFrame -= EXPLOSION_FRAME_SECONDS;
                currentExplosionFrame++;

                if (currentExplosionFrame >= EXPLOSION_FRAME_COUNT) {
                    exploding = false;
                    board.removePlant(this);
                }
            }
        }
    }

    private void explode(GameBoard board) {
        if (detonated || isDead() || isInfected()) {
            return;
        }

        detonated = true;
        exploding = true;
        currentExplosionFrame = 0;
        secondsOnFrame = 0;
        board.damageZombiesInArea(getRow(), getCol(), BLAST_AREA, BLAST_DAMAGE);
    }

    @Override
    public void act(GameBoard board) {
        // Bomb plants do not shoot: they explode in onUpdate(...) after the fuse.
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing to start: the fuse is counted down in onUpdate(...).
    }

    /** An infected bomb is defused: it never explodes. */
    @Override
    protected void onInfected() {
        exploding = false;
        detonated = true;
    }

    @Override
    public boolean isExploding() {
        return exploding;
    }

    @Override
    public int getExplosionFrame() {
        return currentExplosionFrame;
    }

    @Override
    public int getExplosionFrameCount() {
        return EXPLOSION_FRAME_COUNT;
    }

    @Override
    public BlastArea getBlastArea() {
        return BLAST_AREA;
    }
}
