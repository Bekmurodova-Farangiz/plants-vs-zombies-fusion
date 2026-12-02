package pvz.model.plant;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import pvz.model.game.BlastArea;
import pvz.model.game.BoardMetrics;
import pvz.model.game.GameBoard;
import pvz.util.ImageAssets;

class BombPlant extends Plant {

    private static final String IDLE_IMAGE_PATH = "/assets/bombplant.png";
    private static final Image EXPLOSION_SPRITE_SHEET = ImageAssets.load("/assets/frams.png");
    private static final double FUSE_SECONDS = 2.0;
    private static final double EXPLOSION_FRAME_SECONDS = 0.1;
    private static final int EXPLOSION_FRAME_COUNT = 3;
    // Balance: a rare emergency tool. 150 damage kills normal / fast / jumper zombies,
    // but Fat, Tank and Healer zombies survive. Area = its own cell + 1 cell around it (3x3).
    private static final int BLAST_DAMAGE = 150;
    private static final BlastArea BLAST_AREA = BlastArea.square(1);
    private static final double EXPLOSION_VISUAL_SCALE = 1.1;

    private final double frameWidth = EXPLOSION_SPRITE_SHEET.getWidth() / EXPLOSION_FRAME_COUNT;
    private final double frameHeight = EXPLOSION_SPRITE_SHEET.getHeight();

    // Both the fuse and the explosion pictures are counted in game time (update),
    // so pausing the game also freezes the bomb.
    private double fuseSecondsLeft = FUSE_SECONDS;
    private double secondsOnFrame;
    private boolean exploding;
    private boolean detonated;
    private int currentExplosionFrame;

    public BombPlant(int row, int col) {
        super(row, col);

        setPlantImage(IDLE_IMAGE_PATH);
        setShootingInterval(0);
        setCooldown(PlantType.BOMB_PLANT.getCooldown());
        setWaterCost(0);
    }

    @Override
    public boolean blocksZombies() {
        return !isInfected() && !exploding;
    }

    @Override
    public double getVisualFitWidth() {
        if (!exploding) {
            return super.getVisualFitWidth();
        }

        return getExplosionWidth();
    }

    @Override
    public double getVisualFitHeight() {
        if (!exploding) {
            return super.getVisualFitHeight();
        }

        return getExplosionHeight();
    }

    @Override
    public double getVisualOffsetX() {
        if (!exploding) {
            return super.getVisualOffsetX();
        }

        return getExplosionOffsetX();
    }

    @Override
    public double getVisualOffsetY() {
        if (!exploding) {
            return super.getVisualOffsetY();
        }

        return getExplosionOffsetY();
    }

    @Override
    public boolean shouldPreserveAspectRatio() {
        return !exploding;
    }

    /** Every game step: burn the fuse, then show the explosion pictures, then leave the board. */
    @Override
    protected void onUpdate(GameBoard board, double seconds) {
        if (!detonated) {
            fuseSecondsLeft -= seconds;
            if (fuseSecondsLeft <= 1e-9) {
                beginExplosion(board);
            }
            return;
        }

        if (exploding) {
            secondsOnFrame += seconds;
            if (secondsOnFrame >= EXPLOSION_FRAME_SECONDS - 1e-9) {
                secondsOnFrame -= EXPLOSION_FRAME_SECONDS;
                advanceExplosionFrame(board);
            }
        }
    }

    @Override
    public void onRemoved() {
        exploding = false;
    }

    @Override
    public void act(GameBoard board) {
        // Bomb plants do not shoot: they explode in update(...) after the fuse.
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Nothing to start: the fuse is counted down in update(...).
    }

    @Override
    protected void onInfected() {
        exploding = false;
        detonated = true;
        getView().setViewport(null);
        setPlantImage(IDLE_IMAGE_PATH);
        configureView();
    }

    private void beginExplosion(GameBoard board) {
        if (detonated || isDead() || isInfected()) {
            return;
        }

        detonated = true;
        exploding = true;
        currentExplosionFrame = 0;
        secondsOnFrame = 0;

        ImageView view = getView();
        view.setImage(EXPLOSION_SPRITE_SHEET);
        configureView();
        view.setViewport(createFrameViewport(currentExplosionFrame));

        board.damageZombiesInArea(getRow(), getCol(), getBlastArea(), BLAST_DAMAGE);
    }

    public BlastArea getBlastArea() {
        return BLAST_AREA;
    }

    public double getExplosionWidth() {
        return getBlastArea().getColumnSpan() * BoardMetrics.CELL_WIDTH * EXPLOSION_VISUAL_SCALE;
    }

    public double getExplosionHeight() {
        return getBlastArea().getRowSpan() * BoardMetrics.CELL_HEIGHT * EXPLOSION_VISUAL_SCALE;
    }

    public double getExplosionOffsetX() {
        return 0;
    }

    public double getExplosionOffsetY() {
        return 0;
    }

    private void advanceExplosionFrame(GameBoard board) {
        currentExplosionFrame++;

        if (currentExplosionFrame >= EXPLOSION_FRAME_COUNT) {
            exploding = false;
            board.removePlant(this);
            return;
        }

        getView().setViewport(createFrameViewport(currentExplosionFrame));
    }

    private Rectangle2D createFrameViewport(int frameIndex) {
        return new Rectangle2D(frameIndex * frameWidth, 0, frameWidth, frameHeight);
    }
}
