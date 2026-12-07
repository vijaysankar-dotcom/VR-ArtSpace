package vrartspace.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;

/**
 * Polished museum welcome screen with navigation to the 3D museum,
 * museum information, administrator login, and application exit.
 */
public class WelcomeScreen {

    private static final String WELCOME_TEXT =
            "\"Welcome to VR ArtSpace – Discover the beauty, history and stories behind the world's " +
            "most celebrated masterpieces. Explore our virtual galleries and enjoy an immersive artistic journey.\"";

    private final ApplicationManager appManager;

    public WelcomeScreen(ApplicationManager appManager) {
        this.appManager = appManager;
    }

    public void show(Stage stage) {
        Label badge = new Label("VIRTUAL EXHIBITION EXPERIENCE");
        badge.getStyleClass().add("section-label");

        Label title = new Label("VR ArtSpace");
        title.getStyleClass().add("museum-title");

        Label subtitle = new Label("Immersive 3D Virtual Art Museum");
        subtitle.getStyleClass().add("museum-subtitle");

        Label welcomeMsg = new Label(WELCOME_TEXT);
        welcomeMsg.getStyleClass().add("welcome-message");
        welcomeMsg.setWrapText(true);
        welcomeMsg.setMaxWidth(540);

        Button enterBtn = new Button("Enter Museum");
        enterBtn.getStyleClass().add("btn-primary");
        enterBtn.setPrefWidth(230);
        enterBtn.setOnAction(e -> appManager.launchMuseum3D());

        Button infoBtn = new Button("Museum Information");
        infoBtn.getStyleClass().add("btn-secondary");
        infoBtn.setPrefWidth(230);
        infoBtn.setOnAction(e -> showMuseumInfoDialog(stage));

        Button adminBtn = new Button("Admin Login");
        adminBtn.getStyleClass().add("btn-secondary");
        adminBtn.setPrefWidth(230);
        adminBtn.setOnAction(e -> appManager.showAdminLogin(null));

        Button exitBtn = new Button("Exit Application");
        exitBtn.getStyleClass().add("btn-danger");
        exitBtn.setPrefWidth(230);
        exitBtn.setOnAction(e -> appManager.shutdownApplication());

        VBox buttons = new VBox(12, enterBtn, infoBtn, adminBtn, exitBtn);
        buttons.setAlignment(Pos.CENTER);

        HBox highlights = new HBox(24,
                createHighlight("4 Galleries", "Curated Wings"),
                createHighlight("10+ Masterpieces", "Preloaded & Dynamic"),
                createHighlight("Smart Audio", "Voice Priority & Ducking")
        );
        highlights.setAlignment(Pos.CENTER);
        highlights.setPadding(new Insets(10, 0, 0, 0));

        VBox card = new VBox(16, badge, title, subtitle, welcomeMsg, buttons, highlights);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("welcome-card");
        card.setMaxWidth(650);

        StackPane root = new StackPane(card);
        root.getStyleClass().add("welcome-root");
        root.setPadding(new Insets(36));

        Scene scene = new Scene(root, 960, 660);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }

        stage.setTitle("VR ArtSpace — Welcome");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> appManager.shutdownApplication());
        stage.show();
        stage.centerOnScreen();
    }

    private VBox createHighlight(String title, String sub) {
        Label t = new Label(title);
        t.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #8C6A2B;");
        Label s = new Label(sub);
        s.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #5C5349;");
        VBox box = new VBox(2, t, s);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private void showMuseumInfoDialog(Stage owner) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(owner);
        alert.setTitle("About VR ArtSpace");
        alert.setHeaderText("Welcome to VR ArtSpace — Architectural & Audio Guide");
        alert.setContentText(
                "Explore four curated exhibition wings from a first-person 3D perspective:\n\n" +
                "• Room 1: Renaissance Gallery (Leonardo da Vinci, Botticelli, Vermeer)\n" +
                "• Room 2: Impressionist & Post-Impressionist Gallery (Van Gogh, Monet)\n" +
                "• Room 3: Expressionist & Modern Art Gallery (Munch, Dalí, Hokusai)\n" +
                "• Room 4: Custom Exhibition Gallery (Dynamically managed by Admin)\n\n" +
                "Controls:\n" +
                "• W / A / S / D — Walk through the museum\n" +
                "• Mouse — Look around\n" +
                "• Left Click or E — Inspect painting details\n" +
                "• M — Open Music & Voice Assistant Studio\n" +
                "• ESC — Pause / Museum Menu\n\n" +
                "Smart Audio Priority:\n" +
                "Peaceful instrumental music accompanies your visit and automatically lowers " +
                "whenever the Voice Assistant explains an artwork, restoring smoothly afterward."
        );
        alert.showAndWait();
    }
}
