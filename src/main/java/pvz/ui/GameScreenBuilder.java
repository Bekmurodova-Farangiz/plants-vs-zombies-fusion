package pvz.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;

import pvz.level.LevelVisualTheme;
import pvz.model.game.GameBoard;
import pvz.ui.board.BoardRenderer;

/**
 * Builds the screen of a match: the HUD's top bar on top, and below it the battlefield
 * (night tint and mist, the clickable grid, the renderer that draws the board, the wave
 * box and the win / game-over overlays).
 */
public final class GameScreenBuilder {

    private static final double BATTLEFIELD_HEIGHT = 700;
    private static final double BOARD_OFFSET_X = 40;
    private static final double BOARD_OFFSET_Y = -15;
    private static final double WAVE_BOX_X = 1200;
    private static final double WAVE_BOX_Y = 585;
    private static final double WIN_OVERLAY_X = 600;
    private static final double WIN_OVERLAY_Y = 220;
    private static final double LAYOUT_SPACING = 10;

    /** What a built match screen consists of: the whole layout, and the renderer that draws the board. */
    public record GameScreen(VBox layout, BoardRenderer renderer) {
    }

    private GameScreenBuilder() {
    }

    public static GameScreen build(GameBoard board, GameHud hud, double designWidth, double designHeight) {
        // The grid only shows the cells and graves and reports clicks;
        // the renderer draws the plants, zombies, peas, suns and water drops.
        GameBoardView boardView = new GameBoardView(board.getLevel(), board.getGraves());
        boardView.setCellClickHandler((row, col) -> board.placePlantAt(row, col));
        BoardRenderer renderer = new BoardRenderer(board);

        // The grid and the renderer sit exactly on top of each other.
        boardView.setLayoutX(BOARD_OFFSET_X);
        boardView.setLayoutY(BOARD_OFFSET_Y);
        renderer.setLayoutX(BOARD_OFFSET_X);
        renderer.setLayoutY(BOARD_OFFSET_Y);

        Pane battlefieldPane = new Pane();
        battlefieldPane.setPrefSize(designWidth, BATTLEFIELD_HEIGHT);
        battlefieldPane.setStyle("-fx-background-color: transparent;");

        LevelVisualTheme theme = board.getLevel().getVisualTheme();
        if (theme.hasBattlefieldTint()) {
            battlefieldPane.getChildren().add(createBattlefieldTint(theme, designWidth, BATTLEFIELD_HEIGHT));
        }
        if (theme.hasAtmosphereMist()) {
            battlefieldPane.getChildren().add(createAtmosphereLayer(theme, designWidth, BATTLEFIELD_HEIGHT));
        }

        VBox waveBox = hud.getWaveBox();
        VBox winOverlay = hud.getWinOverlay();
        VBox gameOverOverlay = hud.getGameOverOverlay();
        battlefieldPane.getChildren().addAll(boardView, renderer, waveBox, winOverlay, gameOverOverlay);

        waveBox.setLayoutX(WAVE_BOX_X);
        waveBox.setLayoutY(WAVE_BOX_Y);
        winOverlay.setLayoutX(WIN_OVERLAY_X);
        winOverlay.setLayoutY(WIN_OVERLAY_Y);
        gameOverOverlay.relocate(0, 0);

        VBox layout = new VBox(hud.getTopBar(), battlefieldPane);
        layout.setSpacing(LAYOUT_SPACING);
        layout.setAlignment(Pos.TOP_LEFT);
        layout.setPadding(new Insets(0, 0, 0, 0));
        layout.setPrefSize(designWidth, designHeight);

        return new GameScreen(layout, renderer);
    }

    /** A coloured film over the battlefield (night levels). */
    private static Rectangle createBattlefieldTint(LevelVisualTheme theme, double width, double height) {
        Rectangle tint = new Rectangle(width, height);
        tint.setFill(Color.web(theme.getBattlefieldTintColor(), theme.getBattlefieldTintOpacity()));
        tint.setMouseTransparent(true);
        return tint;
    }

    /** Three blurred ellipses of mist (night levels). */
    private static Pane createAtmosphereLayer(LevelVisualTheme theme, double width, double height) {
        Pane atmosphereLayer = new Pane();
        atmosphereLayer.setPrefSize(width, height);
        atmosphereLayer.setMouseTransparent(true);

        atmosphereLayer.getChildren().addAll(
                createMistEllipse(theme, width * 0.34, height * 0.20, width * 0.34, height * 0.10),
                createMistEllipse(theme, width * 0.72, height * 0.63, width * 0.28, height * 0.09),
                createMistEllipse(theme, width * 0.53, height * 0.40, width * 0.22, height * 0.07));
        return atmosphereLayer;
    }

    private static Ellipse createMistEllipse(LevelVisualTheme theme, double centerX, double centerY,
                                             double radiusX, double radiusY) {
        Ellipse mist = new Ellipse(centerX, centerY, radiusX, radiusY);
        mist.setFill(Color.web(theme.getAtmosphereMistColor(), theme.getAtmosphereMistOpacity()));
        mist.setEffect(new GaussianBlur(theme.getAtmosphereMistBlurRadius()));
        mist.setMouseTransparent(true);
        return mist;
    }
}
