package pvz.model.zombie;

import java.util.function.IntFunction;

import pvz.util.Registry;

/**
 * Creates zombies. The concrete zombie classes are package-private (hidden):
 * outside pvz.model.zombie the game only knows Zombie, ZombieType and this factory.
 */
public final class ZombieFactory {

    // Our own generic class again, this time with different type arguments:
    // key = ZombieType, value = a function "row -> new zombie".
    private static final Registry<ZombieType, IntFunction<? extends Zombie>> REGISTRY =
            new Registry<>(ZombieType.class, "ZombieFactory");

    static {
        registerZombie(ZombieType.NORMAL, NormalZombie::new);
        registerZombie(ZombieType.FAST, FastZombie::new);
        registerZombie(ZombieType.FAT, FatZombie::new);
        registerZombie(ZombieType.TANK, TankZombie::new);
        registerZombie(ZombieType.PARASITE, ParasiteZombie::new);
        registerZombie(ZombieType.SUMMONER, SummonZombie::new);
        registerZombie(ZombieType.JUMPER, JumperZombie::new);
        registerZombie(ZombieType.HEALER, HealerZombie::new);
    }

    private ZombieFactory() {
    }

    public static void registerZombie(ZombieType type, IntFunction<? extends Zombie> creator) {
        REGISTRY.register(type, creator);
    }

    public static boolean isRegistered(ZombieType type) {
        return REGISTRY.contains(type);
    }

    public static Zombie createZombie(ZombieType type, int row) {
        return REGISTRY.get(type).apply(row);
    }
}
