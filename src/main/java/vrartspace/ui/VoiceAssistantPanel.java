package vrartspace.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import vrartspace.audio.AudioManager;
import vrartspace.audio.VoiceLanguage;

/**
 * UI component for controlling the Voice Assistant, automatic narration, and voice volume.
 */
public class VoiceAssistantPanel extends VBox {

    private final AudioManager audioManager;
    private final Label statusLabel;
    private final Label duckingBadge;

    public VoiceAssistantPanel(AudioManager audioManager) {
        this.audioManager = audioManager;
        setSpacing(12);
        setPadding(new Insets(16));
        setStyle("-fx-background-color: #FDFBF7; -fx-border-color: #DDD3C2; -fx-border-radius: 10px; -fx-background-radius: 10px;");

        Label header = new Label("Voice Assistant & Narration");
        header.setStyle("-fx-font-family: Georgia; -fx-font-size: 17px; -fx-font-weight: bold;");

        CheckBox enableVoiceCb = new CheckBox("Enable Voice Assistant");
        enableVoiceCb.setSelected(audioManager.getSettings().isVoiceEnabled());
        enableVoiceCb.setOnAction(e -> audioManager.setVoiceEnabled(enableVoiceCb.isSelected()));

        CheckBox autoNarrateCb = new CheckBox("Automatic Narration when Approaching Paintings");
        autoNarrateCb.setSelected(audioManager.getSettings().isAutoNarrationEnabled());
        autoNarrateCb.setOnAction(e -> audioManager.setAutoNarrationEnabled(autoNarrateCb.isSelected()));

        Label langLabel = new Label("Voice Language / Accent:");
        ComboBox<VoiceLanguage> langCombo = new ComboBox<>();
        langCombo.getItems().addAll(VoiceLanguage.values());
        langCombo.setValue(audioManager.getSettings().getVoiceLanguage());
        langCombo.setOnAction(e -> {
            if (langCombo.getValue() != null) {
                audioManager.setVoiceLanguage(langCombo.getValue());
            }
        });
        HBox langRow = new HBox(10, langLabel, langCombo);
        langRow.setAlignment(Pos.CENTER_LEFT);

        Label volLabel = new Label("Voice Narration Volume");
        Slider voiceVolSlider = new Slider(0, 100, audioManager.getSettings().getVoiceVolume() * 100);
        voiceVolSlider.setShowTickLabels(true);
        voiceVolSlider.valueProperty().addListener((obs, oldV, newV) ->
                audioManager.setVoiceVolume(newV.doubleValue() / 100.0));

        Button pauseBtn = new Button("Pause");
        pauseBtn.getStyleClass().add("btn-secondary");
        pauseBtn.setOnAction(e -> audioManager.pauseNarration());

        Button resumeBtn = new Button("Resume");
        resumeBtn.getStyleClass().add("btn-secondary");
        resumeBtn.setOnAction(e -> audioManager.resumeNarration());

        Button stopBtn = new Button("Stop");
        stopBtn.getStyleClass().add("btn-secondary");
        stopBtn.setOnAction(e -> audioManager.stopNarration());

        Button replayBtn = new Button("Replay Last");
        replayBtn.getStyleClass().add("btn-primary");
        replayBtn.setOnAction(e -> audioManager.replayNarration());

        HBox controls = new HBox(8, pauseBtn, resumeBtn, stopBtn, replayBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        statusLabel = new Label();
        statusLabel.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #4A423A;");

        duckingBadge = new Label();

        getChildren().addAll(header, enableVoiceCb, autoNarrateCb, langRow, volLabel, voiceVolSlider, controls, statusLabel, duckingBadge);
        refreshState();
    }

    public void refreshState() {
        Platform.runLater(() -> {
            var va = audioManager.getVoiceAssistant();
            var pm = audioManager.getPriorityManager();
            if (!audioManager.getSettings().isVoiceEnabled()) {
                statusLabel.setText("Status: Voice Assistant disabled");
            } else if (va.isSpeaking() && va.getCurrentPainting() != null) {
                statusLabel.setText("Status: Explaining \"" + va.getCurrentPainting().getTitle() + "\"");
            } else if (va.isPaused() && va.getCurrentPainting() != null) {
                statusLabel.setText("Status: Paused on \"" + va.getCurrentPainting().getTitle() + "\"");
            } else {
                statusLabel.setText("Status: Ready (walk near a painting or click Listen)");
            }

            if (pm.isDuckingActive()) {
                duckingBadge.setText("Smart Audio Priority: ACTIVE — Background music ducked for clear narration");
                duckingBadge.getStyleClass().setAll("status-badge-ducked");
            } else {
                duckingBadge.setText("Smart Audio Priority: Standby — Background music at normal visitor level");
                duckingBadge.getStyleClass().setAll("status-badge-normal");
            }
        });
    }
}
