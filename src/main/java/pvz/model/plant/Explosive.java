package pvz.model.plant;

import pvz.model.game.BlastArea;

/**
 * A plant that blows up (the Bomb Plant).
 * Interface segregation: only exploding plants have these methods, and the view
 * (which cannot see the package-private BombPlant class) asks through this interface.
 */
public interface Explosive {

    /** True while the explosion pictures are being shown. */
    boolean isExploding();

    /** Which explosion picture (0, 1, 2) is showing now. */
    int getExplosionFrame();

    /** How many pictures the explosion has. */
    int getExplosionFrameCount();

    /** The cells the blast reaches (the sprite draws the explosion this big). */
    BlastArea getBlastArea();
}
