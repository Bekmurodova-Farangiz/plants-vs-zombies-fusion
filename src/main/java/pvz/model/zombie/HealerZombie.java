package pvz.model.zombie;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.effect.Glow;
import javafx.scene.image.Image;
import javafx.util.Duration;

import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.util.ImageAssets;

/**
 * A support zombie: every 3 seconds it heals the zombies close to it
 * in the same lane (including itself).
 *
 * Like SummonZombie it counts board ticks inside updateStatusEffects(),
 * so pausing the game also pauses the healing automatically.
 *
 * Healing animation (5 pictures in assets/healer_zombie_animation):
 *   1 = walking, 2 = reaching out, 3 = green healing burst (the heal happens here),
 *   4 = the aura fades, 5 = back to walking.
 */
class HealerZombie extends Zombie {

    private static final int TICK_MILLIS = (int) Math.round(GameBoard.TICK_SECONDS * 1000);
    private static final int HEAL_EVERY_TICKS = 3_000 / TICK_MILLIS;
    private static final int HEAL_AMOUNT = 20;
    private static final double HEAL_RANGE = BoardMetrics.CELL_WIDTH * 2.0;

    private static final Image[] FRAMES = ImageAssets.loadAll(
            "/assets/healer_zombie_animation/healer_zombie_1.png",
            "/assets/healer_zombie_animation/healer_zombie_2.png",
            "/assets/healer_zombie_animation/healer_zombie_3.png",
            "/assets/healer_zombie_animation/healer_zombie_4.png",
            "/assets/healer_zombie_animation/healer_zombie_5.png"
    );
    // How many ticks (50 ms each) each picture of the heal animation stays on screen.
    private static final int[] FRAME_TICKS = {0, 3, 5, 4, 2};
    private static final int WALK_FRAME = 0;
    private static final int BURST_FRAME = 2;

    private GameBoard board;
    private int ticks;
    private boolean animating;
    private int animFrame;
    private int animTicksLeft;

    public HealerZombie(int row) {
        super(row);

        setHealth(140);
        setSpeed(0.7);
        setZombieImage(FRAMES[WALK_FRAME]);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    @Override
    public void specialAbility(GameBoard board) {
        this.board = board;
    }

    @Override
    public void updateStatusEffects() {
        super.updateStatusEffects();

        if (board == null || !isAlive()) {
            return;
        }

        if (animating) {
            continueAnimation();
        }

        ticks++;
        if (ticks >= HEAL_EVERY_TICKS) {
            ticks = 0;
            startAnimation(); // the heal itself happens when the burst picture appears
        }
    }

    @Override
    public int getScoreValue() {
        return 30;
    }

    private void startAnimation() {
        animating = true;
        showAnimFrame(1);
    }

    /** One tick of the heal animation: count down, then go to the next picture. */
    private void continueAnimation() {
        animTicksLeft--;
        if (animTicksLeft > 0) {
            return;
        }

        if (animFrame + 1 < FRAMES.length) {
            showAnimFrame(animFrame + 1);
        } else {
            animating = false;
            setZombieImage(FRAMES[WALK_FRAME]);
        }
    }

    private void showAnimFrame(int frame) {
        animFrame = frame;
        animTicksLeft = FRAME_TICKS[frame];
        setZombieImage(FRAMES[frame]);

        if (frame == BURST_FRAME) {
            healNeighbours();
        }
    }

    private void healNeighbours() {
        double myX = getView().getTranslateX();

        for (Zombie other : board.getZombiesSnapshot()) {
            boolean sameLane = other.getRow() == getRow();
            boolean closeEnough = Math.abs(other.getView().getTranslateX() - myX) <= HEAL_RANGE;

            if (sameLane && closeEnough && other.isAlive() && other.getHealth() < other.getMaxHealth()) {
                other.heal(HEAL_AMOUNT);
                flashGreen(other.getView());
            }
        }
    }

    /** A short green glow so the player can see who was healed. */
    private static void flashGreen(Node view) {
        Glow glow = new Glow(0.0);
        view.setEffect(glow);

        Timeline flash = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(glow.levelProperty(), 0.0)),
                new KeyFrame(Duration.millis(200), new KeyValue(glow.levelProperty(), 0.9)),
                new KeyFrame(Duration.millis(600), new KeyValue(glow.levelProperty(), 0.0))
        );
        flash.setOnFinished(e -> view.setEffect(null));
        flash.play();
    }
}
