package vrartspace.admin;

import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;
import vrartspace.config.AppConfig;
import vrartspace.database.PaintingDAO;
import vrartspace.museum.GalleryRoom;
import vrartspace.security.FileValidation;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/**
 * Add and Edit Artwork Form with image upload, validation, live preview,
 * safe file storage, and immediate gallery refresh.
 */
public final class ArtworkManagementController {

    private ArtworkManagementController() {
    }

    public static void showForm(Painting existing,
                                PaintingManager paintingManager,
                                PaintingDAO paintingDAO,
                                List<GalleryRoom> rooms,
                                Runnable onSaved) {
        boolean isEdit = existing != null;
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(isEdit ? "Edit Artwork — " + existing.getTitle() : "Add New Artwork");

        TextField titleField = new TextField(isEdit ? safe(existing.getTitle()) : "");
        titleField.setPromptText("e.g., The Night Watch");

        TextField artistField = new TextField(isEdit ? safe(existing.getArtist()) : "");
        artistField.setPromptText("e.g., Rembrandt van Rijn");

        TextField yearField = new TextField(isEdit ? safe(existing.getYear()) : "");
        yearField.setPromptText("e.g., 1642");

        TextField movementField = new TextField(isEdit ? safe(existing.getArtMovement()) : "");
        movementField.setPromptText("e.g., Dutch Golden Age");

        ComboBox<GalleryRoom> roomCombo = new ComboBox<>();
        roomCombo.getItems().addAll(rooms);
        if (isEdit) {
            rooms.stream().filter(r -> r.getRoomId() == existing.getRoomId()).findFirst()
                    .ifPresent(roomCombo::setValue);
        } else {
            rooms.stream().filter(r -> r.getRoomId() == 4).findFirst()
                    .or(() -> rooms.stream().findFirst())
                    .ifPresent(roomCombo::setValue);
        }

        TextArea descArea = new TextArea(isEdit ? safe(existing.getDescription()) : "");
        descArea.setPrefRowCount(3);
        descArea.setWrapText(true);

        TextArea historyArea = new TextArea(isEdit ? safe(existing.getHistoricalInfo()) : "");
        historyArea.setPrefRowCount(3);
        historyArea.setWrapText(true);

        TextArea factsArea = new TextArea(isEdit ? safe(existing.getInterestingFacts()) : "");
        factsArea.setPrefRowCount(2);
        factsArea.setWrapText(true);

        // Image preview & upload
        ImageView preview = new ImageView();
        preview.setFitWidth(220);
        preview.setFitHeight(260);
        preview.setPreserveRatio(true);

        if (isEdit) {
            var loaded = PaintingManager.loadOrFallbackImage(existing);
            preview.setImage(SwingFXUtils.toFXImage(loaded.image(), null));
        }

        final Path[] selectedImageFile = {null};
        Label fileStatusLbl = new Label(isEdit ? "Current: " + safe(existing.getImagePath()) : "No image selected");
        fileStatusLbl.setWrapText(true);
        fileStatusLbl.setMaxWidth(220);
        fileStatusLbl.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #5C5349;");

        Button chooseImgBtn = new Button("Upload Painting Image...");
        chooseImgBtn.getStyleClass().add("btn-secondary");
        chooseImgBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Painting Image");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Image Files", "*.png", "*.jpg", "*.jpeg", "*.bmp", "*.webp"));
            File chosen = fc.showOpenDialog(stage);
            if (chosen != null) {
                Path p = chosen.toPath();
                FileValidation.ValidationResult vr = FileValidation.validateImageFile(p);
                if (!vr.valid()) {
                    fileStatusLbl.setText(vr.message());
                    fileStatusLbl.setStyle("-fx-text-fill: #9E2A2B; -fx-font-size: 11.5px;");
                    return;
                }
                selectedImageFile[0] = p;
                preview.setImage(new Image(chosen.toURI().toString()));
                fileStatusLbl.setText("Selected: " + chosen.getName());
                fileStatusLbl.setStyle("-fx-text-fill: #2D5A3B; -fx-font-size: 11.5px;");
            }
        });

        VBox imagePane = new VBox(10, chooseImgBtn, preview, fileStatusLbl);
        imagePane.setAlignment(Pos.TOP_CENTER);
        imagePane.setPadding(new Insets(12));
        imagePane.setStyle("-fx-background-color: #EDE6D8; -fx-background-radius: 10px;");

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #9E2A2B; -fx-font-size: 12.5px;");
        errorLabel.setWrapText(true);

        VBox formFields = new VBox(8,
                label("Painting Title *"), titleField,
                label("Artist Name *"), artistField,
                label("Year of Creation"), yearField,
                label("Art Movement"), movementField,
                label("Gallery Room *"), roomCombo,
                label("Description *"), descArea,
                label("Historical Background"), historyArea,
                label("Interesting Facts"), factsArea,
                errorLabel
        );
        formFields.setPadding(new Insets(4, 12, 12, 4));

        ScrollPane scroll = new ScrollPane(formFields);
        scroll.setFitToWidth(true);

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Add Painting to Museum");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            String title = titleField.getText().trim();
            String artist = artistField.getText().trim();
            String desc = descArea.getText().trim();
            GalleryRoom room = roomCombo.getValue();

            if (title.isEmpty() || artist.isEmpty() || desc.isEmpty() || room == null) {
                errorLabel.setText("Title, Artist, Description, and Gallery Room are required.");
                return;
            }
            if (!isEdit && selectedImageFile[0] == null) {
                errorLabel.setText("Please upload a valid painting image.");
                return;
            }
            Integer excludeId = isEdit ? existing.getId() : null;
            if (paintingDAO.existsByTitleAndArtist(title, artist, excludeId)) {
                errorLabel.setText("An artwork with this title and artist already exists.");
                return;
            }

            String storedImagePath = isEdit ? existing.getImagePath() : "";
            if (selectedImageFile[0] != null) {
                try {
                    Path savedPath = FileValidation.copyToManagedStorage(
                            selectedImageFile[0], AppConfig.ARTWORKS_CUSTOM_DIR, title);
                    storedImagePath = AppConfig.toRelativePath(savedPath);
                } catch (IOException ex) {
                    errorLabel.setText("Failed to store image file: " + ex.getMessage());
                    return;
                }
            }

            try {
                if (isEdit) {
                    existing.setTitle(title);
                    existing.setArtist(artist);
                    existing.setYear(yearField.getText().trim());
                    existing.setArtMovement(movementField.getText().trim());
                    existing.setDescription(desc);
                    existing.setHistoricalInfo(historyArea.getText().trim());
                    existing.setInterestingFacts(factsArea.getText().trim());
                    existing.setImagePath(storedImagePath);
                    existing.setRoomId(room.getRoomId());
                    paintingManager.updatePainting(existing);
                } else {
                    Painting p = new Painting(
                            0, title, artist,
                            yearField.getText().trim(),
                            movementField.getText().trim(),
                            desc,
                            historyArea.getText().trim(),
                            factsArea.getText().trim(),
                            storedImagePath,
                            room.getRoomId(),
                            false
                    );
                    paintingManager.addPainting(p);
                }
                stage.close();
                if (onSaved != null) onSaved.run();
            } catch (SQLException ex) {
                errorLabel.setText("Database error: " + ex.getMessage());
            }
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> stage.close());

        HBox footer = new HBox(10, cancelBtn, saveBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 18, 12, 18));
        footer.setStyle("-fx-background-color: #EDE6D8;");

        HBox body = new HBox(18, imagePane, scroll);
        body.setPadding(new Insets(18));
        HBox.setHgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setCenter(body);
        root.setBottom(footer);

        Scene scene = new Scene(root, 840, 620);
        String css = ApplicationManager.getStylesheet();
        if (!css.isEmpty()) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.show();
        stage.centerOnScreen();
    }

    private static Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-label");
        return l;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
