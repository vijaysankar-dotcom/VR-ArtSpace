package vrartspace.database;

import vrartspace.artwork.Painting;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for painting CRUD, search, and statistics.
 */
public class PaintingDAO {

    public List<Painting> findAll() {
        String sql = "SELECT * FROM paintings ORDER BY room_id ASC, is_preloaded DESC, id ASC";
        List<Painting> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error loading paintings: " + e.getMessage());
        }
        return list;
    }

    public List<Painting> findByRoom(int roomId) {
        String sql = "SELECT * FROM paintings WHERE room_id = ? ORDER BY is_preloaded DESC, id ASC";
        List<Painting> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading paintings for room " + roomId + ": " + e.getMessage());
        }
        return list;
    }

    public List<Painting> search(String query, Integer roomId) {
        StringBuilder sql = new StringBuilder("SELECT * FROM paintings WHERE 1=1");
        boolean hasQuery = query != null && !query.isBlank();
        if (hasQuery) {
            sql.append(" AND (LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(art_movement) LIKE ?)");
        }
        if (roomId != null && roomId > 0) {
            sql.append(" AND room_id = ?");
        }
        sql.append(" ORDER BY room_id ASC, id ASC");

        List<Painting> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasQuery) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (roomId != null && roomId > 0) {
                ps.setInt(idx, roomId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error searching paintings: " + e.getMessage());
        }
        return list;
    }

    public Optional<Painting> findById(int id) {
        String sql = "SELECT * FROM paintings WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error finding painting by id: " + e.getMessage());
        }
        return Optional.empty();
    }

    public boolean existsByTitleAndArtist(String title, String artist, Integer excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM paintings WHERE LOWER(title) = LOWER(?) AND LOWER(artist) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM paintings WHERE LOWER(title) = LOWER(?) AND LOWER(artist) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title.trim());
            ps.setString(2, artist.trim());
            if (excludeId != null) {
                ps.setInt(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public Painting insert(Painting painting) throws SQLException {
        String sql = """
            INSERT INTO paintings (
                title, artist, year, art_movement, description, historical_info,
                interesting_facts, image_path, room_id, is_preloaded, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        String now = LocalDateTime.now().toString();
        painting.setCreatedAt(now);
        painting.setUpdatedAt(now);

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, painting.getTitle());
            ps.setString(2, painting.getArtist());
            ps.setString(3, painting.getYear());
            ps.setString(4, painting.getArtMovement());
            ps.setString(5, painting.getDescription());
            ps.setString(6, painting.getHistoricalInfo());
            ps.setString(7, painting.getInterestingFacts());
            ps.setString(8, painting.getImagePath());
            ps.setInt(9, painting.getRoomId());
            ps.setInt(10, painting.isPreloaded() ? 1 : 0);
            ps.setString(11, now);
            ps.setString(12, now);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    painting.setId(keys.getInt(1));
                }
            }
        }
        return painting;
    }

    public void update(Painting painting) throws SQLException {
        String sql = """
            UPDATE paintings
            SET title = ?, artist = ?, year = ?, art_movement = ?, description = ?,
                historical_info = ?, interesting_facts = ?, image_path = ?,
                room_id = ?, updated_at = ?
            WHERE id = ?
        """;
        String now = LocalDateTime.now().toString();
        painting.setUpdatedAt(now);

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, painting.getTitle());
            ps.setString(2, painting.getArtist());
            ps.setString(3, painting.getYear());
            ps.setString(4, painting.getArtMovement());
            ps.setString(5, painting.getDescription());
            ps.setString(6, painting.getHistoricalInfo());
            ps.setString(7, painting.getInterestingFacts());
            ps.setString(8, painting.getImagePath());
            ps.setInt(9, painting.getRoomId());
            ps.setString(10, now);
            ps.setInt(11, painting.getId());
            ps.executeUpdate();
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM paintings WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countTotal() {
        return countQuery("SELECT COUNT(*) FROM paintings");
    }

    public int countPreloaded() {
        return countQuery("SELECT COUNT(*) FROM paintings WHERE is_preloaded = 1");
    }

    public int countCustom() {
        return countQuery("SELECT COUNT(*) FROM paintings WHERE is_preloaded = 0");
    }

    public int countByImagePath(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM paintings WHERE image_path = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, imagePath);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            return 0;
        }
    }

    private int countQuery(String sql) {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    private Painting mapRow(ResultSet rs) throws SQLException {
        Painting p = new Painting();
        p.setId(rs.getInt("id"));
        p.setTitle(rs.getString("title"));
        p.setArtist(rs.getString("artist"));
        p.setYear(rs.getString("year"));
        p.setArtMovement(rs.getString("art_movement"));
        p.setDescription(rs.getString("description"));
        p.setHistoricalInfo(rs.getString("historical_info"));
        p.setInterestingFacts(rs.getString("interesting_facts"));
        p.setImagePath(rs.getString("image_path"));
        p.setRoomId(rs.getInt("room_id"));
        p.setPreloaded(rs.getInt("is_preloaded") == 1);
        p.setCreatedAt(rs.getString("created_at"));
        p.setUpdatedAt(rs.getString("updated_at"));
        return p;
    }
}
