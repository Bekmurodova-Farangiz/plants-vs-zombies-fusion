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
        registerPlant(PlantType.SUNFLOWER, Sunflower::new);
        registerPlant(PlantType.WATER_PLANT, WaterPlant::new);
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

    public static Plant createPlant(String identifier, int row, int col, GameBoard board) {
        PlantType type = PlantType.tryFromIdentifier(identifier).orElse(PlantType.PEA_SHOOTER);

        if (type == PlantType.PEA_SHOOTER && !PlantType.PEA_SHOOTER.getIdentifier().equalsIgnoreCase(identifier)
                && !PlantType.PEA_SHOOTER.name().equalsIgnoreCase(identifier)) {
            GameLogger.error("Unknown plant type '" + identifier + "'. Falling back to PeaShooter.");
        }

        return createPlant(type, row, col, board);
    }
}
