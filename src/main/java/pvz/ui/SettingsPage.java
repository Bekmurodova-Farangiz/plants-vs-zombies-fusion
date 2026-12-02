package pvz.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;

import pvz.model.game.Difficulty;
import pvz.persistence.GameProgress;

public class SettingsPage extends VBox {

    private static final double CONTROL_WIDTH = 220;

    private final ComboBox<Difficulty> difficultySelector;
    private final Slider volumeSlider;
    private final Label volumeLabel;
    private final CheckBox muteCheckBox;
    private final Button backButton;

    public SettingsPage() {
        Label titleLabel = new Label("Settings");
        titleLabel.setStyle("-fx-font-size: 32px; -fx-text-fill: white;");

        Label difficultyLabel = new Label("Difficulty");
        difficultyLabel.setStyle("-fx-font-size: 22px; -fx-text-fill: white;");

        difficultySelector = new ComboBox<>();
        difficultySelector.getItems().addAll(Difficulty.values());
        difficultySelector.getSelectionModel().select(Difficulty.MEDIUM);
        difficultySelector.setPrefWidth(CONTROL_WIDTH);
        difficultySelector.setMaxWidth(CONTROL_WIDTH);
        difficultySelector.setStyle("-fx-font-size: 18px;");
        difficultySelector.setFocusTraversable(false);

        // Volume 0..100 %. GameApp listens to the slider and saves the value to the progress file.
        volumeLabel = new Label();
        volumeLabel.setStyle("-fx-font-size: 22px; -fx-text-fill: white;");

        volumeSlider = new Slider(0, 100, GameProgress.DEFAULT_VOLUME * 100);
        volumeSlider.setPrefWidth(CONTROL_WIDTH);
        volumeSlider.setMaxWidth(CONTROL_WIDTH);
        volumeSlider.setFocusTraversable(false);
        volumeSlider.valueProperty().addListener((obs, oldValue, newValue) -> updateVolumeLabel());
        updateVolumeLabel();

        muteCheckBox = new CheckBox("Mute all sounds");
        muteCheckBox.setStyle("-fx-font-size: 20px; -fx-text-fill: white;");
        muteCheckBox.setFocusTraversable(false);
        // While muted the slider is greyed out (it would do nothing).
        volumeSlider.disableProperty().bind(muteCheckBox.selectedProperty());

        VBox volumeBox = new VBox(volumeLabel, volumeSlider, muteCheckBox);
        volumeBox.setAlignment(Pos.CENTER);
        volumeBox.setSpacing(8);

        Label saveHint = new Label("Settings are saved automatically.");
        saveHint.setStyle("-fx-font-size: 14px; -fx-text-fill: #dddddd;");

        backButton = new Button("Back");
        backButton.setStyle("-fx-font-size: 20px;");
        backButton.setPrefWidth(CONTROL_WIDTH);
        backButton.setFocusTraversable(false);

        VBox difficultyBox = new VBox(difficultyLabel, difficultySelector);
        difficultyBox.setAlignment(Pos.CENTER);
        difficultyBox.setSpacing(8);

        setAlignment(Pos.CENTER);
        setSpacing(20);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);

        getChildren().addAll(titleLabel, difficultyBox, volumeBox, saveHint, backButton);
    }

    public Difficulty getSelectedDifficulty() {
        Difficulty selectedDifficulty = difficultySelector.getValue();
        return selectedDifficulty != null ? selectedDifficulty : Difficulty.MEDIUM;
    }

    public void setSelectedDifficulty(Difficulty difficulty) {
        difficultySelector.getSelectionModel().select(difficulty != null ? difficulty : Difficulty.MEDIUM);
    }

    public ComboBox<Difficulty> getDifficultySelector() {
        return difficultySelector;
    }

    public Slider getVolumeSlider() {
        return volumeSlider;
    }

    /** Volume as 0.0 .. 1.0 */
    public double getVolume() {
        return volumeSlider.getValue() / 100.0;
    }

    public void setVolume(double volume) {
        volumeSlider.setValue(volume * 100.0);
    }

    public CheckBox getMuteCheckBox() {
        return muteCheckBox;
    }

    public boolean isMuted() {
        return muteCheckBox.isSelected();
    }

    public void setMuted(boolean muted) {
        muteCheckBox.setSelected(muted);
    }

    private void updateVolumeLabel() {
        volumeLabel.setText("Volume: " + Math.round(volumeSlider.getValue()) + "%");
    }

    public Button getBackButton() {
        return backButton;
    }
}
