package vrartspace.admin;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;
import vrartspace.database.GalleryRoomDAO;
import vrartspace.database.PaintingDAO;
import vrartspace.museum.GalleryRoom;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Administrator Dashboard for viewing collection statistics, searching artworks,
 * adding new paintings, editing existing details, and deleting custom artworks.
 */
public final class AdminDashboardController {

    private AdminDashboardController() {
    }

    public static void show(PaintingManager paintingManager,
                            PaintingDAO paintingDAO,
                            GalleryRoomDAO roomDAO,
                            Runnable onClose) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("VR ArtSpace — Administrator Dashboard");

        List<GalleryRoom> rooms = roomDAO.findAll();
        Map<Integer, String> roomNames = new HashMap<>();
        for (GalleryRoom r : rooms) {
            roomNames.put(r.getRoomId(), r.getRoomName());
        }

        Label title = new Label("Museum Collection Dashboard");
        title.getStyleClass().add("panel-header");

        Label totalVal = new Label();
        Label preloadedVal = new Label();
        Label customVal = new Label();
        Label roomsVal = new Label();

        HBox statsRow = new HBox(14,
                statCard("Total Artworks", totalVal),
                statCard("Preloaded Masterpieces", preloadedVal),
                statCard("Custom Artworks", customVal),
                statCard("Gallery Rooms", roomsVal)
        );

        TextField searchField = new TextField();
        searchField.setPromptText("Search by title, artist, or movement...");
        searchField.setPrefWidth(280);

        ComboBox<GalleryRoom> roomFilter = new ComboBox<>();
        GalleryRoom allRoomsOption = new GalleryRoom(0, "All Gallery Rooms", "", "ALL", "");
        roomFilter.getItems().add(allRoomsOption);
        roomFilter.getItems().addAll(rooms);
        roomFilter.setValue(allRoomsOption);

        TableView<Painting> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Painting, String> titleCol = new TableColumn<>("Title");
        titleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));

        TableColumn<Painting, String> artistCol = new TableColumn<>("Artist");
        artistCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getArtist()));

        TableColumn<Painting, String> yearCol = new TableColumn<>("Year");
        yearCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getYear()));

        TableColumn<Painting, String> roomCol = new TableColumn<>("Gallery Room");
        roomCol.setCellValueFactory(c -> new SimpleStringProperty(
                roomNames.getOrDefault(c.getValue().getRoomId(), "Room " + c.getValue().getRoomId())));

        TableColumn<Painting, String> typeCol = new TableColumn<>("Collection");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPreloaded() ? "Preloaded" : "Custom"));

        table.getColumns().addAll(titleCol, artistCol, yearCol, roomCol, typeCol);

        Runnable refreshTableAndStats = () -> {
            totalVal.setText(String.valueOf(paintingDAO.countTotal()));
            preloadedVal.setText(String.valueOf(paintingDAO.countPreloaded()));
            customVal.setText(String.valueOf(paintingDAO.countCustom()));
            roomsVal.setText(String.valueOf(roomDAO.countRooms()));

            GalleryRoom selectedRoom = roomFilter.getValue();
            Integer rid = (selectedRoom != null && selectedRoom.getRoomId() > 0) ? selectedRoom.getRoomId() : null;
            table.setItems(FXCollections.observableArrayList(
                    paintingDAO.search(searchField.getText(), rid)));
        };

        searchField.textProperty().addListener((obs, o, n) -> refreshTableAndStats.run());
        roomFilter.setOnAction(e -> refreshTableAndStats.run());

        Button addBtn = new Button("+ Add Artwork");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> ArtworkManagementController.showForm(
                null, paintingManager, paintingDAO, rooms, refreshTableAndStats));

        Button editBtn = new Button("Edit Selected");
        editBtn.getStyleClass().add("btn-secondary");
        editBtn.setOnAction(e -> {
            Painting selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning(stage, "Select an artwork from the table to edit.");
                return;
            }
            ArtworkManagementController.showForm(
                    selected, paintingManager, paintingDAO, rooms, refreshTableAndStats);
        });

        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setOnAction(e -> {
            Painting selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showWarning(stage, "Select an artwork from the table to delete.");
                return;
            }
            if (selected.isPreloaded()) {
                Alert protectAlert = new Alert(Alert.AlertType.CONFIRMATION);
                protectAlert.initOwner(stage);
                protectAlert.setTitle("Protected Preloaded Artwork");
                protectAlert.setHeaderText("\"" + selected.getTitle() + "\" is a preloaded museum masterpiece.");
                protectAlert.setContentText("Preloaded artworks are protected by default. Are you sure you want to remove it?");
                if (protectAlert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                    return;
                }
            } else {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.initOwner(stage);
                confirm.setTitle("Confirm Deletion");
                confirm.setHeaderText("Delete \"" + selected.getTitle() + "\"?");
                confirm.setContentText("This will remove the artwork from the database and the 3D gallery.");
                if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                    return;
                }
            }
            try {
                paintingManager.deletePainting(selected);
                refreshTableAndStats.run();
            } catch (SQLException ex) {
                showWarning(stage, "Failed to delete artwork: " + ex.getMessage());
            }
        });

        Button closeBtn = new Button("Close Dashboard");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setOnAction(e -> {
            stage.close();
            if (onClose != null) onClose.run();
        });

        HBox toolbar = new HBox(10, searchField, roomFilter, addBtn, editBtn, deleteBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox content = new VBox(16, title, statsRow, toolbar, table, footer);
        content.setPadding(new Insets(22));
        VBox.setVgrow(table, Priority.ALWAYS);

        refreshTableAndStats.run();

        BorderPane root = new BorderPane(content);
        Scene scene = new Scene(root, 980, 640);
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

    private static VBox statCard(String label, Label valueLabel) {
        valueLabel.getStyleClass().add("stat-value");
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        VBox box = new VBox(4, valueLabel, lbl);
        box.getStyleClass().add("stat-card");
        box.setPrefWidth(220);
        return box;
    }

    private static void showWarning(Stage owner, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.initOwner(owner);
        alert.setTitle("Notice");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
