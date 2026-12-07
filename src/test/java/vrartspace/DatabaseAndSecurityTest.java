package vrartspace;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vrartspace.artwork.Painting;
import vrartspace.database.AdminDAO;
import vrartspace.database.DatabaseManager;
import vrartspace.database.GalleryRoomDAO;
import vrartspace.database.PaintingDAO;
import vrartspace.security.FileValidation;
import vrartspace.security.PasswordManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseAndSecurityTest {

    @Test
    void databaseSeedsOnceAndSupportsPaintingCrud(@TempDir Path tempDir) throws SQLException {
        Path dbFile = tempDir.resolve("test_vrartspace.db");
        DatabaseManager.setDatabasePath(dbFile);
        try {
            DatabaseManager.initializeDatabase();
            DatabaseManager.initializeDatabase(); // Re-init should not duplicate

            PaintingDAO paintingDAO = new PaintingDAO();
            GalleryRoomDAO roomDAO = new GalleryRoomDAO();
            AdminDAO adminDAO = new AdminDAO();

            assertEquals(4, roomDAO.countRooms());
            assertEquals(10, paintingDAO.countPreloaded());
            assertEquals(10, paintingDAO.countTotal());

            // Insert custom painting
            Painting custom = new Painting(0, "Test Canvas", "Test Artist", "2026", "Contemporary",
                    "A test painting description.", "History.", "Fact.", "artworks/custom/test.png", 4, false);
            Painting saved = paintingDAO.insert(custom);
            assertTrue(saved.getId() > 0);
            assertEquals(1, paintingDAO.countCustom());

            // Search
            List<Painting> found = paintingDAO.search("Test Canvas", 4);
            assertEquals(1, found.size());

            // Update
            saved.setTitle("Updated Canvas");
            paintingDAO.update(saved);
            assertEquals("Updated Canvas", paintingDAO.findById(saved.getId()).orElseThrow().getTitle());

            // Delete
            assertTrue(paintingDAO.deleteById(saved.getId()));
            assertEquals(0, paintingDAO.countCustom());

            // Admin PBKDF2 authentication
            assertFalse(adminDAO.hasAnyAdmin());
            adminDAO.createAdmin("curator", "MuseumPass123");
            assertTrue(adminDAO.hasAnyAdmin());
            assertTrue(adminDAO.authenticate("curator", "MuseumPass123"));
            assertFalse(adminDAO.authenticate("curator", "WrongPass"));
        } finally {
            DatabaseManager.resetDefaultDatabasePath();
        }
    }

    @Test
    void passwordManagerHashesWithSaltAndVerifies() {
        String h1 = PasswordManager.hashPassword("SecretMuseum1");
        String h2 = PasswordManager.hashPassword("SecretMuseum1");
        assertNotEquals(h1, h2);
        assertTrue(PasswordManager.verifyPassword("SecretMuseum1", h1));
        assertFalse(PasswordManager.verifyPassword("Wrong", h1));
    }

    @Test
    void fileValidationRejectsUnsupportedExtensions(@TempDir Path tempDir) throws Exception {
        Path txt = tempDir.resolve("not_an_image.txt");
        Files.writeString(txt, "hello");
        assertFalse(FileValidation.validateImageFile(txt).valid());

        Path png = tempDir.resolve("valid.png");
        Files.write(png, new byte[]{1, 2, 3, 4});
        assertTrue(FileValidation.validateImageFile(png).valid());
    }
}
