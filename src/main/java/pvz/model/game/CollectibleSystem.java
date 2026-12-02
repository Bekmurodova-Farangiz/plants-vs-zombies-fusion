package pvz.model.game;

import java.util.List;

import pvz.model.entity.Sun;
import pvz.model.entity.WaterDrop;
import pvz.model.plant.Plant;
import pvz.util.GameLogger;

/**
 * Suns and water drops: the resources the plants produce.
 * A sun flies to the sun counter by itself; a water drop must be clicked
 * before it fades away. Both end up in the ResourceManager.
 */
final class CollectibleSystem {

    private final GameBoard board;
    private final BoardState state;
    private final ResourceManager resources;

    CollectibleSystem(GameBoard board, BoardState state, ResourceManager resources) {
        this.board = board;
        this.state = state;
        this.resources = resources;
    }

    void addSunPoints(int amount) {
        if (board.isMatchEnded()) {
            return;
        }

        resources.addSun(amount);
        GameLogger.info("Sun points: " + resources.getSunPoints());
    }

    void addWaterPoints(int amount) {
        if (board.isMatchEnded()) {
            return;
        }

        resources.addWater(amount);
        GameLogger.info("Water points: " + resources.getWaterPoints());
    }

    void spawnSunFromPlant(Plant plant, int amount) {
        if (board.isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        // The sun starts at the plant and flies to the sun counter.
        Sun sun = new Sun(plant.getCenterX(), plant.getCenterY(),
                BoardMetrics.SUN_COUNTER_X, BoardMetrics.SUN_COUNTER_Y, amount);
        sun.getView().setMouseTransparent(true);
        state.getSuns().add(sun);
        board.addView(sun.getView());
    }

    void spawnWaterDropFromPlant(Plant plant) {
        if (board.isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        WaterDrop drop = new WaterDrop(plant.getCenterX(), plant.getCenterY());

        // The player collects a water drop by clicking it.
        drop.getView().setOnMouseClicked(e -> {
            if (board.isMatchEnded()) {
                return;
            }

            if (!drop.isCollected()) {
                drop.collect();
                addWaterPoints(drop.getValue());
            }
        });

        state.getWaterDrops().add(drop);
        board.addView(drop.getView());
    }

    /** One game-loop tick: move the suns, fade the water drops, remove the finished ones. */
    void update() {
        List<Sun> suns = state.getSuns();
        for (int i = suns.size() - 1; i >= 0; i--) {
            Sun sun = suns.get(i);
            sun.move();

            if (sun.hasReachedTarget()) {
                addSunPoints(sun.getValue());
                board.removeView(sun.getView());
                suns.remove(i);
            }
        }

        List<WaterDrop> drops = state.getWaterDrops();
        for (int i = drops.size() - 1; i >= 0; i--) {
            WaterDrop drop = drops.get(i);
            drop.update();

            if (drop.isFinished()) {
                board.removeView(drop.getView());
                drops.remove(i);
            }
        }
    }

    /** When the match ends, water drops can no longer be clicked. */
    void disableClicks() {
        for (WaterDrop drop : state.getWaterDrops()) {
            drop.getView().setOnMouseClicked(null);
            drop.getView().setMouseTransparent(true);
        }
    }
}
