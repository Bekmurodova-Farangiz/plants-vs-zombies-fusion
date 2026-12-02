package pvz.ui.board;

import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.entity.WaterDrop;
import pvz.model.game.GameBoard;
import pvz.util.ImageAssets;

/** A water drop. Click it to collect it; then it squeezes and fades away. */
final class WaterDropSprite extends Sprite<WaterDrop> {

    private static final Image WATER_DROP_IMAGE = ImageAssets.load("/assets/water.png");

    private final ImageView view = new ImageView(WATER_DROP_IMAGE);

    WaterDropSprite(WaterDrop drop, GameBoard board) {
        super(drop);
        view.setFitWidth(80);
        view.setFitHeight(120);
        view.setTranslateX(drop.getX());
        view.setTranslateY(drop.getY());
        // Controller part: the click goes to the board, the board adds the water.
        view.setOnMouseClicked(e -> board.collectWaterDrop(model));
    }

    @Override
    Node getNode() {
        return view;
    }

    @Override
    void update(double seconds) {
        if (!model.isCollected()) {
            view.setMouseTransparent(false);
            return;
        }

        // Squeeze / evaporate: each game step a bit flatter and more transparent.
        int steps = model.getStepsSinceCollected();
        view.setMouseTransparent(true);
        view.setScaleX(1.2);
        view.setScaleY(Math.max(0, 1.0 - steps * 0.08));
        view.setOpacity(Math.max(0, 1.0 - steps * 0.12));
    }
}
