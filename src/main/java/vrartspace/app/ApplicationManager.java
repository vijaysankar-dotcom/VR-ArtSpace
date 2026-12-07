package vrartspace.app;

import javafx.application.Platform;
import javafx.stage.Stage;
import vrartspace.admin.AdminDashboardController;
import vrartspace.admin.AdminLoginController;
import vrartspace.artwork.Painting;
import vrartspace.artwork.PaintingManager;
import vrartspace.audio.AmbientMusicSynthesizer;
import vrartspace.audio.AudioManager;
import vrartspace.audio.AudioSettings;
import vrartspace.database.AdminDAO;
import vrartspace.database.DatabaseManager;
import vrartspace.database.GalleryRoomDAO;
import vrartspace.database.MusicDAO;
import vrartspace.database.PaintingDAO;
import vrartspace.museum.GalleryRoom;
import vrartspace.museum.Museum3D;
import vrartspace.ui.ArtworkInformationPanel;
import vrartspace.ui.MusicPanel;
import vrartspace.ui.MuseumMenu;
import vrartspace.ui.VoiceAssistantPanel;
import vrartspace.ui.WelcomeScreen;

import java.util.List;

/**
 * Central ApplicationManager coordinating database, audio, JavaFX UI stages, and the 3D museum lifecycle.
 */
public class ApplicationManager {

    private final PaintingDAO paintingDAO;
    private final GalleryRoomDAO roomDAO;
    private final MusicDAO musicDAO;
    private final AdminDAO adminDAO;
    private final PaintingManager paintingManager;
    private final AudioManager audioManager;

    private Stage primaryStage;
    private Museum3D activeMuseum;
    private Thread museumThread;

    public ApplicationManager() {
        DatabaseManager.initializeDatabase();
        AmbientMusicSynthesizer.ensureDefaultTracksExist();

        this.paintingDAO = new PaintingDAO();
        this.roomDAO = new GalleryRoomDAO();
        this.musicDAO = new MusicDAO();
        this.adminDAO = new AdminDAO();

        this.paintingManager = new PaintingManager(paintingDAO);
        this.audioManager = new AudioManager(new AudioSettings());
        this.audioManager.initializeMusic(musicDAO.findEnabledTracks());
    }

    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        Platform.setImplicitExit(false);
        showWelcomeScreen();
    }

    public void showWelcomeScreen() {
        Platform.runLater(() -> {
            WelcomeScreen welcome = new WelcomeScreen(this);
            welcome.show(primaryStage);
        });
    }

    public synchronized void launchMuseum3D() {
        if (activeMuseum != null) {
            activeMuseum.setMuseumPaused(false);
            return;
        }
        Platform.runLater(() -> {
            if (primaryStage != null) {
                primaryStage.hide();
            }
        });

        List<GalleryRoom> rooms = roomDAO.findAll();
        activeMuseum = new Museum3D(this, paintingManager, audioManager, rooms);
        museumThread = new Thread(() -> {
            try {
                activeMuseum.start();
            } catch (Exception e) {
                System.err.println("3D Museum error: " + e.getMessage());
                e.printStackTrace();
            }
        }, "vrartspace-jme3-thread");
        museumThread.setDaemon(false);
        museumThread.start();
    }

    public synchronized void exitMuseumToWelcome() {
        audioManager.stopNarration();
        audioManager.stopMusic();
        if (activeMuseum != null) {
            Museum3D closing = activeMuseum;
            activeMuseum = null;
            closing.stop();
        }
        showWelcomeScreen();
    }

    public void showArtworkInformation(Painting painting, Museum3D museum) {
        Platform.runLater(() -> ArtworkInformationPanel.show(painting, audioManager, () -> {
            if (museum != null) {
                museum.setMuseumPaused(false);
            }
        }));
    }

    public void showPauseMenu(Museum3D museum) {
        Platform.runLater(() -> MuseumMenu.show(this, museum));
    }

    public void showAudioControlPanel(Museum3D museum) {
        Platform.runLater(() -> MusicPanel.showAudioStudio(audioManager, () -> {
            if (museum != null) {
                museum.setMuseumPaused(false);
            }
        }));
    }

    public void showAdminLogin(Runnable onSuccessBackToMuseum) {
        Platform.runLater(() -> AdminLoginController.show(adminDAO, () ->
                showAdminDashboard(onSuccessBackToMuseum)));
    }

    public void showAdminDashboard(Runnable onClose) {
        Platform.runLater(() -> AdminDashboardController.show(
                paintingManager, paintingDAO, roomDAO, onClose));
    }

    public static String getStylesheet() {
        var url = ApplicationManager.class.getResource("/styles/museum.css");
        return url != null ? url.toExternalForm() : "";
    }

    public AudioManager getAudioManager() {
        return audioManager;
    }

    public PaintingManager getPaintingManager() {
        return paintingManager;
    }

    public List<GalleryRoom> getGalleryRooms() {
        return roomDAO.findAll();
    }

    public void shutdownApplication() {
        audioManager.shutdown();
        if (activeMuseum != null) {
            activeMuseum.stop();
            activeMuseum = null;
        }
        Platform.exit();
        System.exit(0);
    }
}
