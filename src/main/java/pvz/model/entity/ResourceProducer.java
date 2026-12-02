package pvz.model.entity;

import pvz.model.game.GameBoard;

/** Something that makes a resource (sun or water) on its own every few seconds. */
public interface ResourceProducer {

    void produce(GameBoard board);

    /** Seconds until the next sun / water drop (the sprite uses it to time its animation). */
    double getSecondsUntilNextProduction();
}
