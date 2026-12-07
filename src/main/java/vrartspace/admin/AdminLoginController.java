package vrartspace.admin;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.database.AdminDAO;

import java.sql.SQLException;

/**
 * Handles secure Administrator Login and First-Run Administrator Account Setup.
 * No plain-text or hardcoded passwords are stored in the application or database.
 */
public final class AdminLoginController {

    private AdminLoginController() {
    }

    public static void show(AdminDAO adminDAO, Runnable onAuthenticated) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);

        boolean firstRun = !adminDAO.hasAnyAdmin();
        stage.setTitle(firstRun ? "VR ArtSpace — First-Run Admin Setup" : "VR ArtSpace — Admin Login");

        Label title = new Label(firstRun ? "Create Administrator Account" : "Administrator Login");
        title.getStyleClass().add("panel-header");

        Label subtitle = new Label(firstRun
                ? "Set up your museum curator credentials. Passwords are stored using PBKDF2-HMAC-SHA256."
                : "Sign in to manage gallery artworks, images, and exhibitions.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-text-fill: #5C5349; -fx-font-size: 13px;");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Administrator Username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (min 6 characters)");

        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Confirm Password");

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #9E2A2B; -fx-font-size: 12.5px;");
        errorLabel.setWrapText(true);

        Button submitBtn = new Button(firstRun ? "Create Account & Continue" : "Sign In");
        submitBtn.getStyleClass().add("btn-primary");
        submitBtn.setMaxWidth(Double.MAX_VALUE);

        Runnable submitAction = () -> {
            String user = usernameField.getText() == null ? "" : usernameField.getText().trim();
            String pass = passwordField.getText() == null ? "" : passwordField.getText();
            if (user.isEmpty() || pass.isEmpty()) {
                errorLabel.setText("Please enter both username and password.");
                return;
            }
            if (firstRun) {
                String confirm = confirmField.getText() == null ? "" : confirmField.getText();
                if (pass.length() < 6) {
                    errorLabel.setText("Password must be at least 6 characters.");
                    return;
                }
                if (!pass.equals(confirm)) {
                    errorLabel.setText("Passwords do not match.");
                    return;
                }
                try {
                    adminDAO.createAdmin(user, pass);
                    stage.close();
                    if (onAuthenticated != null) onAuthenticated.run();
                } catch (SQLException | IllegalArgumentException ex) {
                    errorLabel.setText("Could not create admin: " + ex.getMessage());
                }
            } else {
                if (adminDAO.authenticate(user, pass)) {
                    stage.close();
                    if (onAuthenticated != null) onAuthenticated.run();
                } else {
                    errorLabel.setText("Invalid username or password.");
                }
            }
        };

        submitBtn.setOnAction(e -> submitAction.run());
        passwordField.setOnAction(e -> submitAction.run());
        confirmField.setOnAction(e -> submitAction.run());

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> stage.close());

        VBox root = new VBox(12, title, subtitle, usernameField, passwordField);
        if (firstRun) {
            root.getChildren().add(confirmField);
        }
        root.getChildren().addAll(errorLabel, submitBtn, cancelBtn);
        root.setPadding(new Insets(26, 30, 26, 30));
        root.setAlignment(Pos.CENTER_LEFT);

        Scene scene = new Scene(root, 410, firstRun ? 380 : 320);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.show();
        stage.centerOnScreen();
    }
}
