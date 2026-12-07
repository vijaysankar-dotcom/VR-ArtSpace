package vrartspace.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Central application configuration and path management.
 * All paths are resolved relative to the application working directory so the project
 * remains portable across machines.
 */
public final class AppConfig {

    public static final String APP_NAME = "VR ArtSpace";
    public static final String APP_SUBTITLE = "Immersive 3D Virtual Art Museum";

    public static final Path BASE_DIR = Paths.get("").toAbsolutePath();
    public static final Path ARTWORKS_PRELOADED_DIR = BASE_DIR.resolve("artworks").resolve("preloaded");
    public static final Path ARTWORKS_CUSTOM_DIR = BASE_DIR.resolve("artworks").resolve("custom");
    public static final Path MUSIC_DIR = BASE_DIR.resolve("music");
    public static final Path MUSIC_PIANO_DIR = MUSIC_DIR.resolve("piano");
    public static final Path MUSIC_AMBIENT_DIR = MUSIC_DIR.resolve("ambient");
    public static final Path MUSIC_CLASSICAL_DIR = MUSIC_DIR.resolve("classical");
    public static final Path DATABASE_DIR = BASE_DIR.resolve("database");
    public static final Path DATABASE_PATH = DATABASE_DIR.resolve("vrartspace.db");
    public static final Path CONFIG_DIR = BASE_DIR.resolve("config");

    // Audio defaults (configurable)
    public static final double DEFAULT_MUSIC_VOLUME = 0.25;
    public static final double DUCKED_MUSIC_RATIO = 0.05;
    public static final double DEFAULT_VOICE_VOLUME = 0.85;
    public static final long DUCK_FADE_MS = 400;
    public static final long RESTORE_FADE_MS = 850;

    // Proximity & 3D navigation defaults
    public static final float DEFAULT_PROXIMITY_DISTANCE = 4.2f;
    public static final long PROXIMITY_COOLDOWN_MS = 20_000L;
    public static final float PLAYER_MOVE_SPEED = 5.5f;
    public static final float PLAYER_EYE_HEIGHT = 1.75f;
    public static final float DEFAULT_MOUSE_SENSITIVITY = 1.0f;

    private AppConfig() {
    }

    /**
     * Ensures all required application directories exist on startup.
     */
    public static void ensureDirectories() {
        Path[] dirs = {
                ARTWORKS_PRELOADED_DIR,
                ARTWORKS_CUSTOM_DIR,
                MUSIC_PIANO_DIR,
                MUSIC_AMBIENT_DIR,
                MUSIC_CLASSICAL_DIR,
                DATABASE_DIR,
                CONFIG_DIR
        };
        for (Path dir : dirs) {
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                System.err.println("Warning: Could not create directory " + dir + ": " + e.getMessage());
            }
        }
    }

    /**
     * Resolves a stored relative path (or returns as-is if already absolute and valid).
     */
    public static Path resolvePath(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        Path p = Paths.get(storedPath);
        if (p.isAbsolute()) {
            return p;
        }
        return BASE_DIR.resolve(p).normalize();
    }

    /**
     * Converts a path inside BASE_DIR to a portable relative path string using forward slashes.
     */
    public static String toRelativePath(Path path) {
        if (path == null) {
            return "";
        }
        Path abs = path.toAbsolutePath().normalize();
        if (abs.startsWith(BASE_DIR)) {
            return BASE_DIR.relativize(abs).toString().replace('\\', '/');
        }
        return abs.toString().replace('\\', '/');
    }
}
