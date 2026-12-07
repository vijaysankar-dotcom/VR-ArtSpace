package vrartspace.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for museum background music tracks.
 */
public class MusicDAO {

    public record MusicTrack(int trackId, String trackName, String filePath, Integer roomId, boolean enabled) {
        @Override
        public String toString() {
            return trackName;
        }
    }

    public List<MusicTrack> findEnabledTracks() {
        String sql = "SELECT * FROM music_tracks WHERE enabled = 1 ORDER BY track_id ASC";
        List<MusicTrack> tracks = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int rid = rs.getInt("room_id");
                tracks.add(new MusicTrack(
                        rs.getInt("track_id"),
                        rs.getString("track_name"),
                        rs.getString("file_path"),
                        rs.wasNull() ? null : rid,
                        rs.getInt("enabled") == 1
                ));
            }
        } catch (SQLException e) {
            System.err.println("Error loading music tracks: " + e.getMessage());
        }
        return tracks;
    }
}
