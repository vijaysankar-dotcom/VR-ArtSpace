package vrartspace.artwork;

import vrartspace.config.AppConfig;
import vrartspace.database.PaintingDAO;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages the active painting collection, database synchronization,
 * dynamic refresh notifications to the 3D museum, and graceful fallback artwork rendering.
 */
public class PaintingManager {

    private final PaintingDAO paintingDAO;
    private final List<Painting> cachedPaintings = new CopyOnWriteArrayList<>();
    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();

    public PaintingManager(PaintingDAO paintingDAO) {
        this.paintingDAO = paintingDAO;
        reloadFromDatabase();
    }

    public void reloadFromDatabase() {
        List<Painting> fresh = paintingDAO.findAll();
        cachedPaintings.clear();
        cachedPaintings.addAll(fresh);
        notifyListeners();
    }

    public List<Painting> getAllPaintings() {
        return Collections.unmodifiableList(new ArrayList<>(cachedPaintings));
    }

    public List<Painting> getPaintingsForRoom(int roomId) {
        List<Painting> result = new ArrayList<>();
        for (Painting p : cachedPaintings) {
            if (p.getRoomId() == roomId) {
                result.add(p);
            }
        }
        return result;
    }

    public Painting addPainting(Painting painting) throws SQLException {
        Painting inserted = paintingDAO.insert(painting);
        reloadFromDatabase();
        return inserted;
    }

    public void updatePainting(Painting painting) throws SQLException {
        paintingDAO.update(painting);
        reloadFromDatabase();
    }

    public boolean deletePainting(Painting painting) throws SQLException {
        if (painting == null) {
            return false;
        }
        String imagePath = painting.getImagePath();
        boolean deleted = paintingDAO.deleteById(painting.getId());
        if (deleted && !painting.isPreloaded() && imagePath != null && !imagePath.isBlank()) {
            // Only remove custom image file if no other painting references it
            if (paintingDAO.countByImagePath(imagePath) == 0) {
                Path resolved = AppConfig.resolvePath(imagePath);
                if (resolved != null && resolved.toAbsolutePath().normalize()
                        .startsWith(AppConfig.ARTWORKS_CUSTOM_DIR.toAbsolutePath().normalize())) {
                    try {
                        Files.deleteIfExists(resolved);
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        reloadFromDatabase();
        return deleted;
    }

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    private void notifyListeners() {
        for (Runnable r : changeListeners) {
            try {
                r.run();
            } catch (Exception e) {
                System.err.println("Error notifying painting listener: " + e.getMessage());
            }
        }
    }

    /**
     * Loads the artwork image if present, or generates a museum-styled fallback canvas
     * so missing files never crash the 3D scene or UI.
     */
    public static LoadedArtworkImage loadOrFallbackImage(Painting painting) {
        if (painting != null && painting.getImagePath() != null && !painting.getImagePath().isBlank()) {
            Path path = AppConfig.resolvePath(painting.getImagePath());
            if (path != null && Files.exists(path) && Files.isRegularFile(path)) {
                try {
                    BufferedImage img = ImageIO.read(path.toFile());
                    if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
                        return new LoadedArtworkImage(img, false);
                    }
                } catch (IOException e) {
                    System.err.println("Failed to read artwork image " + path + ": " + e.getMessage());
                }
            }
        }
        return new LoadedArtworkImage(createFallbackCanvas(painting), true);
    }

    private static BufferedImage createFallbackCanvas(Painting painting) {
        int w = 512;
        int h = 640;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int roomId = painting != null ? painting.getRoomId() : 1;
        Color topColor = switch (roomId) {
            case 2 -> new Color(36, 58, 84);
            case 3 -> new Color(76, 46, 42);
            case 4 -> new Color(48, 66, 56);
            default -> new Color(68, 52, 40);
        };
        Color bottomColor = new Color(242, 234, 218);

        g.setPaint(new GradientPaint(0, 0, topColor, 0, h, bottomColor));
        g.fillRect(0, 0, w, h);

        // Subtle inner museum matting border
        g.setColor(new Color(185, 152, 92));
        g.drawRect(24, 24, w - 48, h - 48);
        g.drawRect(30, 30, w - 60, h - 60);

        String title = painting != null && painting.getTitle() != null ? painting.getTitle() : "Artwork";
        String artist = painting != null && painting.getArtist() != null ? painting.getArtist() : "Unknown Artist";
        String year = painting != null && painting.getYear() != null ? painting.getYear() : "";

        g.setColor(new Color(248, 244, 236));
        g.setFont(new Font("Serif", Font.BOLD, 28));
        drawCenteredWrappedText(g, title, w / 2, 210, w - 96, 36);

        g.setColor(new Color(45, 38, 32));
        g.setFont(new Font("Serif", Font.ITALIC, 22));
        drawCenteredWrappedText(g, artist, w / 2, 340, w - 96, 28);

        if (!year.isBlank()) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 16));
            drawCenteredWrappedText(g, year, w / 2, 390, w - 96, 22);
        }

        g.setColor(new Color(110, 95, 78));
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        drawCenteredWrappedText(g, "Asset preview — place image in artworks folder", w / 2, h - 68, w - 80, 18);

        g.dispose();
        return img;
    }

    private static void drawCenteredWrappedText(Graphics2D g, String text, int centerX, int startY,
                                                int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int y = startY;
        for (String word : words) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && !line.isEmpty()) {
                int x = centerX - fm.stringWidth(line.toString()) / 2;
                g.drawString(line.toString(), x, y);
                y += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            int x = centerX - fm.stringWidth(line.toString()) / 2;
            g.drawString(line.toString(), x, y);
        }
    }

    public record LoadedArtworkImage(BufferedImage image, boolean isFallback) {
    }
}
