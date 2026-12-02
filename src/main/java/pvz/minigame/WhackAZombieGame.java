package pvz.minigame;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.ImageCursor;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import pvz.audio.SoundEffect;
import pvz.level.LevelType;
import pvz.level.Levels;
import pvz.util.ImageAssets;

/**
 * Mini game: Whack-a-Zombie.
 *
 * Zombies pop out of 12 holes in the lawn. Click (whack) them before they hide again.
 *  - Normal zombie: 1 hit, 10 points
 *  - Fast zombie:   1 hit, 20 points, but hides quickly
 *  - Fat zombie:    3 hits, 30 points
 *  - Sunflower:     DON'T hit it! -15 points
 * A zombie that hides again without being whacked costs one life.
 * The round ends after 60 seconds or when all 5 lives are gone. It gets faster over time.
 *
 * Everything runs on ONE Timeline that ticks every 50 ms (like the main game loop),
 * so stop() only has to stop that one timeline.
 */
public class WhackAZombieGame extends MiniGame {

    private static final int ROWS = 3;
    private static final int COLUMNS = 4;
    private static final int TICK_MILLIS = 50;
    private static final int GAME_SECONDS = 60;
    private static final int START_LIVES = 5;
    private static final int SUNFLOWER_PENALTY = 15;

    // Difficulty goes from "start" to "end" values during the round.
    private static final double START_SPAWN_SECONDS = 1.1;
    private static final double END_SPAWN_SECONDS = 0.45;
    private static final double START_UP_SECONDS = 1.7;
    private static final double END_UP_SECONDS = 0.85;

    private static final double HOLE_WIDTH = 220;
    private static final double HOLE_HEIGHT = 210;
    private static final double TARGET_SIZE = 185;
    private static final double GROUND_LINE = 175;

    /** What can pop out of a hole. Each kind has its own picture, hits, points and speed. */
    private enum Target {
        NORMAL("/assets/zombie.png", 1, 10, 1.0, 50),
        FAST("/assets/fast_zombie.png", 1, 20, 0.6, 20),
        FAT("/assets/fat_zombie.png", 3, 30, 1.6, 15),
        SUNFLOWER("/assets/sunflower.png", 1, 0, 1.0, 15);

        private final String imagePath;
        private final int hitsNeeded;
        private final int points;
        private final double upTimeFactor;
        private final int weight; // how often it appears (bigger = more often)

        Target(String imagePath, int hitsNeeded, int points, double upTimeFactor, int weight) {
            this.imagePath = imagePath;
            this.hitsNeeded = hitsNeeded;
            this.points = points;
            this.upTimeFactor = upTimeFactor;
            this.weight = weight;
        }

        boolean isZombie() {
            return this != SUNFLOWER;
        }

        static Target random() {
            int total = 0;
            for (Target target : values()) {
                total += target.weight;
            }
            int roll = ThreadLocalRandom.current().nextInt(total);
            for (Target target : values()) {
                roll -= target.weight;
                if (roll < 0) {
                    return target;
                }
            }
            return NORMAL;
        }
    }

    private final List<Hole> holes = new ArrayList<>();
    private Timeline loop;
    private Label scoreLabel;
    private Label timeLabel;
    private Label livesLabel;
    private int score;
    private int lives;
    private int elapsedTicks;
    private int ticksUntilSpawn;
    private boolean running;

    public WhackAZombieGame() {
        super("whack_a_zombie", "Whack-a-Zombie",
                "Zombies pop out of the ground - whack them with your hammer before they hide! "
                        + "Don't hit the sunflowers. 60 seconds, 5 lives.",
                40, "/assets/hammer.png");
    }

    // ---------- Template method steps ----------

    @Override
    protected Pane buildScreen() {
        Pane root = new Pane();
        root.setPrefSize(1600, 900);

        ImageView background = new ImageView(ImageAssets.load(Levels.create(LevelType.DAY).getBackgroundPath()));
        background.setFitWidth(1600);
        background.setFitHeight(900);
        root.getChildren().add(background);

        holes.clear();
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                Hole hole = new Hole();
                hole.view.setLayoutX(250 + col * 290);
                hole.view.setLayoutY(170 + row * 225);
                holes.add(hole);
                root.getChildren().add(hole.view);
            }
        }

        scoreLabel = createInfoLabel();
        timeLabel = createInfoLabel();
        livesLabel = createInfoLabel();
        livesLabel.setStyle(livesLabel.getStyle() + "-fx-text-fill: #ff7a7a;");

        // Top bar and end screen come from the MiniGame parent class (reuse).
        root.getChildren().addAll(createTopBar(scoreLabel, timeLabel, livesLabel), createEndOverlay());

        // The mouse pointer becomes the hammer. The "hot spot" (the exact click point) is the
        // middle of the hammer head. While the mouse button is down we show the swung hammer.
        ImageCursor hammer = new ImageCursor(ImageAssets.load("/assets/hammer.png"), 76, 48);
        ImageCursor hammerHit = new ImageCursor(ImageAssets.load("/assets/hammer_hit.png"), 102, 88);
        root.setCursor(hammer);
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> root.setCursor(hammerHit));
        root.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> root.setCursor(hammer));
        return root;
    }

    @Override
    protected void startGame() {
        score = 0;
        lives = START_LIVES;
        elapsedTicks = 0;
        ticksUntilSpawn = secondsToTicks(1.0);
        running = true;
        hideEndScreen();
        for (Hole hole : holes) {
            hole.reset();
        }
        updateLabels();

        stopLoop();
        loop = new Timeline(new KeyFrame(Duration.millis(TICK_MILLIS), e -> tick()));
        loop.setCycleCount(Timeline.INDEFINITE);
        loop.play();
    }

    @Override
    public void stop() {
        running = false;
        stopLoop();
    }

    // ---------- game loop ----------

    private void tick() {
        if (!running) {
            return;
        }

        elapsedTicks++;

        ticksUntilSpawn--;
        if (ticksUntilSpawn <= 0) {
            spawnTarget();
            ticksUntilSpawn = secondsToTicks(lerp(START_SPAWN_SECONDS, END_SPAWN_SECONDS));
        }

        for (Hole hole : holes) {
            hole.tick();
        }

        updateLabels();

        if (elapsedTicks >= secondsToTicks(GAME_SECONDS)) {
            endRound("Time's up!");
        } else if (lives <= 0) {
            endRound("The zombies got away!");
        }
    }

    private void spawnTarget() {
        List<Hole> empty = new ArrayList<>();
        for (Hole hole : holes) {
            if (hole.isEmpty()) {
                empty.add(hole);
            }
        }
        if (empty.isEmpty()) {
            return;
        }

        Hole hole = empty.get(ThreadLocalRandom.current().nextInt(empty.size()));
        Target target = Target.random();
        hole.popUp(target, secondsToTicks(lerp(START_UP_SECONDS, END_UP_SECONDS) * target.upTimeFactor));
    }

    private void endRound(String title) {
        running = false;
        stopLoop();
        for (Hole hole : holes) {
            hole.hideNow();
        }

        showEndScreen(title, score); // inherited from MiniGame
    }

    // ---------- a hole in the lawn (inner class: it uses the game's score and lives) ----------

    private final class Hole {
        private final Pane view = new Pane();
        private final ImageView targetView = new ImageView();
        private final Pane clipPane = new Pane(targetView);
        private Target target;
        private int hitsLeft;
        private int ticksLeft;
        private boolean up;
        private boolean leaving;

        Hole() {
            view.setPrefSize(HOLE_WIDTH, HOLE_HEIGHT);

            Ellipse hole = new Ellipse(HOLE_WIDTH / 2, GROUND_LINE, 85, 26);
            hole.setFill(Color.web("#2b1a0c"));
            hole.setStroke(Color.web("#6b4a24"));
            hole.setStrokeWidth(6);

            targetView.setFitWidth(TARGET_SIZE);
            targetView.setFitHeight(TARGET_SIZE);
            targetView.setPreserveRatio(true);
            targetView.setLayoutX((HOLE_WIDTH - TARGET_SIZE) / 2);
            targetView.setLayoutY(GROUND_LINE - TARGET_SIZE + 10);
            targetView.setTranslateY(TARGET_SIZE);

            // The clip hides everything below the ground line, so the zombie looks like it comes out of the hole.
            clipPane.setPrefSize(HOLE_WIDTH, GROUND_LINE + 4);
            clipPane.setClip(new Rectangle(HOLE_WIDTH, GROUND_LINE + 4));

            Ellipse frontRim = new Ellipse(HOLE_WIDTH / 2, GROUND_LINE + 6, 88, 14);
            frontRim.setFill(Color.web("#7a5428"));
            frontRim.setMouseTransparent(true);

            view.getChildren().addAll(hole, clipPane, frontRim);
            view.setOnMousePressed(e -> whack());
        }

        boolean isEmpty() {
            return !up && !leaving;
        }

        void reset() {
            hideNow();
        }

        void popUp(Target newTarget, int upTicks) {
            target = newTarget;
            hitsLeft = newTarget.hitsNeeded;
            ticksLeft = upTicks;
            up = true;
            leaving = false;
            targetView.setImage(ImageAssets.load(newTarget.imagePath));
            targetView.setEffect(null);
            slide(0, 140);
        }

        void tick() {
            if (!up || leaving) {
                return;
            }

            ticksLeft--;
            if (ticksLeft <= 0) {
                if (target.isZombie()) {
                    lives--; // it escaped
                    context.play(SoundEffect.OOPS);
                }
                goDown();
            }
        }

        void whack() {
            if (!running || !up || leaving) {
                return;
            }

            if (!target.isZombie()) {
                score = Math.max(0, score - SUNFLOWER_PENALTY);
                context.play(SoundEffect.OOPS);
                floatText("-" + SUNFLOWER_PENALTY, "#ff5050");
                goDown();
                return;
            }

            hitsLeft--;
            context.play(SoundEffect.WHACK);
            squash();

            if (hitsLeft <= 0) {
                score += target.points;
                floatText("+" + target.points, "#fff36b");
                goDown();
            }
        }

        void goDown() {
            leaving = true;
            slide(TARGET_SIZE, 160).setOnFinished(e -> {
                up = false;
                leaving = false;
            });
        }

        void hideNow() {
            up = false;
            leaving = false;
            targetView.setTranslateY(TARGET_SIZE);
        }

        private TranslateTransition slide(double toY, double millis) {
            TranslateTransition move = new TranslateTransition(Duration.millis(millis), targetView);
            move.setToY(toY);
            move.play();
            return move;
        }

        /** A quick squash so the player feels the hit. */
        private void squash() {
            ScaleTransition squash = new ScaleTransition(Duration.millis(70), targetView);
            squash.setFromY(1.0);
            squash.setToY(0.8);
            squash.setAutoReverse(true);
            squash.setCycleCount(2);
            squash.play();
        }

        /** "+10" / "-15" text that floats up and fades out. */
        private void floatText(String text, String color) {
            Label label = new Label(text);
            label.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: " + color + ";"
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.9), 6, 0.5, 0, 2);");
            label.setLayoutX(HOLE_WIDTH / 2 - 30);
            label.setLayoutY(20);
            label.setMouseTransparent(true);
            view.getChildren().add(label);

            TranslateTransition rise = new TranslateTransition(Duration.millis(700), label);
            rise.setByY(-60);
            FadeTransition fade = new FadeTransition(Duration.millis(700), label);
            fade.setToValue(0);
            ParallelTransition both = new ParallelTransition(rise, fade);
            both.setOnFinished(e -> view.getChildren().remove(label));
            both.play();
        }
    }

    // ---------- UI helpers ----------

    private void updateLabels() {
        int secondsLeft = Math.max(0, GAME_SECONDS - elapsedTicks * TICK_MILLIS / 1000);
        scoreLabel.setText("Score: " + score);
        timeLabel.setText("Time: " + secondsLeft);
        livesLabel.setText("Lives: " + "♥".repeat(Math.max(0, lives)));
    }

    /** Moves from the start value to the end value as the round goes on (0 s -> 60 s). */
    private double lerp(double startValue, double endValue) {
        double progress = Math.min(1.0, (double) elapsedTicks / secondsToTicks(GAME_SECONDS));
        return startValue + (endValue - startValue) * progress;
    }

    private static int secondsToTicks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * 1000 / TICK_MILLIS));
    }

    private void stopLoop() {
        if (loop != null) {
            loop.stop();
            loop = null;
        }
    }
}
