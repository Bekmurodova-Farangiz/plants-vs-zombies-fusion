package pvz.ui.board;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;

import pvz.model.game.BoardMetrics;
import pvz.model.plant.Explosive;
import pvz.model.plant.Plant;

/**
 * The Bomb Plant: its normal picture, then the explosion. The explosion pictures are
 * 3 parts of one sprite sheet, drawn as big as the blast area (centred on the bomb).
 */
final class BombPlantSprite extends PlantSprite {

    private static final double EXPLOSION_VISUAL_SCALE = 1.1;

    private final Image idleImage;
    private final Image explosionSheet;

    BombPlantSprite(Plant plant, Image idleImage, Image explosionSheet) {
        super(plant);
        this.idleImage = idleImage;
        this.explosionSheet = explosionSheet;
    }

    private Explosive bomb() {
        return (Explosive) model;
    }

    @Override
    protected Image currentImage(double seconds) {
        return bomb().isExploding() ? explosionSheet : idleImage;
    }

    @Override
    protected void layOut() {
        if (bomb().isExploding()) {
            int frames = bomb().getExplosionFrameCount();
            double frameWidth = explosionSheet.getWidth() / frames;
            view.setViewport(new Rectangle2D(bomb().getExplosionFrame() * frameWidth, 0,
                    frameWidth, explosionSheet.getHeight()));
            view.setPreserveRatio(false);
            view.setFitWidth(bomb().getBlastArea().getColumnSpan() * BoardMetrics.CELL_WIDTH * EXPLOSION_VISUAL_SCALE);
            view.setFitHeight(bomb().getBlastArea().getRowSpan() * BoardMetrics.CELL_HEIGHT * EXPLOSION_VISUAL_SCALE);
        } else {
            view.setViewport(null);
            view.setPreserveRatio(true);
            view.setFitWidth(Plant.BODY_SIZE);
            view.setFitHeight(Plant.BODY_SIZE);
        }
        super.layOut();
    }
}
