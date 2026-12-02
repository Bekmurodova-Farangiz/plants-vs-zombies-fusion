package pvz.ui.board;

import javafx.scene.image.Image;

import pvz.model.plant.Plant;

/**
 * Pea Shooter and Ice Plant: idle -> charging -> firing pictures every time the
 * plant starts a shot (its shot count goes up), 0.165 s per picture.
 * The fused Pea Shooter (a tank) has its own set of pictures.
 */
final class ShooterPlantSprite extends PlantSprite {

    private static final double FRAME_SECONDS = 0.165;

    private final Image[] normalFrames;
    private final Image[] fusedFrames;
    private int lastShotCount;
    private double secondsSinceShotStarted = Double.MAX_VALUE;   // "no shot playing"

    ShooterPlantSprite(Plant plant, Image[] normalFrames, Image[] fusedFrames) {
        super(plant);
        this.normalFrames = normalFrames;
        this.fusedFrames = fusedFrames;
    }

    @Override
    protected Image currentImage(double seconds) {
        Image[] frames = model.getFusionLevel() > 1 && fusedFrames != null ? fusedFrames : normalFrames;

        if (model.isInfected()) {
            return frames[0];
        }

        if (model.getShotCount() != lastShotCount) {   // the plant started a new shot
            lastShotCount = model.getShotCount();
            secondsSinceShotStarted = 0;
        } else if (secondsSinceShotStarted != Double.MAX_VALUE) {
            secondsSinceShotStarted += seconds;
        }

        // The animation shows every picture once (0.165 s each), then goes back to idle.
        int frame = (int) (secondsSinceShotStarted / FRAME_SECONDS);
        if (frame >= frames.length) {
            secondsSinceShotStarted = Double.MAX_VALUE;
            return frames[0];
        }
        return frames[frame];
    }
}
