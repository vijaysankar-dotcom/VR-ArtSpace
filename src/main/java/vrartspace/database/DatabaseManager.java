package vrartspace.database;

import vrartspace.config.AppConfig;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

/**
 * Manages SQLite database connections, schema creation, and one-time initial data seeding.
 */
public final class DatabaseManager {

    private static final String DEFAULT_JDBC_URL = "jdbc:sqlite:" + AppConfig.DATABASE_PATH.toAbsolutePath();
    private static String activeJdbcUrl = DEFAULT_JDBC_URL;

    private DatabaseManager() {
    }

    /**
     * Allows overriding the JDBC URL (primarily for isolated unit tests).
     */
    public static void setDatabasePath(Path dbPath) {
        activeJdbcUrl = "jdbc:sqlite:" + dbPath.toAbsolutePath();
    }

    public static void resetDefaultDatabasePath() {
        activeJdbcUrl = DEFAULT_JDBC_URL;
    }

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(activeJdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    /**
     * Initializes tables and seeds default rooms, preloaded masterpieces, and music entries
     * if they are not already present.
     */
    public static void initializeDatabase() {
        AppConfig.ensureDirectories();
        try (Connection conn = getConnection()) {
            createTables(conn);
            seedGalleryRooms(conn);
            seedPreloadedPaintings(conn);
            seedMusicTracks(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize VR ArtSpace database: " + e.getMessage(), e);
        }
    }

    private static void createTables(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS gallery_rooms (
                    room_id INTEGER PRIMARY KEY,
                    room_name TEXT NOT NULL,
                    description TEXT,
                    room_type TEXT NOT NULL,
                    music_path TEXT
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS paintings (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    artist TEXT NOT NULL,
                    year TEXT,
                    art_movement TEXT,
                    description TEXT,
                    historical_info TEXT,
                    interesting_facts TEXT,
                    image_path TEXT,
                    room_id INTEGER NOT NULL,
                    is_preloaded INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL,
                    FOREIGN KEY (room_id) REFERENCES gallery_rooms(room_id)
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS music_tracks (
                    track_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    track_name TEXT NOT NULL,
                    file_path TEXT NOT NULL UNIQUE,
                    room_id INTEGER,
                    enabled INTEGER NOT NULL DEFAULT 1,
                    FOREIGN KEY (room_id) REFERENCES gallery_rooms(room_id)
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS admin_users (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    created_at TEXT NOT NULL
                );
            """);
        }
    }

    private static void seedGalleryRooms(Connection conn) throws SQLException {
        if (countRows(conn, "gallery_rooms") > 0) {
            return;
        }
        String sql = "INSERT INTO gallery_rooms (room_id, room_name, description, room_type, music_path) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            insertRoom(ps, 1, "Renaissance Gallery",
                    "Masterpieces of the Italian Renaissance and Northern European Golden Age.",
                    "RENAISSANCE", "music/piano/morning_mist.wav");
            insertRoom(ps, 2, "Impressionist & Post-Impressionist Gallery",
                    "Luminous studies of light, color, and atmosphere from 19th-century masters.",
                    "IMPRESSIONIST", "music/ambient/gentle_water_reflections.wav");
            insertRoom(ps, 3, "Expressionist & Modern Art Gallery",
                    "Bold emotional works, surrealism, and iconic modern perspectives.",
                    "MODERN", "music/classical/soft_nocturne.wav");
            insertRoom(ps, 4, "Custom Exhibition Gallery",
                    "A dynamic curated hall showcasing artworks uploaded by the museum administrator.",
                    "CUSTOM", "music/piano/morning_mist.wav");
        }
    }

    private static void insertRoom(PreparedStatement ps, int id, String name, String desc, String type, String music)
            throws SQLException {
        ps.setInt(1, id);
        ps.setString(2, name);
        ps.setString(3, desc);
        ps.setString(4, type);
        ps.setString(5, music);
        ps.executeUpdate();
    }

    private static void seedPreloadedPaintings(Connection conn) throws SQLException {
        if (countRows(conn, "paintings") > 0) {
            return;
        }
        String sql = """
            INSERT INTO paintings (
                title, artist, year, art_movement, description, historical_info,
                interesting_facts, image_path, room_id, is_preloaded, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
        """;
        String now = LocalDateTime.now().toString();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // Room 1: Renaissance Gallery
            insertPainting(ps, "Mona Lisa", "Leonardo da Vinci", "c. 1503–1519", "High Renaissance",
                    "A half-length portrait celebrated for the subject's enigmatic expression, delicate sfumato shading, and serene atmospheric landscape.",
                    "Commissioned in Florence as a portrait of Lisa Gherardini, Leonardo carried the painting with him to France where it entered the royal collection.",
                    "Its fame surged worldwide after its 1911 theft from the Louvre and subsequent recovery two years later.",
                    "artworks/preloaded/mona_lisa.jpg", 1, now);

            insertPainting(ps, "The Last Supper", "Leonardo da Vinci", "1495–1498", "High Renaissance",
                    "A dramatic mural capturing the exact moment Jesus announces that one of his twelve apostles will betray him, arranged in balanced groups of three.",
                    "Painted on the refectory wall of the Convent of Santa Maria delle Grazie in Milan using an experimental tempera-on-dry-plaster technique.",
                    "Leonardo used linear perspective so all architectural lines converge directly behind the central figure of Christ.",
                    "artworks/preloaded/the_last_supper.jpg", 1, now);

            insertPainting(ps, "The Birth of Venus", "Sandro Botticelli", "c. 1484–1486", "Early Renaissance",
                    "Depicts the goddess Venus arriving at the shore upon a giant scallop shell, blown by Zephyr as a Hora prepares to cloak her.",
                    "Painted for the Medici family in Florence, it revived classical mythological subjects on a monumental canvas scale.",
                    "Botticelli emphasized graceful flowing lines and idealized beauty rather than strict anatomical realism.",
                    "artworks/preloaded/birth_of_venus.jpg", 1, now);

            insertPainting(ps, "Girl with a Pearl Earring", "Johannes Vermeer", "c. 1665", "Dutch Golden Age",
                    "An intimate tronie of a young woman turning over her shoulder, wearing an exotic blue-and-gold turban and a luminous pearl earring.",
                    "Created in Delft during the Dutch Golden Age, Vermeer mastered the subtle interplay of soft window light on skin and fabric.",
                    "Often called the 'Mona Lisa of the North', the pearl itself is rendered with just two deft brushstrokes of white paint.",
                    "artworks/preloaded/girl_with_a_pearl_earring.jpg", 1, now);

            // Room 2: Impressionist & Post-Impressionist Gallery
            insertPainting(ps, "The Starry Night", "Vincent van Gogh", "1889", "Post-Impressionism",
                    "A swirling, luminous night sky filled with radiant stars and a crescent moon above a quiet village and tall dark cypress tree.",
                    "Painted from memory during Van Gogh's stay at the Saint-Paul-de-Mausole asylum in Saint-Rémy-de-Provence, France.",
                    "Despite its energetic brushwork, the composition balances turbulent skies with a calm, grounded village below.",
                    "artworks/preloaded/starry_night.jpg", 2, now);

            insertPainting(ps, "Water Lilies", "Claude Monet", "c. 1914–1926", "Impressionism",
                    "A tranquil contemplation of floating lily pads, weeping willow reflections, and shifting daylight across Monet's water garden.",
                    "Part of a monumental series of roughly 250 oil paintings created at Monet's home in Giverny during the final decades of his life.",
                    "By removing the horizon line, Monet invites viewers to feel immersed directly within the surface of the pond.",
                    "artworks/preloaded/water_lilies.jpg", 2, now);

            insertPainting(ps, "Impression, Sunrise", "Claude Monet", "1872", "Impressionism",
                    "A misty morning view of the port of Le Havre, where an orange sun casts shimmering reflections across calm harbor waters.",
                    "Exhibited in 1874 at the first independent exhibition in Paris, inspiring a critic to coin the term 'Impressionism'.",
                    "Monet painted the scene rapidly from his hotel window to capture the fleeting quality of dawn light.",
                    "artworks/preloaded/impression_sunrise.jpg", 2, now);

            // Room 3: Expressionist & Modern Art Gallery
            insertPainting(ps, "The Scream", "Edvard Munch", "1893", "Expressionism",
                    "An agonized figure standing on a bridge beneath a blazing red-orange sky, hands pressed to its face as the landscape seems to echo a cry.",
                    "Inspired by a walk at sunset in Oslo where Munch felt 'an infinite scream passing through nature'.",
                    "Munch created four versions of the composition in paint, pastel, and tempera, making it one of modern art's most recognizable icons.",
                    "artworks/preloaded/the_scream.jpg", 3, now);

            insertPainting(ps, "The Persistence of Memory", "Salvador Dalí", "1931", "Surrealism",
                    "Soft, melting pocket watches draped across a barren Catalonian landscape, questioning the rigidity of time and human memory.",
                    "Completed when Dalí was only twenty-seven, it quickly became the quintessential emblem of the Surrealist movement.",
                    "The distant cliffs depict Cap de Creus, Dalí's beloved coastal homeland in northeastern Spain.",
                    "artworks/preloaded/persistence_of_memory.jpg", 3, now);

            insertPainting(ps, "The Great Wave off Kanagawa", "Katsushika Hokusai", "c. 1831", "Ukiyo-e",
                    "A towering cresting ocean wave threatens three slender boats while Mount Fuji stands serenely framed in the background.",
                    "The opening print of Hokusai's celebrated series 'Thirty-Six Views of Mount Fuji', created when the artist was around seventy.",
                    "The vivid deep blues were achieved using Prussian blue, a newly imported pigment in Edo-period Japan.",
                    "artworks/preloaded/great_wave.jpg", 3, now);
        }
    }

    private static void insertPainting(PreparedStatement ps, String title, String artist, String year,
                                       String movement, String desc, String history, String facts,
                                       String imagePath, int roomId, String now) throws SQLException {
        ps.setString(1, title);
        ps.setString(2, artist);
        ps.setString(3, year);
        ps.setString(4, movement);
        ps.setString(5, desc);
        ps.setString(6, history);
        ps.setString(7, facts);
        ps.setString(8, imagePath);
        ps.setInt(9, roomId);
        ps.setString(10, now);
        ps.setString(11, now);
        ps.executeUpdate();
    }

    private static void seedMusicTracks(Connection conn) throws SQLException {
        if (countRows(conn, "music_tracks") > 0) {
            return;
        }
        String sql = "INSERT INTO music_tracks (track_name, file_path, room_id, enabled) VALUES (?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            insertTrack(ps, "Morning Mist in the Gallery (Soft Piano)", "music/piano/morning_mist.wav", 1);
            insertTrack(ps, "Gentle Water Reflections (Ambient)", "music/ambient/gentle_water_reflections.wav", 2);
            insertTrack(ps, "Soft Nocturne in C (Classical)", "music/classical/soft_nocturne.wav", 3);
        }
    }

    private static void insertTrack(PreparedStatement ps, String name, String path, int roomId) throws SQLException {
        ps.setString(1, name);
        ps.setString(2, path);
        ps.setInt(3, roomId);
        ps.executeUpdate();
    }

    private static int countRows(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
