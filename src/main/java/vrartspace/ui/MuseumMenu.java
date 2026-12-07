package vrartspace.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.config.AppConfig;
import vrartspace.museum.Museum3D;

/**
 * In-museum Pause Menu providing Resume, Audio/Voice controls, Mouse Sensitivity,
 * Admin Dashboard access, and Exit options.
 */
public final class MuseumMenu {

    private MuseumMenu() {
    }

    public static void show(ApplicationManager appManager, Museum3D museum) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("VR ArtSpace — Museum Menu");

        Label title = new Label("Museum Paused");
        title.getStyleClass().add("panel-header");

        Button resumeBtn = new Button("Resume Exploration");
        resumeBtn.getStyleClass().add("btn-primary");
        resumeBtn.setPrefWidth(260);
        resumeBtn.setOnAction(e -> {
            stage.close();
            if (museum != null) {
                museum.setMuseumPaused(false);
            }
        });

        Button returnToMuseumBtn = new Button("Return to Museum Gallery");
        returnToMuseumBtn.getStyleClass().add("btn-primary");
        returnToMuseumBtn.setPrefWidth(260);
        returnToMuseumBtn.setOnAction(e -> {
            stage.close();
            if (museum != null) {
                museum.returnToMuseum();
                museum.setMuseumPaused(false);
            }
        });

        Button audioBtn = new Button("Music & Voice Assistant Studio");
        audioBtn.getStyleClass().add("btn-secondary");
        audioBtn.setPrefWidth(260);
        audioBtn.setOnAction(e -> {
            stage.close();
            appManager.showAudioControlPanel(museum);
        });

        Button adminBtn = new Button("Administrator Dashboard");
        adminBtn.getStyleClass().add("btn-secondary");
        adminBtn.setPrefWidth(260);
        adminBtn.setOnAction(e -> {
            stage.close();
            appManager.showAdminLogin(() -> {
                if (museum != null) {
                    museum.setMuseumPaused(false);
                }
            });
        });

        Label sensLabel = new Label("Mouse Look Sensitivity");
        sensLabel.getStyleClass().add("section-label");
        Slider sensSlider = new Slider(0.3, 2.5, AppConfig.DEFAULT_MOUSE_SENSITIVITY);
        sensSlider.setMaxWidth(260);
        sensSlider.valueProperty().addListener((obs, o, n) -> {
            if (museum != null) {
                museum.setMouseSensitivity(n.floatValue());
            }
        });

        Button welcomeBtn = new Button("Exit to Welcome Screen");
        welcomeBtn.getStyleClass().add("btn-secondary");
        welcomeBtn.setPrefWidth(260);
        welcomeBtn.setOnAction(e -> {
            stage.close();
            appManager.exitMuseumToWelcome();
        });

        Button exitAppBtn = new Button("Exit Application");
        exitAppBtn.getStyleClass().add("btn-danger");
        exitAppBtn.setPrefWidth(260);
        exitAppBtn.setOnAction(e -> {
            stage.close();
            appManager.shutdownApplication();
        });

        VBox root = new VBox(12, title, resumeBtn);
        if (museum != null && museum.isInHistoricalEra()) {
            root.getChildren().add(returnToMuseumBtn);
        }
        root.getChildren().addAll(audioBtn, adminBtn, sensLabel, sensSlider, welcomeBtn, exitAppBtn);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(26, 36, 26, 36));

        Scene scene = new Scene(root, 380, 440);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            if (museum != null) {
                museum.setMuseumPaused(false);
            }
        });
        stage.show();
        stage.centerOnScreen();
    }
}
