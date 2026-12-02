package pvz.model.game;

import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;

/**
 * Observer pattern: the "observer" side.
 *
 * GameBoard is the "subject": it keeps a list of listeners and calls these methods
 * when something happens. GameBoard does NOT know who is listening
 * (sound, score, save system...), so the classes stay loosely coupled.
 *
 * Every method is a "default" method with an empty body, so a listener
 * only overrides the events it cares about (Interface Segregation in practice).
 */
public interface GameEventListener {

    default void onWaveStarted(int waveNumber, int totalWaves) {
    }

    default void onZombieKilled(Zombie zombie) {
    }

    default void onPlantPlaced(Plant plant) {
    }

    default void onPlantRemoved(Plant plant) {
    }

    default void onBulletFired() {
    }

    default void onGameWon() {
    }

    default void onGameLost() {
    }
}
