package pvz.ui.board;

import javafx.scene.image.Image;

import pvz.model.plant.Plant;

/** A plant whose pictures loop all the time (the Water Plant: a new picture every 0.3 s). */
final class LoopingPlantSprite extends PlantSprite {

    private final Image[] frames;
    private final double frameSeconds;
    private double seconds;

    LoopingPlantSprite(Plant plant, Image[] frames, double frameSeconds) {
        super(plant);
        this.frames = frames;
        this.frameSeconds = frameSeconds;
    }

    @Override
    protected Image currentImage(double elapsed) {
        if (model.isInfected()) {
            return frames[0];
        }
        seconds += elapsed;
        return frames[(int) (seconds / frameSeconds) % frames.length];
    }
}
