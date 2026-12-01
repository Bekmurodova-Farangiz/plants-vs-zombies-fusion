import java.util.ArrayList;
import java.util.List;

public final class PolymorphismUtils {

    private PolymorphismUtils() {
    }

    // Parametric polymorphism: the same generic method works for Zombie, Plant, or Movable lists.
    public static <T> List<T> snapshotEntities(List<? extends T> source) {
        return new ArrayList<>(source);
    }

    /** Counts how many objects in a list are of a given type (class OR interface), e.g. Damageable.class. */
    public static int countOfType(List<?> entities, Class<?> type) {
        int count = 0;
        for (Object entity : entities) {
            if (type.isInstance(entity)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Damages every target in the list. "? extends Damageable" (bounded wildcard) means:
     * a List<Plant>, a List<Zombie> or a List<Damageable> are all accepted.
     */
    public static void damageAll(List<? extends Damageable> targets, int damage) {
        for (Damageable target : targets) {
            target.takeDamage(damage); // dynamic binding: Plant's or Zombie's version runs
        }
    }

    public static <T> void printEntities(List<T> entities) {
        for (T entity : entities) {
            GameLogger.info(entity.getClass().getSimpleName());
        }
    }
}
