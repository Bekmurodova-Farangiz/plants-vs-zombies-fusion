package pvz.ui.board;

import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.plant.Plant;

/**
 * Base class of all plant pictures. It centres the picture in the plant's cell
 * and shows the green "infected" look. Each kind of plant only decides
 * WHICH picture to show right now: currentImage(...) (Template Method again).
 */
abstract class PlantSprite extends Sprite<Plant> {

    private static final double INFECTED_OPACITY = 0.6;
    private static final double INFECTED_ROTATION_DEGREES = -7.0;

    protected final ImageView view = new ImageView();
    private boolean infectedLookApplied;

    PlantSprite(Plant plant) {
        super(plant);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(Plant.BODY_SIZE);
        view.setFitHeight(Plant.BODY_SIZE);
        view.setMouseTransparent(true);
    }

    @Override
    final Node getNode() {
        return view;
    }

    @Override
    final void update(double seconds) {
        Image image = currentImage(seconds);
        if (view.getImage() != image) {
            view.setImage(image);
        }
        layOut();

        if (model.isInfected() && !infectedLookApplied) {
            infectedLookApplied = true;
            applyInfectedLook();
        }
    }

    /** Which picture to show now. @param seconds game time since the last update */
    protected abstract Image currentImage(double seconds);

    /** Centres the picture in the plant's cell. A subclass may change size first (the explosion). */
    protected void layOut() {
        double width = view.getLayoutBounds().getWidth();
        double height = view.getLayoutBounds().getHeight();
        view.setTranslateX(model.getCenterX() - width / 2.0);
        view.setTranslateY(model.getCenterY() - height / 2.0);
    }

    private void applyInfectedLook() {
        ColorAdjust infectedTint = new ColorAdjust();
        infectedTint.setHue(0.45);
        infectedTint.setSaturation(0.75);
        infectedTint.setBrightness(-0.18);
        infectedTint.setContrast(0.2);

        Glow infectedGlow = new Glow(0.35);
        infectedGlow.setInput(infectedTint);

        view.setEffect(infectedGlow);
        view.setOpacity(INFECTED_OPACITY);
        view.setRotate(INFECTED_ROTATION_DEGREES);
    }
}
