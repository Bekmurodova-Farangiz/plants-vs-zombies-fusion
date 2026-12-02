/**
 * The match itself. {@code GameBoard} is a facade: it delegates the work to
 * {@code SpawnController} (waves, new zombies), {@code CombatSystem} (shooting,
 * collisions, damage), {@code PlacementService} (placing, fusing, removing plants),
 * {@code AbilityManager} (cage, shovel) and {@code CollectibleSystem} (suns, water drops),
 * which share one {@code BoardState}. Also here: resources and cooldowns, wave counting,
 * difficulty and the game events ({@code GameEventListener}, Observer pattern).
 * Like the whole model, this package uses no JavaFX: it can run (and be tested) without a window.
 */
package pvz.model.game;
