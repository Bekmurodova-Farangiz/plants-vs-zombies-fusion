package pvz.util;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Our own generic class (parametric polymorphism).
 *
 * K = the key type. It is BOUNDED: "K extends Enum<K>" means only enum types
 *     (PlantType, ZombieType, ...) can be keys, so we can store them in a fast EnumMap.
 * T = the value type. It can be anything: a PlantCreator, an IntFunction, a String...
 *
 * PlantFactory uses Registry<PlantType, PlantCreator>
 * ZombieFactory uses Registry<ZombieType, IntFunction<? extends Zombie>>
 * The same code is written once and reused with different types (no casts, checked at compile time).
 */
public final class Registry<K extends Enum<K>, T> {

    private final String name;
    private final Map<K, T> entries;

    public Registry(Class<K> keyType, String name) {
        if (keyType == null) {
            throw new IllegalArgumentException("Key type must not be null.");
        }

        this.name = name;
        this.entries = new EnumMap<>(keyType);
    }

    /** Adds (or replaces) the value for a key. Fails fast on null input. */
    public void register(K key, T value) {
        if (key == null) {
            throw new IllegalArgumentException(name + ": key must not be null.");
        }
        if (value == null) {
            throw new IllegalArgumentException(name + ": value for " + key + " must not be null.");
        }

        entries.put(key, value);
    }

    /** Returns the value for a key, or throws if nothing was registered. */
    public T get(K key) {
        if (key == null) {
            throw new IllegalArgumentException(name + ": key must not be null.");
        }

        T value = entries.get(key);

        if (value == null) {
            throw new IllegalArgumentException(name + ": nothing registered for " + key);
        }

        return value;
    }

    public boolean contains(K key) {
        return key != null && entries.containsKey(key);
    }

    public int size() {
        return entries.size();
    }

    /** Read-only view of the keys (information hiding: callers cannot change the map). */
    public Set<K> keys() {
        return Collections.unmodifiableSet(entries.keySet());
    }
}
