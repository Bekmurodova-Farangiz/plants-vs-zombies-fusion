package pvz.ui.board;

import java.util.EnumMap;
import java.util.Map;

import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;

import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieType;
import pvz.util.ImageAssets;

/**
 * The picture of a zombie: its body (the right picture for its type and animation
 * frame), the cage when it is trapped, a blue tint when it is slowed, a green glow
 * when it was healed, and the "climbing out of the ground" effect.
 * Clicking it uses the cage on it (if the cage is in the player's hand).
 */
final class ZombieSprite extends Sprite<Zombie> {

    private static final Image CAGE_IMAGE = ImageAssets.load("/assets/cage.png");
    private static final double SIZE = Zombie.BODY_SIZE;
    private static final double RISE_DEPTH = 90;
    private static final Map<ZombieType, Image[]> FRAMES = new EnumMap<>(ZombieType.class);

    static {
        FRAMES.put(ZombieType.NORMAL, ImageAssets.loadAll("/assets/zombie.png"));
        FRAMES.put(ZombieType.FAST, ImageAssets.loadAll("/assets/fast_zombie.png"));
        FRAMES.put(ZombieType.FAT, ImageAssets.loadAll("/assets/fat_zombie.png"));
        FRAMES.put(ZombieType.TANK, ImageAssets.loadAll("/assets/tank_zombie.png"));
        FRAMES.put(ZombieType.PARASITE, ImageAssets.loadAll("/assets/parasite.png"));
        FRAMES.put(ZombieType.SUMMONER, ImageAssets.loadAll("/assets/summon_zombie.png"));
        FRAMES.put(ZombieType.JUMPER, ImageAssets.loadAll(
                "/assets/jumper_zombie_animation/jumper_zombie_1.png",
                "/assets/jumper_zombie_animation/jumper_zombie_2.png",
                "/assets/jumper_zombie_animation/jumper_zombie_3.png",
                "/assets/jumper_zombie_animation/jumper_zombie_4.png"));
        FRAMES.put(ZombieType.HEALER, ImageAssets.loadAll(
                "/assets/healer_zombie_animation/healer_zombie_1.png",
                "/assets/healer_zombie_animation/healer_zombie_2.png",
                "/assets/healer_zombie_animation/healer_zombie_3.png",
                "/assets/healer_zombie_animation/healer_zombie_4.png",
                "/assets/healer_zombie_animation/healer_zombie_5.png"));
    }

    private final Pane view = new Pane();
    private final ImageView body = new ImageView();
    private final ImageView cage = new ImageView(CAGE_IMAGE);
    private final ColorAdjust frozenTint = createFrozenTint();
    private final Glow healGlow = new Glow(0);
    private final Rectangle groundClip = new Rectangle(SIZE, SIZE);
    private final Image[] frames;

    ZombieSprite(Zombie zombie, GameBoard board) {
        super(zombie);
        frames = FRAMES.getOrDefault(zombie.getType(), FRAMES.get(ZombieType.NORMAL));

        body.setFitWidth(SIZE);
        body.setFitHeight(SIZE);
        body.setPreserveRatio(true);

        cage.setFitWidth(BoardMetrics.CELL_WIDTH);
        cage.setFitHeight(BoardMetrics.CELL_HEIGHT);
        cage.setPreserveRatio(true);
        cage.setLayoutX((SIZE - BoardMetrics.CELL_WIDTH) / 2.0);
        cage.setLayoutY((SIZE - BoardMetrics.CELL_HEIGHT) / 2.0);
        cage.setMouseTransparent(true);
        cage.setVisible(false);

        view.setPrefSize(SIZE, SIZE);
        view.setMinSize(SIZE, SIZE);
        view.setMaxSize(SIZE, SIZE);
        view.resize(SIZE, SIZE);
        view.setPickOnBounds(false);
        view.getChildren().addAll(body, cage);
        view.setScaleX(zombie.getScale());
        view.setScaleY(zombie.getScale());

        // Controller part: the click goes to the board, the board decides what it means.
        view.setOnMouseClicked(event -> {
            if (board.tryUseCageOnZombie(model)) {
                event.consume();
            }
        });
    }

    @Override
    Node getNode() {
        return view;
    }

    @Override
    void update(double seconds) {
        Image picture = frames[Math.min(model.getAnimationFrame(), frames.length - 1)];
        if (body.getImage() != picture) {
            body.setImage(picture);
        }

        cage.setVisible(model.isTrapped());
        body.setEffect(model.isSlowed() ? frozenTint : null);

        double glow = model.getHealGlow();
        healGlow.setLevel(glow * 0.9);
        view.setEffect(glow > 0 ? healGlow : null);

        // Climbing out of the ground: the zombie starts lower, and the part below
        // the ground line is cut off (clip) until it is fully up.
        double rise = model.getRiseRemaining() * RISE_DEPTH;
        if (rise > 0) {
            groundClip.setHeight(SIZE - rise);
            view.setClip(groundClip);
        } else if (view.getClip() != null) {
            view.setClip(null);
        }

        view.setTranslateX(model.getX());
        view.setTranslateY(model.getY() - model.getLiftHeight() + rise);
    }

    private static ColorAdjust createFrozenTint() {
        ColorAdjust frozen = new ColorAdjust();
        frozen.setHue(1.0);
        frozen.setSaturation(0.25);
        frozen.setBrightness(0.12);
        return frozen;
    }
}
