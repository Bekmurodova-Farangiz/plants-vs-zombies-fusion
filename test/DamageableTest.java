import java.util.List;

/**
 * Tests the Damageable interface with a tiny fake class (no JavaFX needed).
 * This also shows that ANY class can become a Damageable just by implementing it.
 */
public final class DamageableTest {

    private DamageableTest() {
    }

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

    public static void run(TestSuite t) {
        t.test("isDead() comes from the interface's default method", () -> {
            Dummy dummy = new Dummy(5);
            TestSuite.assertFalse(dummy.isDead(), "alive at 5");
            dummy.takeDamage(5);
            TestSuite.assertTrue(dummy.isDead(), "dead at 0");
        });

        t.test("damageAll hurts every Damageable in the list", () -> {
            List<Dummy> targets = List.of(new Dummy(10), new Dummy(30));
            PolymorphismUtils.damageAll(targets, 10);
            TestSuite.assertEquals(0, targets.get(0).getHealth(), "first");
            TestSuite.assertEquals(20, targets.get(1).getHealth(), "second");
        });

        t.test("countOfType counts by interface", () -> {
            List<Object> things = List.of(new Dummy(1), "not damageable", new Dummy(2));
            TestSuite.assertEquals(2, PolymorphismUtils.countOfType(things, Damageable.class), "two Damageables");
        });
    }
}
