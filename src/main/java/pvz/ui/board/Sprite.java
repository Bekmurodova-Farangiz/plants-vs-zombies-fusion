package pvz.ui.board;

import javafx.scene.Node;

/**
 * The picture of ONE model object (a plant, a zombie, a pea, ...).
 *
 * Generic class: T is the type of model object it draws, so a Sprite&lt;Zombie&gt;
 * can only be made for a Zombie (checked by the compiler).
 * The model never knows its sprite; the sprite reads the model and draws it (MVC).
 */
abstract class Sprite<T> {

    protected final T model;

    protected Sprite(T model) {
        this.model = model;
    }

    /** The JavaFX node that is put on the screen. */
    abstract Node getNode();

    /**
     * Read the model and update the picture: position, image, effects.
     * @param seconds game time since the last update (0 while the game is paused),
     *                used for animations that only exist on screen
     */
    abstract void update(double seconds);
}
