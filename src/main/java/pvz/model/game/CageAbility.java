package pvz.model.game;

import pvz.model.zombie.Zombie;

/**
 * The cage power-up: its cost, its 8-second cooldown and whether the
 * player has it "armed" (selected and waiting for a click on a zombie).
 * GameBoard checks resources and game state; this class owns the cage's own rules.
 * The cooldown is counted in game time (update(seconds), called every game step).
 */
public final class CageAbility {

    public static final int SUN_COST = 50;
    public static final int WATER_COST = 50;
    private static final double DEFAULT_TRAP_SECONDS = 10.0;
    private static final double COOLDOWN_SECONDS = 8.0;

    private final double trapSeconds;
    private boolean active;
    private double cooldownSecondsLeft;

    public CageAbility() {
        this(DEFAULT_TRAP_SECONDS);
    }

    /** The trap time can be longer when the player owns the "Strong Cage" upgrade. */
    public CageAbility(double trapSeconds) {
        if (trapSeconds <= 0) {
            throw new IllegalArgumentException("Trap time must be positive.");
        }
        this.trapSeconds = trapSeconds;
    }

    public double getTrapSeconds() {
        return trapSeconds;
    }

    public boolean isActive() {
        return active;
    }

    public void activate() {
        active = true;
    }

    public void deactivate() {
        active = false;
    }

    public boolean isReady() {
        return cooldownSecondsLeft <= 1e-9;
    }

    public long getRemainingCooldownMillis() {
        return Math.round(cooldownSecondsLeft * 1000);
    }

    /** Game time passes: the cooldown gets shorter. */
    public void update(double seconds) {
        cooldownSecondsLeft = Math.max(0, cooldownSecondsLeft - seconds);
    }

    /** Traps the zombie, disarms the cage and starts its cooldown. */
    public void trap(Zombie zombie) {
        zombie.trapForSeconds(trapSeconds);
        active = false;
        cooldownSecondsLeft = COOLDOWN_SECONDS;
    }
}
