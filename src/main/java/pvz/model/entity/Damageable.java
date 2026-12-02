package pvz.model.entity;

/**
 * Anything that has health and can be hurt: plants AND zombies.
 *
 * Plant and Zombie are NOT related by inheritance (neither extends the other),
 * but both implement this interface, so both are SUBTYPES of Damageable.
 * Code that only needs "something with health" can work with a Damageable
 * and does not care if it is a plant or a zombie (subtype polymorphism).
 */
public interface Damageable {

    /** Lowers the health. Damage that is 0 or negative is ignored. */
    void takeDamage(int damage);

    int getHealth();

    boolean isAlive();

    /** Default method: written once here, every implementing class gets it for free. */
    default boolean isDead() {
        return !isAlive();
    }
}
