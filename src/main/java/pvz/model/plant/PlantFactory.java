package pvz.model.plant;

import pvz.model.game.GameBoard;
import pvz.util.Registry;

/**
 * Creates plants. The concrete plant classes (PeaShooter, Sunflower, ...) are package-private:
 * code outside pvz.model.plant cannot name them, it only gets a Plant from this factory.
 * That is information hiding: the package's interface is Plant + PlantType + PlantFactory.
 */
public final class PlantFactory {

    @FunctionalInterface
    public interface PlantCreator {
        Plant create(int row, int col, GameBoard board);
    }

    // Our own generic class: the key must be an enum (PlantType), the value is a PlantCreator.
    private static final Registry<PlantType, PlantCreator> REGISTRY =
            new Registry<>(PlantType.class, "PlantFactory");

    static {
        registerPlant(PlantType.PEA_SHOOTER, (row, col, board) -> new PeaShooter(row, col));
        registerPlant(PlantType.WALL_PLANT, (row, col, board) -> new WallPlant(row, col));
        registerPlant(PlantType.SUNFLOWER, (row, col, board) -> new Sunflower(row, col));
        registerPlant(PlantType.WATER_PLANT, (row, col, board) -> new WaterPlant(row, col));
        registerPlant(PlantType.BOMB_PLANT, (row, col, board) -> new BombPlant(row, col));
        registerPlant(PlantType.ICE_PLANT, (row, col, board) -> new IcePlant(row, col));
    }

    private PlantFactory() {
    }

    public static void registerPlant(PlantType type, PlantCreator creator) {
        // Registry checks for null and throws IllegalArgumentException (fail fast).
        REGISTRY.register(type, creator);
    }

    public static boolean isRegistered(PlantType type) {
        return REGISTRY.contains(type);
    }

    public static Plant createPlant(PlantType type, int row, int col, GameBoard board) {
        PlantCreator creator = REGISTRY.get(type);
        return creator.create(row, col, board);
    }
}
