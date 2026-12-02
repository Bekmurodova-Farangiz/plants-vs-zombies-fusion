package pvz.minigame;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.scene.CacheHint;
import javafx.scene.control.Label;
import javafx.scene.effect.Glow;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

import pvz.audio.SoundEffect;
import pvz.level.LevelType;
import pvz.level.Levels;
import pvz.util.ImageAssets;

/**
 * Mini game: Sun Catcher.
 *
 * Suns fall from the sky - move the basket (mouse or arrow keys / A-D) to catch them.
 *  - Sun:          +10 points
 *  - Golden sun:   +30 points (bigger, glowing, rarer)
 *  - Zombie head:  AVOID it! Catching one costs a life.
 * A round lasts 60 seconds or until 3 lives are gone. Things fall faster and more often over time.
 *
 * Unlike Whack-a-Zombie (a Timeline that ticks every 50 ms), this game uses an AnimationTimer:
 * it runs once per screen frame and gets the real time, so the speed is in pixels per SECOND
 * (the same on a fast or slow computer).
 *
 * Smooth movement (why it is written this way):
 *  - Positions are kept in double fields and shown with setTranslateX/Y. Changing translate
 *    does NOT make JavaFX re-do the layout of the screen; changing layoutX/Y did, on every
 *    frame, for every falling thing - that caused the stutter.
 *  - Moving nodes are "unmanaged" (setManaged(false)) and cached as bitmaps (CacheHint.SPEED),
 *    so the graphics card just moves a picture each frame.
 *  - The frame time is smoothed (moving average): the timestamps JavaFX gives us jitter a bit
 *    from frame to frame, and using them raw makes things jump forward and back.
 *  - Labels are only changed when their text really changes.
 */
public class SunCatcherGame extends MiniGame {

    private static final double WIDTH = 1600;
    private static final double HEIGHT = 900;
    private static final double GAME_SECONDS = 60;
    private static final int START_LIVES = 3;

    private static final double BASKET_WIDTH = 230;
    private static final double BASKET_HEIGHT = 220;
    private static final double BASKET_Y = HEIGHT - BASKET_HEIGHT - 15;
    private static final double BASKET_KEY_SPEED = 900; // pixels per second with the arrow keys
    // The opening of the basket (part of the picture where things can fall in), as fractions.
    private static final double MOUTH_LEFT = 0.12;
    private static final double MOUTH_RIGHT = 0.88;
    private static final double MOUTH_TOP = 0.38;

    private static final double START_FALL_SPEED = 230;
    private static final double END_FALL_SPEED = 560;
    private static final double START_SPAWN_SECONDS = 0.85;
    private static final double END_SPAWN_SECONDS = 0.35;

    /** What can fall from the sky. */
    private enum Item {
        SUN("/assets/falling_sun.png", 80, 10, 60),
        GOLDEN_SUN("/assets/falling_sun.png", 115, 30, 10),
        ZOMBIE_HEAD("/assets/zombie_head.png", 95, 0, 30);

        private final String imagePath;
        private final double size;
        private final int points;
        private final int weight;

        Item(String imagePath, double size, int points, int weight) {
            this.imagePath = imagePath;
            this.size = size;
            this.points = points;
            this.weight = weight;
        }

        boolean isDangerous() {
            return this == ZOMBIE_HEAD;
        }

        static Item random() {
            int total = 0;
            for (Item item : values()) {
                total += item.weight;
            }
            int roll = ThreadLocalRandom.current().nextInt(total);
            for (Item item : values()) {
                roll -= item.weight;
                if (roll < 0) {
                    return item;
                }
            }
            return SUN;
        }
    }

    /** One falling object on the screen. */
    private static final class Falling {
        private final Item item;
        private final ImageView view;
        private final double spin; // degrees per second (zombie heads tumble)
        private final double x;
        private double y;

        Falling(Item item, ImageView view, double spin, double x, double y) {
            this.item = item;
            this.view = view;
            this.spin = spin;
            this.x = x;
            this.y = y;
        }
    }

    private static final double FRAME_TIME_SMOOTHING = 0.15; // 0..1, smaller = smoother
    private static final double NORMAL_FRAME_SECONDS = 1.0 / 60.0;

    private final List<Falling> falling = new ArrayList<>();
    private Pane root;
    private Pane playLayer;
    private ImageView basket;
    private Label scoreLabel;
    private Label timeLabel;
    private Label livesLabel;
    private AnimationTimer timer;
    private long lastFrameNanos;
    private double smoothDt = NORMAL_FRAME_SECONDS;
    private double basketX;
    private String lastScoreText = "";
    private String lastTimeText = "";
    private String lastLivesText = "";
    private double elapsedSeconds;
    private double secondsUntilSpawn;
    private int score;
    private int lives;
    private boolean leftDown;
    private boolean rightDown;
    private boolean running;

    public SunCatcherGame() {
        super("sun_catcher", "Sun Catcher",
                "Suns fall from the sky - catch them in your basket! Golden suns are worth more. "
                        + "Dodge the falling zombie heads. 60 seconds, 3 lives.",
                50, "/assets/basket.png");
    }

    // ---------- Template method steps ----------

    @Override
    protected Pane buildScreen() {
        root = new Pane();
        root.setPrefSize(WIDTH, HEIGHT);
        // Things start above the screen; the clip hides them until they enter the game area.
        root.setClip(new javafx.scene.shape.Rectangle(WIDTH, HEIGHT));

        ImageView background = new ImageView(ImageAssets.load(Levels.create(LevelType.DAY).getBackgroundPath()));
        background.setFitWidth(WIDTH);
        background.setFitHeight(HEIGHT);

        playLayer = new Pane();
        playLayer.setPrefSize(WIDTH, HEIGHT);

        basket = new ImageView(ImageAssets.load("/assets/basket.png"));
        basket.setFitWidth(BASKET_WIDTH);
        basket.setFitHeight(BASKET_HEIGHT);
        basket.setPreserveRatio(true);
        basket.setManaged(false);
        basket.setTranslateY(BASKET_Y);
        basket.setMouseTransparent(true);
        basket.setCache(true);
        basket.setCacheHint(CacheHint.SPEED);

        scoreLabel = createInfoLabel();
        timeLabel = createInfoLabel();
        livesLabel = createInfoLabel();
        livesLabel.setStyle(livesLabel.getStyle() + "-fx-text-fill: #ff7a7a;");

        // Basket in front of the falling things, so a caught sun looks like it drops INTO it.
        root.getChildren().addAll(background, playLayer, basket,
                createTopBar(scoreLabel, timeLabel, livesLabel), createEndOverlay());

        // Mouse: the basket follows the pointer.
        root.setOnMouseMoved(e -> moveBasketTo(e.getX() - BASKET_WIDTH / 2));
        root.setOnMouseDragged(e -> moveBasketTo(e.getX() - BASKET_WIDTH / 2));

        // Keyboard: arrow keys or A / D.
        root.setFocusTraversable(true);
        root.setOnKeyPressed(e -> setKey(e.getCode(), true));
        root.setOnKeyReleased(e -> setKey(e.getCode(), false));
        return root;
    }

    @Override
    protected void startGame() {
        for (Falling f : falling) {
            playLayer.getChildren().remove(f.view);
        }
        falling.clear();
        score = 0;
        lives = START_LIVES;
        elapsedSeconds = 0;
        secondsUntilSpawn = 0.5;
        leftDown = false;
        rightDown = false;
        running = true;
        moveBasketTo((WIDTH - BASKET_WIDTH) / 2);
        hideEndScreen();
        lastScoreText = "";
        lastTimeText = "";
        lastLivesText = "";
        updateLabels();

        stopTimer();
        lastFrameNanos = 0;
        smoothDt = NORMAL_FRAME_SECONDS;
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameNanos == 0) {
                    lastFrameNanos = now;
                    return;
                }
                // Seconds since the last frame (capped, so a frozen frame does not teleport things),
                // then smoothed so small timing jitter does not make the movement shake.
                double rawDt = Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
                lastFrameNanos = now;
                smoothDt += (rawDt - smoothDt) * FRAME_TIME_SMOOTHING;
                update(smoothDt);
            }
        };
        timer.start();

        // Ask for keyboard focus once the screen is shown.
        Platform.runLater(root::requestFocus);
    }

    @Override
    public void stop() {
        running = false;
        stopTimer();
    }

    // ---------- game loop ----------

    private void update(double dt) {
        if (!running) {
            return;
        }

        elapsedSeconds += dt;

        if (leftDown) {
            moveBasketTo(basketX - BASKET_KEY_SPEED * dt);
        }
        if (rightDown) {
            moveBasketTo(basketX + BASKET_KEY_SPEED * dt);
        }

        secondsUntilSpawn -= dt;
        if (secondsUntilSpawn <= 0) {
            spawn();
            secondsUntilSpawn = lerp(START_SPAWN_SECONDS, END_SPAWN_SECONDS);
        }

        double fallSpeed = lerp(START_FALL_SPEED, END_FALL_SPEED);
        // Iterator: we remove items from the list while looping over it.
        Iterator<Falling> iterator = falling.iterator();
        while (iterator.hasNext()) {
            Falling f = iterator.next();
            double speed = f.item == Item.GOLDEN_SUN ? fallSpeed * 1.15 : fallSpeed;
            f.y += speed * dt;
            f.view.setTranslateY(f.y);
            if (f.spin != 0) {
                f.view.setRotate(f.view.getRotate() + f.spin * dt);
            }

            if (isCaught(f)) {
                iterator.remove();
                playLayer.getChildren().remove(f.view);
                onCaught(f);
            } else if (f.y > HEIGHT) {
                iterator.remove(); // fell on the ground: missed (no penalty)
                playLayer.getChildren().remove(f.view);
            }
        }

        updateLabels();

        if (elapsedSeconds >= GAME_SECONDS) {
            endRound("Time's up!");
        } else if (lives <= 0) {
            endRound("Ouch! Too many zombie heads!");
        }
    }

    private void spawn() {
        Item item = Item.random();
        ImageView view = new ImageView(ImageAssets.load(item.imagePath));
        view.setFitWidth(item.size);
        view.setFitHeight(item.size);
        view.setPreserveRatio(true);
        view.setMouseTransparent(true);
        view.setManaged(false);
        view.setCache(true);
        view.setCacheHint(item.isDangerous() ? CacheHint.ROTATE : CacheHint.SPEED);
        double x = ThreadLocalRandom.current().nextDouble(40, WIDTH - 40 - item.size);
        double y = -item.size;
        view.setTranslateX(x);
        view.setTranslateY(y);
        if (item == Item.GOLDEN_SUN) {
            view.setEffect(new Glow(0.8));
        }

        // Only zombie heads tumble. Suns fall straight without turning: their rays are not
        // perfectly round, so spinning made them look like they were wobbling up and down.
        double spin = item.isDangerous() ? ThreadLocalRandom.current().nextDouble(-160, 160) : 0;
        falling.add(new Falling(item, view, spin, x, y));
        playLayer.getChildren().add(view);
    }

    /** Caught = the CENTRE of the item is inside the opening of the basket. */
    private boolean isCaught(Falling f) {
        double centerX = f.x + f.item.size / 2;
        double centerY = f.y + f.item.size / 2;

        double mouthLeft = basketX + BASKET_WIDTH * MOUTH_LEFT;
        double mouthRight = basketX + BASKET_WIDTH * MOUTH_RIGHT;
        double mouthTop = BASKET_Y + BASKET_HEIGHT * MOUTH_TOP;

        return centerX >= mouthLeft && centerX <= mouthRight
                && centerY >= mouthTop && centerY <= mouthTop + 60;
    }

    private void onCaught(Falling f) {
        if (f.item.isDangerous()) {
            lives--;
            context.play(SoundEffect.OOPS);
            floatText("-1 ♥", "#ff5050");
        } else {
            score += f.item.points;
            context.play(SoundEffect.COIN);
            floatText("+" + f.item.points, "#fff36b");
        }
    }

    private void endRound(String title) {
        running = false;
        stopTimer();
        showEndScreen(title, score); // inherited from MiniGame
    }

    // ---------- helpers ----------

    private void moveBasketTo(double x) {
        basketX = Math.max(0, Math.min(WIDTH - BASKET_WIDTH, x));
        basket.setTranslateX(basketX);
    }

    private void setKey(KeyCode code, boolean down) {
        if (code == KeyCode.LEFT || code == KeyCode.A) {
            leftDown = down;
        } else if (code == KeyCode.RIGHT || code == KeyCode.D) {
            rightDown = down;
        }
    }

    /** "+10" text above the basket that floats up and fades out. */
    private void floatText(String text, String color) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: " + color + ";"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.9), 6, 0.5, 0, 2);");
        label.setLayoutX(basketX + BASKET_WIDTH / 2 - 30);
        label.setLayoutY(BASKET_Y - 30);
        label.setMouseTransparent(true);
        root.getChildren().add(label);

        TranslateTransition rise = new TranslateTransition(Duration.millis(700), label);
        rise.setByY(-70);
        FadeTransition fade = new FadeTransition(Duration.millis(700), label);
        fade.setToValue(0);
        ParallelTransition both = new ParallelTransition(rise, fade);
        both.setOnFinished(e -> root.getChildren().remove(label));
        both.play();
    }

    private void updateLabels() {
        int secondsLeft = (int) Math.max(0, Math.ceil(GAME_SECONDS - elapsedSeconds));
        String scoreText = "Score: " + score;
        String timeText = "Time: " + secondsLeft;
        String livesText = "Lives: " + "♥".repeat(Math.max(0, lives));

        // Only touch a label when its text changed (a new text makes JavaFX re-layout the top bar).
        if (!scoreText.equals(lastScoreText)) {
            scoreLabel.setText(scoreText);
            lastScoreText = scoreText;
        }
        if (!timeText.equals(lastTimeText)) {
            timeLabel.setText(timeText);
            lastTimeText = timeText;
        }
        if (!livesText.equals(lastLivesText)) {
            livesLabel.setText(livesText);
            lastLivesText = livesText;
        }
    }

    /** Moves from the start value to the end value as the round goes on. */
    private double lerp(double startValue, double endValue) {
        double progress = Math.min(1.0, elapsedSeconds / GAME_SECONDS);
        return startValue + (endValue - startValue) * progress;
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }
}
