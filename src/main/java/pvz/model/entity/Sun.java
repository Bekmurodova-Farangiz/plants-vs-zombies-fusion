package pvz.model.entity;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.util.ImageAssets;

public class Sun implements Movable {

    private static final Image SUN_IMAGE = ImageAssets.load("/assets/sun.png");

    private final ImageView view;
    private int value;

    private double targetX;
    private double targetY;

    public Sun(double x, double y, double targetX, double targetY) {
        this(x, y, targetX, targetY, 25);
    }

    public Sun(double x, double y, double targetX, double targetY, int value) {
        view = new ImageView(SUN_IMAGE);

        view.setFitWidth(90);
        view.setFitHeight(60);

        view.setTranslateX(x);
        view.setTranslateY(y);

        this.targetX = targetX;
        this.targetY = targetY;

        this.value = value;
    }

    // Movable: each tick the sun flies a little closer to the sun counter.
    @Override
    public void move() {
        double currentX = view.getTranslateX();
        double currentY = view.getTranslateY();

        double dx = targetX - currentX;
        double dy = targetY - currentY;

        view.setTranslateX(currentX + dx * 0.03);
        view.setTranslateY(currentY + dy * 0.03);
    }

    public boolean hasReachedTarget() {
        double dx = targetX - view.getTranslateX();
        double dy = targetY - view.getTranslateY();

        double distance = Math.sqrt(dx * dx + dy * dy);
        return distance < 15;
    }

    public ImageView getView() {
        return view;
    }

    public int getValue() {
        return value;
    }
}
