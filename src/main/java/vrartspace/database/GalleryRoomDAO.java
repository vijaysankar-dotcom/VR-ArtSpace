package vrartspace.database;

import vrartspace.museum.GalleryRoom;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for gallery rooms.
 */
public class GalleryRoomDAO {

    public List<GalleryRoom> findAll() {
        String sql = "SELECT * FROM gallery_rooms ORDER BY room_id ASC";
        List<GalleryRoom> rooms = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rooms.add(new GalleryRoom(
                        rs.getInt("room_id"),
                        rs.getString("room_name"),
                        rs.getString("description"),
                        rs.getString("room_type"),
                        rs.getString("music_path")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Error loading gallery rooms: " + e.getMessage());
        }
        return rooms;
    }

    public int countRooms() {
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM gallery_rooms")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }
}
