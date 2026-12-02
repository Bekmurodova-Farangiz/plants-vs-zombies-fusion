package pvz.ui.board;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import javafx.scene.layout.Pane;

/**
 * One layer of the board picture (for example "all zombies").
 * Every frame, sync(...) makes the layer match the model list:
 * a new model object gets a new sprite, a removed one loses its sprite,
 * and every sprite is updated.
 *
 * Generic class: one SpriteLayer&lt;Zombie&gt;, one SpriteLayer&lt;Bullet&gt;, ... all with the same code.
 */
final class SpriteLayer<T> {

    private final Pane pane = new Pane();
    private final Function<T, Sprite<T>> spriteFactory;
    // IdentityHashMap: each model OBJECT has its own sprite (two equal objects are still two sprites).
    private final Map<T, Sprite<T>> sprites = new IdentityHashMap<>();

    SpriteLayer(Function<T, Sprite<T>> spriteFactory) {
        this.spriteFactory = spriteFactory;
        pane.setPickOnBounds(false);   // clicks on empty space go through to the cells below
    }

    Pane getPane() {
        return pane;
    }

    void sync(List<? extends T> models, double seconds) {
        Set<T> stillThere = Collections.newSetFromMap(new IdentityHashMap<>());
        stillThere.addAll(models);

        // remove the sprites of objects that left the board
        Iterator<Map.Entry<T, Sprite<T>>> it = sprites.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<T, Sprite<T>> entry = it.next();
            if (!stillThere.contains(entry.getKey())) {
                pane.getChildren().remove(entry.getValue().getNode());
                it.remove();
            }
        }

        // add sprites for new objects, then update every sprite
        for (T model : models) {
            Sprite<T> sprite = sprites.get(model);
            if (sprite == null) {
                sprite = spriteFactory.apply(model);
                sprites.put(model, sprite);
                pane.getChildren().add(sprite.getNode());
            }
            sprite.update(seconds);
        }
    }
}
