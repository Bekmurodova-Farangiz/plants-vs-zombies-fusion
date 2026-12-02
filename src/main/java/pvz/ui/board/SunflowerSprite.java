package pvz.ui.board;

import javafx.scene.image.Image;

import pvz.model.entity.ResourceProducer;
import pvz.model.plant.Plant;

/**
 * The Sunflower plays its 5 "making a sun" pictures during the last 0.75 s before
 * the sun appears (it asks the model how long until the next sun). Fused, its idle
 * picture is the double sunflower.
 */
final class SunflowerSprite extends PlantSprite {

    private static final double FRAME_SECONDS = 0.15;

    private final Image[] frames;
    private final Image fusedImage;

    SunflowerSprite(Plant plant, Image[] frames, Image fusedImage) {
        super(plant);
        this.frames = frames;
        this.fusedImage = fusedImage;
    }

    @Override
    protected Image currentImage(double seconds) {
        Image idle = model.getFusionLevel() > 1 ? fusedImage : frames[0];
        if (model.isInfected() || !(model instanceof ResourceProducer)) {
            return idle;
        }

        double secondsLeft = ((ResourceProducer) model).getSecondsUntilNextProduction();
        double animationLength = FRAME_SECONDS * frames.length;
        if (secondsLeft > animationLength) {
            return idle;
        }

        int frame = (int) ((animationLength - secondsLeft) / FRAME_SECONDS);
        return frames[Math.max(0, Math.min(frame, frames.length - 1))];
    }
}
