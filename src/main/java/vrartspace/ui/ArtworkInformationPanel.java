package vrartspace.ui;

import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;
import vrartspace.audio.AudioManager;

/**
 * Displays rich educational information for a selected artwork and lets the visitor
 * listen to, pause, or stop the Voice Assistant explanation.
 */
public final class ArtworkInformationPanel {

    private ArtworkInformationPanel() {
    }

    public static void show(Painting painting, AudioManager audioManager, Runnable onClose) {
        if (painting == null) {
            if (onClose != null) onClose.run();
            return;
        }

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(painting.getTitle() + " — Artwork Information");

        PaintingManager.LoadedArtworkImage loaded = PaintingManager.loadOrFallbackImage(painting);
        ImageView preview = new ImageView(SwingFXUtils.toFXImage(loaded.image(), null));
        preview.setPreserveRatio(true);
        preview.setFitWidth(280);
        preview.setFitHeight(360);

        VBox imageBox = new VBox(10, preview);
        imageBox.setAlignment(Pos.TOP_CENTER);
        imageBox.setPadding(new Insets(16));
        imageBox.setStyle("-fx-background-color: #23201D; -fx-background-radius: 10px;");
        if (loaded.isFallback()) {
            Label fallbackNote = new Label("Preview canvas (place artwork image in artworks/preloaded)");
            fallbackNote.setStyle("-fx-text-fill: #D7CBB8; -fx-font-size: 11px;");
            fallbackNote.setWrapText(true);
            fallbackNote.setMaxWidth(260);
            imageBox.getChildren().add(fallbackNote);
        }

        Label titleLbl = new Label(painting.getTitle());
        titleLbl.getStyleClass().add("panel-header");
        titleLbl.setWrapText(true);

        String meta = safe(painting.getArtist())
                + (notBlank(painting.getYear()) ? "  •  " + painting.getYear() : "")
                + (notBlank(painting.getArtMovement()) ? "  •  " + painting.getArtMovement() : "");
        Label metaLbl = new Label(meta);
        metaLbl.setStyle("-fx-font-family: Georgia; -fx-font-style: italic; -fx-font-size: 14px; -fx-text-fill: #8C6A2B;");
        metaLbl.setWrapText(true);

        VBox detailsBox = new VBox(14,
                titleLbl,
                metaLbl,
                createSection("Description", painting.getDescription()),
                createSection("Historical Background", painting.getHistoricalInfo()),
                createSection("Interesting Facts & Significance", painting.getInterestingFacts())
        );
        detailsBox.setPadding(new Insets(8, 12, 8, 12));

        ScrollPane scroll = new ScrollPane(detailsBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        // Voice Assistant controls
        Button listenBtn = new Button("Listen to Explanation");
        listenBtn.getStyleClass().add("btn-primary");
        listenBtn.setOnAction(e -> {
            audioManager.setVoiceEnabled(true);
            audioManager.narratePainting(painting);
        });

        Button pauseResumeBtn = new Button("Pause Voice");
        pauseResumeBtn.getStyleClass().add("btn-secondary");
        pauseResumeBtn.setOnAction(e -> {
            if (audioManager.getVoiceAssistant().isPaused()) {
                audioManager.resumeNarration();
                pauseResumeBtn.setText("Pause Voice");
            } else if (audioManager.getVoiceAssistant().isSpeaking()) {
                audioManager.pauseNarration();
                pauseResumeBtn.setText("Resume Voice");
            }
        });

        Button stopVoiceBtn = new Button("Stop Voice");
        stopVoiceBtn.getStyleClass().add("btn-secondary");
        stopVoiceBtn.setOnAction(e -> audioManager.stopNarration());

        Button closeBtn = new Button("Close & Return to Museum");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setOnAction(e -> {
            stage.close();
            if (onClose != null) onClose.run();
        });

        HBox footer = new HBox(10, listenBtn, pauseResumeBtn, stopVoiceBtn, closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(14, 18, 14, 18));
        footer.setStyle("-fx-background-color: #EDE6D8; -fx-border-color: #D6CBB8; -fx-border-width: 1 0 0 0;");

        HBox center = new HBox(20, imageBox, scroll);
        center.setPadding(new Insets(20));
        HBox.setHgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setCenter(center);
        root.setBottom(footer);

        Scene scene = new Scene(root, 860, 560);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            if (onClose != null) onClose.run();
        });
        stage.show();
        stage.centerOnScreen();
    }

    private static VBox createSection(String heading, String body) {
        Label h = new Label(heading);
        h.getStyleClass().add("section-label");
        Label b = new Label(notBlank(body) ? body : "No additional information recorded.");
        b.setWrapText(true);
        b.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #332E29; -fx-line-spacing: 3px;");
        return new VBox(4, h, b);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
