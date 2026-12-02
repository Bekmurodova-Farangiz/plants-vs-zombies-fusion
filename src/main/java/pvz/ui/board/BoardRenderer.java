package pvz.ui.board;

import javafx.scene.layout.Pane;

import pvz.model.entity.Bullet;
import pvz.model.entity.Sun;
import pvz.model.entity.WaterDrop;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;

/**
 * The VIEW of one match: draws everything that is on the GameBoard (the model).
 *
 * render(...) is called after every game step. Each layer compares its sprites with
 * the model's lists: new objects get a sprite, removed objects lose theirs, and every
 * sprite reads its object again. The model never calls the view (MVC, low coupling).
 *
 * Layers from back to front: plants, zombies, peas, suns, water drops.
 */
public final class BoardRenderer extends Pane {

    private final GameBoard board;
    private final SpriteLayer<Plant> plants;
    private final SpriteLayer<Zombie> zombies;
    private final SpriteLayer<Bullet> bullets;
    private final SpriteLayer<Sun> suns;
    private final SpriteLayer<WaterDrop> waterDrops;

    public BoardRenderer(GameBoard board) {
        this.board = board;
        // Each layer gets a "factory" that makes the right sprite for a new object.
        plants = new SpriteLayer<>(PlantSprites::create);
        zombies = new SpriteLayer<>(zombie -> new ZombieSprite(zombie, board));
        bullets = new SpriteLayer<>(BulletSprite::new);
        suns = new SpriteLayer<>(SunSprite::new);
        waterDrops = new SpriteLayer<>(drop -> new WaterDropSprite(drop, board));

        setPrefSize(BoardMetrics.COLUMNS * BoardMetrics.CELL_WIDTH, BoardMetrics.ROWS * BoardMetrics.CELL_HEIGHT);
        setPickOnBounds(false);   // clicks on empty space reach the cells below (to place plants)
        getChildren().addAll(plants.getPane(), zombies.getPane(), bullets.getPane(),
                suns.getPane(), waterDrops.getPane());
        render(0);
    }

    /** @param seconds game time since the last render (0 while paused, so screen-only animations stop too) */
    public void render(double seconds) {
        plants.sync(board.getPlantsSnapshot(), seconds);
        zombies.sync(board.getZombiesSnapshot(), seconds);
        bullets.sync(board.getBullets(), seconds);
        suns.sync(board.getSuns(), seconds);
        waterDrops.sync(board.getWaterDrops(), seconds);
    }
}
