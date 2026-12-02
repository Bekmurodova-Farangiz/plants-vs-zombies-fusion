package pvz.minigame;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import pvz.audio.SoundEffect;
import pvz.shop.Purchasable;
import pvz.ui.MenuPage;

/**
 * Base class of every mini game. A mini game is a Purchasable (it is sold in the shop),
 * and it also knows how to build and run its own screen.
 *
 * Template Method pattern: launch() is FINAL and always does the same steps in the
 * same order; each subclass only fills in the steps that are different:
 *   1. buildScreen()  - create the mini game's own JavaFX screen
 *   2. startGame()    - start its timers
 * and stop() is called when the player leaves.
 *
 * It also gives every mini game the same top bar and the same end screen
 * (protected helper methods = code reuse through inheritance).
 */
public abstract class MiniGame implements Purchasable {

    private final String id;
    private final String name;
    private final String description;
    private final int price;
    private final String iconPath;
    protected MiniGameContext context;
    private VBox endOverlay;
    private Label endTitle;
    private Label endDetails;

    protected MiniGame(String id, String name, String description, int price, String iconPath) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Mini game id must not be blank.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Mini game price must not be negative.");
        }
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.iconPath = iconPath;
    }

    /** Template method: the fixed recipe for starting any mini game. */
    public final Pane launch(MiniGameContext context) {
        if (context == null) {
            throw new IllegalArgumentException("Mini game context must not be null.");
        }
        this.context = context;
        Pane screen = buildScreen();
        startGame();
        return screen;
    }

    protected abstract Pane buildScreen();

    protected abstract void startGame();

    /** Stops all timers. Must be safe to call more than once. */
    public abstract void stop();

    /** How many coins a score is worth. Subclasses may override it. */
    public int coinsForScore(int score) {
        return Math.max(0, score) / 10;
    }

    /** Key under which the best score of this mini game is saved. */
    public final String getBestScoreKey() {
        return "minigame." + id;
    }

    @Override
    public final String getId() {
        return id;
    }

    @Override
    public final String getName() {
        return name;
    }

    @Override
    public final String getDescription() {
        return description;
    }

    @Override
    public final int getPrice() {
        return price;
    }

    public final String getIconPath() {
        return iconPath;
    }

    // ---------- shared UI for all mini games ----------

    /** A white info label for the top bar (score, time, lives...). */
    protected static Label createInfoLabel() {
        Label label = new Label();
        label.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
        return label;
    }

    /** Title + info labels on the left, a Quit button on the right. */
    protected HBox createTopBar(Label... infoLabels) {
        Label title = new Label(getName());
        title.setStyle("-fx-font-size: 34px; -fx-font-weight: bold;"
                + "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 10, 0.4, 0, 3);");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button quit = MenuPage.createTextMenuButton("Quit");
        quit.setOnAction(e -> {
            stop();
            context.exit();
        });

        HBox bar = new HBox(24, title);
        bar.getChildren().addAll(infoLabels);
        bar.getChildren().addAll(spacer, quit);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setLayoutX(40);
        bar.setLayoutY(30);
        bar.setPrefWidth(1520);
        bar.setStyle("-fx-background-color: rgba(0,0,0,0.45); -fx-background-radius: 18; -fx-padding: 10 20 10 20;");
        return bar;
    }

    /** The "round over" screen with Play Again / Back. Hidden until showEndScreen(). */
    protected VBox createEndOverlay() {
        endTitle = new Label();
        endTitle.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-text-fill: gold;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.9), 12, 0.5, 0, 3);");

        endDetails = new Label();
        endDetails.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");

        Button again = MenuPage.createTextMenuButton("Play Again");
        again.setOnAction(e -> {
            hideEndScreen();
            startGame();
        });

        Button back = MenuPage.createTextMenuButton("Back");
        back.setOnAction(e -> {
            stop();
            context.exit();
        });

        HBox buttons = new HBox(20, again, back);
        buttons.setAlignment(Pos.CENTER);

        endOverlay = new VBox(22, endTitle, endDetails, buttons);
        endOverlay.setAlignment(Pos.CENTER);
        endOverlay.setPrefSize(1600, 900);
        endOverlay.setStyle("-fx-background-color: rgba(0,0,0,0.6);");
        endOverlay.setVisible(false);
        return endOverlay;
    }

    /** Ends the round: reports the score (GameApp pays coins + saves best), shows the end screen. */
    protected void showEndScreen(String title, int score) {
        int best = Math.max(score, context.getBestScore(this));
        context.finish(score);
        context.play(SoundEffect.WIN);

        endTitle.setText(title);
        endDetails.setText("Score: " + score + "     Best: " + best + "     +" + coinsForScore(score) + " coins");
        endOverlay.setVisible(true);
        endOverlay.toFront();
    }

    protected void hideEndScreen() {
        if (endOverlay != null) {
            endOverlay.setVisible(false);
        }
    }
}
