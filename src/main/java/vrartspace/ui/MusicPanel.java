package vrartspace.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.audio.AudioManager;

/**
 * UI panel for peaceful background music controls and the combined Audio & Voice Studio modal.
 */
public class MusicPanel extends VBox {

    private final AudioManager audioManager;
    private final Label trackLabel;
    private final Label effectiveVolLabel;

    public MusicPanel(AudioManager audioManager) {
        this.audioManager = audioManager;
        setSpacing(12);
        setPadding(new Insets(16));
        setStyle("-fx-background-color: #FDFBF7; -fx-border-color: #DDD3C2; -fx-border-radius: 10px; -fx-background-radius: 10px;");

        Label header = new Label("Peaceful Background Music");
        header.setStyle("-fx-font-family: Georgia; -fx-font-size: 17px; -fx-font-weight: bold;");

        trackLabel = new Label();
        trackLabel.setStyle("-fx-font-style: italic; -fx-text-fill: #5C4433;");

        Button prevBtn = new Button("Prev");
        prevBtn.getStyleClass().add("btn-secondary");
        prevBtn.setOnAction(e -> audioManager.previousTrack());

        Button playBtn = new Button("Play");
        playBtn.getStyleClass().add("btn-primary");
        playBtn.setOnAction(e -> audioManager.playMusic());

        Button pauseBtn = new Button("Pause");
        pauseBtn.getStyleClass().add("btn-secondary");
        pauseBtn.setOnAction(e -> audioManager.pauseMusic());

        Button stopBtn = new Button("Stop");
        stopBtn.getStyleClass().add("btn-secondary");
        stopBtn.setOnAction(e -> audioManager.stopMusic());

        Button nextBtn = new Button("Next");
        nextBtn.getStyleClass().add("btn-secondary");
        nextBtn.setOnAction(e -> audioManager.nextTrack());

        HBox transport = new HBox(8, prevBtn, playBtn, pauseBtn, stopBtn, nextBtn);
        transport.setAlignment(Pos.CENTER_LEFT);

        Label volLabel = new Label("Visitor Music Volume");
        Slider volSlider = new Slider(0, 100, audioManager.getSettings().getMusicVolume() * 100);
        volSlider.setShowTickLabels(true);
        volSlider.valueProperty().addListener((obs, oldV, newV) ->
                audioManager.setMusicVolume(newV.doubleValue() / 100.0));

        CheckBox muteCb = new CheckBox("Mute Background Music");
        muteCb.setSelected(audioManager.getSettings().isMusicMuted());
        muteCb.setOnAction(e -> audioManager.setMusicMuted(muteCb.isSelected()));

        CheckBox loopCb = new CheckBox("Loop Playlist");
        loopCb.setSelected(audioManager.getSettings().isMusicLooping());
        loopCb.setOnAction(e -> audioManager.setMusicLooping(loopCb.isSelected()));

        effectiveVolLabel = new Label();
        effectiveVolLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #6E6256;");

        getChildren().addAll(header, trackLabel, transport, volLabel, volSlider,
                new HBox(18, muteCb, loopCb), effectiveVolLabel);
        refreshState();
    }

    public void refreshState() {
        Platform.runLater(() -> {
            String state = audioManager.getMusicManager().isPlaying() ? "Playing"
                    : audioManager.getMusicManager().isPaused() ? "Paused" : "Stopped";
            trackLabel.setText("Track: " + audioManager.getMusicManager().getCurrentTrackName() + " [" + state + "]");
            int userPct = (int) Math.round(audioManager.getSettings().getMusicVolume() * 100);
            int effPct = (int) Math.round(audioManager.getPriorityManager().getCurrentEffectiveMusicVolume() * 100);
            effectiveVolLabel.setText("Configured Volume: " + userPct + "%  |  Active Output: " + effPct + "%");
        });
    }

    public static void showAudioStudio(AudioManager audioManager, Runnable onClose) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("VR ArtSpace — Audio & Voice Studio");

        Label title = new Label("Audio & Voice Assistant Studio");
        title.getStyleClass().add("panel-header");

        MusicPanel musicPanel = new MusicPanel(audioManager);
        VoiceAssistantPanel voicePanel = new VoiceAssistantPanel(audioManager);

        Runnable listener = () -> {
            musicPanel.refreshState();
            voicePanel.refreshState();
        };
        audioManager.addStateListener(listener);

        Button closeBtn = new Button("Return to Museum");
        closeBtn.getStyleClass().add("btn-primary");
        closeBtn.setOnAction(e -> {
            audioManager.removeStateListener(listener);
            stage.close();
            if (onClose != null) onClose.run();
        });

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(16, title, musicPanel, voicePanel, footer);
        root.setPadding(new Insets(22));

        Scene scene = new Scene(root, 620, 560);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            audioManager.removeStateListener(listener);
            if (onClose != null) onClose.run();
        });
        stage.show();
        stage.centerOnScreen();
    }
}
