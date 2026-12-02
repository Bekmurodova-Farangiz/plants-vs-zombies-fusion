package pvz.model.game;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import pvz.model.plant.Plant;
import pvz.model.plant.PlantFactory;
import pvz.model.plant.PlantType;
import pvz.util.GameLogger;

/**
 * Everything about putting plants on the board and taking them off:
 * the selected plant card, the seed-screen choice, placing (cost, cooldown,
 * graves, occupied cells), fusion, the shovel's dig-up and removing dead plants.
 */
final class PlacementService {

    private final GameBoard board;
    private final BoardState state;
    private final ResourceManager resources;
    private PlantType selectedPlantType = PlantType.PEA_SHOOTER;
    // The plants the player chose on the seed screen. Empty = every plant is allowed.
    private final Set<PlantType> allowedPlants = EnumSet.noneOf(PlantType.class);
    private Consumer<Plant> plantRemovedHandler;

    PlacementService(GameBoard board, BoardState state, ResourceManager resources) {
        this.board = board;
        this.state = state;
        this.resources = resources;
    }

    // ---------- the selected plant card ----------

    void setSelectedPlantType(PlantType type) {
        this.selectedPlantType = type;
        GameLogger.info("Selected plant: " + type.getIdentifier());
    }

    PlantType getSelectedPlantType() {
        return selectedPlantType;
    }

    /** Only these plant types can be placed in this match (the seed-screen choice). */
    void setAllowedPlants(List<PlantType> plantTypes) {
        allowedPlants.clear();
        allowedPlants.addAll(plantTypes);

        if (!allowedPlants.isEmpty() && !allowedPlants.contains(selectedPlantType)) {
            selectedPlantType = plantTypes.get(0);
        }
    }

    boolean isPlantAllowed(PlantType type) {
        return allowedPlants.isEmpty() || allowedPlants.contains(type);
    }

    // ---------- placing and fusing ----------

    /** The player clicked a cell: place the selected plant, fuse, or use the shovel. */
    Plant placePlantAt(int row, int col) {
        if (!board.isRunning()) {
            return null;
        }

        if (board.isShovelModeActive()) {
            digUpPlantAt(row, col);
            return null;
        }

        if (board.isCageModeActive()) {
            return null;
        }

        BoardCell cell = state.cellAt(row, col);

        if (cell.hasGrave()) {
            GameLogger.info("Cannot place a plant on a grave.");
            return null;
        }

        if (cell.isOccupied()) {
            if (cell.getOccupant().isInfected()) {
                GameLogger.info("Cannot place or fuse on an infected plant.");
                return null;
            }
            return tryFusePlant(cell);
        }

        if (!isPlantAllowed(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " was not chosen for this level.");
            return null;
        }

        if (resources.isOnCooldown(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " is on cooldown!");
            return null;
        }

        if (!hasEnoughResources(selectedPlantType)) {
            return null;
        }

        Plant plant = PlantFactory.createPlant(selectedPlantType, row, col, board);

        resources.spendFor(selectedPlantType);
        resources.startCooldown(selectedPlantType);

        cell.setOccupant(plant);
        state.getPlants().add(plant);

        board.startShooting(plant);
        plant.onPlaced(board);
        board.notifyListeners(listener -> listener.onPlantPlaced(plant));

        GameLogger.info("Placed " + selectedPlantType.getIdentifier() + " at row " + row + ", col " + col);

        return plant;
    }

    private Plant tryFusePlant(BoardCell cell) {
        Plant occupant = cell.getOccupant();

        // Polymorphism: the plant itself says whether it accepts this fusion.
        if (!occupant.canFuseWith(selectedPlantType)) {
            GameLogger.info("This plant cannot be fused with " + selectedPlantType.getIdentifier() + ".");
            return null;
        }

        if (resources.isOnCooldown(selectedPlantType)) {
            GameLogger.info(selectedPlantType.getIdentifier() + " is on cooldown!");
            return null;
        }

        if (!hasEnoughResources(selectedPlantType)) {
            return null;
        }

        resources.spendFor(selectedPlantType);
        resources.startCooldown(selectedPlantType);
        occupant.fuse();
        board.notifyListeners(listener -> listener.onPlantPlaced(occupant));

        GameLogger.info("Fused " + selectedPlantType.getIdentifier() + " at row " + cell.getRow() + ", col " + cell.getCol());
        return occupant;
    }

    private boolean hasEnoughResources(PlantType plantType) {
        if (!resources.canAfford(plantType)) {
            GameLogger.info("Not enough resources!");
            return false;
        }

        return true;
    }

    // ---------- removing plants ----------

    /**
     * Removes the plant in this cell (no refund). The shovel is used once, then put away.
     * An INFECTED plant cannot be dug up: the parasite's damage stays on the board,
     * so the shovel stays in the player's hand to choose another plant.
     */
    boolean digUpPlantAt(int row, int col) {
        BoardCell cell = state.cellAt(row, col);

        if (!cell.isOccupied()) {
            board.deactivateShovelMode();
            GameLogger.info("Nothing to dig up here.");
            return false;
        }

        if (cell.getOccupant().isInfected()) {
            GameLogger.info("An infected plant cannot be removed with the shovel.");
            return false;
        }

        board.deactivateShovelMode();
        removePlant(cell.getOccupant());
        GameLogger.info("Dug up the plant at row " + row + ", col " + col);
        return true;
    }

    void setPlantRemovedHandler(Consumer<Plant> plantRemovedHandler) {
        this.plantRemovedHandler = plantRemovedHandler;
    }

    /** Takes a plant off the board (eaten, exploded or dug up). */
    void removePlant(Plant plant) {
        if (plant == null || !state.getPlants().remove(plant)) {
            return;
        }

        plant.stopShooting();
        state.cellAt(plant.getRow(), plant.getCol()).clearOccupant();
        plant.onRemoved();

        if (plantRemovedHandler != null) {
            plantRemovedHandler.accept(plant);
        }
        board.notifyListeners(listener -> listener.onPlantRemoved(plant));
    }
}
