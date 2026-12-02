package pvz.model.zombie;

import javafx.scene.image.Image;

import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.model.plant.Plant;
import pvz.util.ImageAssets;

/**
 * A zombie on spring stilts: the FIRST plant it touches, it jumps over
 * instead of eating it. After the jump it is tired and walks slower.
 *
 * Jump animation (4 pictures in assets/jumper_zombie_animation):
 *   1 = walking, 2 = crouching to jump, 3 = in the air, 4 = landing.
 *
 * Polymorphism: GameBoard only calls zombie.onPlantContact(plant) and
 * zombie.updateStatusEffects(); this class gives them a new meaning.
 * GameBoard was not changed for this zombie (Open/Closed Principle).
 */
class JumperZombie extends Zombie {

    private static final double RUN_SPEED = 1.8;
    private static final double WALK_SPEED_AFTER_JUMP = 0.9;
    // The jump is done in small steps, one per board tick (50 ms): 12 ticks = 0.6 s.
    private static final int JUMP_TICKS = 12;
    // Far enough to land completely behind the plant (zombie width + plant width).
    private static final double JUMP_DISTANCE = BoardMetrics.CELL_WIDTH * 1.75;
    private static final double JUMP_HEIGHT = 70;
    // Which picture to show during the 12 jump ticks.
    private static final int CROUCH_UNTIL_TICK = 3;
    private static final int AIR_UNTIL_TICK = 9;

    private static final Image[] FRAMES = ImageAssets.loadAll(
            "/assets/jumper_zombie_animation/jumper_zombie_1.png",
            "/assets/jumper_zombie_animation/jumper_zombie_2.png",
            "/assets/jumper_zombie_animation/jumper_zombie_3.png",
            "/assets/jumper_zombie_animation/jumper_zombie_4.png"
    );
    private static final int WALK_FRAME = 0;
    private static final int CROUCH_FRAME = 1;
    private static final int AIR_FRAME = 2;
    private static final int LAND_FRAME = 3;

    private boolean hasJumped;
    private Plant jumpedOverPlant;
    private boolean jumping;
    private int jumpTick;
    private double groundY;

    public JumperZombie(int row) {
        super(row);

        setHealth(120);
        setSpeed(RUN_SPEED);
        setZombieImage(FRAMES[WALK_FRAME]);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    @Override
    public void move() {
        // While in the air the jump animation controls the position, not normal walking.
        if (!jumping) {
            super.move();
        }
    }

    @Override
    public boolean onPlantContact(Plant plant) {
        // In the air, or still touching the plant it jumped over: it cannot bite and is not blocked.
        if (jumping || plant == jumpedOverPlant) {
            return false;
        }

        if (!hasJumped) {
            jumpedOverPlant = plant;
            startJump();
            return false;
        }

        return super.onPlantContact(plant); // after the jump it eats like a normal zombie
    }

    @Override
    public void updateStatusEffects() {
        super.updateStatusEffects();

        if (jumping && !isTrapped()) {
            continueJump();
        }
    }

    @Override
    public void specialAbility(GameBoard board) {
        // The jump happens on plant contact, not on spawn.
    }

    @Override
    public int getScoreValue() {
        return 20;
    }

    public boolean hasJumped() {
        return hasJumped;
    }

    private void startJump() {
        hasJumped = true;
        jumping = true;
        jumpTick = 0;
        groundY = getView().getTranslateY();
        setZombieImage(FRAMES[CROUCH_FRAME]);
    }

    private void continueJump() {
        jumpTick++;

        // Pick the picture for this moment of the jump.
        if (jumpTick <= CROUCH_UNTIL_TICK) {
            setZombieImage(FRAMES[CROUCH_FRAME]);
        } else if (jumpTick <= AIR_UNTIL_TICK) {
            setZombieImage(FRAMES[AIR_FRAME]);
        } else {
            setZombieImage(FRAMES[LAND_FRAME]);
        }

        // Move forward (left) a little every tick.
        getView().setTranslateX(getView().getTranslateX() - JUMP_DISTANCE / JUMP_TICKS);

        // Height follows a curve: 0 at the start, highest in the middle, 0 at the end.
        double progress = (double) jumpTick / JUMP_TICKS;
        double height = Math.sin(progress * Math.PI) * JUMP_HEIGHT;
        getView().setTranslateY(groundY - height);

        if (jumpTick >= JUMP_TICKS) {
            jumping = false;
            getView().setTranslateY(groundY);
            setSpeed(WALK_SPEED_AFTER_JUMP);
            setZombieImage(FRAMES[WALK_FRAME]);
        }
    }
}
