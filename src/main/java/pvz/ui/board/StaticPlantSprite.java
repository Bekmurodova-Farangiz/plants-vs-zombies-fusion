package pvz.ui.board;

import javafx.scene.image.Image;

import pvz.model.plant.Plant;

/** A plant that always shows the same picture (the Wall Plant). */
final class StaticPlantSprite extends PlantSprite {

    private final Image image;

    StaticPlantSprite(Plant plant, Image image) {
        super(plant);
        this.image = image;
    }

    @Override
    protected Image currentImage(double seconds) {
        return image;
    }
}
