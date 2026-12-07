package vrartspace;

import javafx.application.Application;
import javafx.stage.Stage;
import vrartspace.app.ApplicationManager;

/**
 * Main entry point for VR ArtSpace — Immersive 3D Virtual Art Museum.
 */
public class Main extends Application {

    private ApplicationManager applicationManager;

    @Override
    public void init() {
        applicationManager = new ApplicationManager();
    }

    @Override
    public void start(Stage primaryStage) {
        applicationManager.start(primaryStage);
    }

    @Override
    public void stop() {
        if (applicationManager != null) {
            applicationManager.shutdownApplication();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
