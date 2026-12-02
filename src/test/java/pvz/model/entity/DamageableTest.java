package pvz.model.entity;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import pvz.util.PolymorphismUtils;

/**
 * Tests the Damageable interface with a tiny fake class (no JavaFX needed).
 * This also shows that ANY class can become a Damageable just by implementing it.
 */
class DamageableTest {

    /** A simple test double: only health, no picture. */
    private static final class Dummy implements Damageable {
        private int health;

        Dummy(int health) {
            this.health = health;
        }

        @Override
        public void takeDamage(int damage) {
            if (damage > 0) {
                health -= damage;
            }
        }

        @Override
        public int getHealth() {
            return health;
        }

        @Override
        public boolean isAlive() {
            return health > 0;
        }
    }

    @Test
    @DisplayName("isDead() comes from the interface's default method")
    void isDeadComesFromTheDefaultMethod() throws Exception {
        Dummy dummy = new Dummy(5);
        assertFalse(dummy.isDead(), "alive at 5");
        dummy.takeDamage(5);
        assertTrue(dummy.isDead(), "dead at 0");
    }

    @Test
    @DisplayName("damageAll hurts every Damageable in the list")
    void damageAllHurtsEveryDamageable() throws Exception {
        List<Dummy> targets = List.of(new Dummy(10), new Dummy(30));
        PolymorphismUtils.damageAll(targets, 10);
        assertEquals(0, targets.get(0).getHealth(), "first");
        assertEquals(20, targets.get(1).getHealth(), "second");
    }

    @Test
    @DisplayName("countOfType counts by interface")
    void countOfTypeCountsByInterface() throws Exception {
        List<Object> things = List.of(new Dummy(1), "not damageable", new Dummy(2));
        assertEquals(2, PolymorphismUtils.countOfType(things, Damageable.class), "two Damageables");
    }
}
