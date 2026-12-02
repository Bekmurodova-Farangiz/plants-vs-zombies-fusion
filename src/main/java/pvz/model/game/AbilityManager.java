package pvz.model.game;

import pvz.model.zombie.Zombie;
import pvz.util.GameLogger;

/**
 * The player's two tools: the cage (trap one zombie) and the shovel (dig up a plant).
 * Only one tool can be "in the hand" at a time.
 *
 * The cage's own rules (cost, cooldown, trapping) stay in CageAbility;
 * this class decides WHEN the tools may be used.
 */
final class AbilityManager {

    private final GameBoard board;
    private final BoardState state;
    private final ResourceManager resources;
    private final CageAbility cage;
    private boolean shovelModeActive;

    AbilityManager(GameBoard board, BoardState state, ResourceManager resources, CageAbility cage) {
        this.board = board;
        this.state = state;
        this.resources = resources;
        this.cage = cage;
    }

    // ---------- cage ----------

    boolean activateCage() {
        if (!board.isRunning() || !cage.isReady()) {
            return false;
        }

        if (!canAffordCage()) {
            return false;
        }

        deactivateShovel();
        cage.activate();
        return true;
    }

    void deactivateCage() {
        cage.deactivate();
    }

    boolean isCageActive() {
        return cage.isActive();
    }

    long getRemainingCageCooldownMillis() {
        return cage.getRemainingCooldownMillis();
    }

    /** One game step: the cage cooldown gets shorter. */
    void update(double seconds) {
        cage.update(seconds);
    }

    /** Called when the player clicks a zombie: traps it if the cage is in the hand. */
    boolean tryUseCageOnZombie(Zombie zombie) {
        if (!cage.isActive() || zombie == null || zombie.isDead() || !state.getZombies().contains(zombie)) {
            return false;
        }

        if (!canAffordCage()) {
            cage.deactivate();
            return false;
        }

        resources.spend(CageAbility.SUN_COST, CageAbility.WATER_COST);
        cage.trap(zombie);
        return true;
    }

    private boolean canAffordCage() {
        if (!resources.canAfford(CageAbility.SUN_COST, CageAbility.WATER_COST)) {
            GameLogger.info("Not enough resources!");
            return false;
        }
        return true;
    }

    // ---------- shovel ----------

    boolean activateShovel() {
        if (!board.isRunning()) {
            return false;
        }

        cage.deactivate();
        shovelModeActive = true;
        return true;
    }

    void deactivateShovel() {
        shovelModeActive = false;
    }

    boolean isShovelActive() {
        return shovelModeActive;
    }

    /** Puts both tools away (when a plant card is chosen, or when the match ends). */
    void deactivateAll() {
        cage.deactivate();
        shovelModeActive = false;
    }
}
