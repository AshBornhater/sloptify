package sloptify.dao;

import sloptify.config.DatabaseConfig;
import sloptify.model.Track;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Data access object for track operations
public class TrackDAO {

    public List<Track> findAll() throws SQLException {
        String sql = "SELECT id, title, artist, album, file_path, duration_seconds, play_count "
                + "FROM tracks ORDER BY title ASC";
        List<Track> tracks = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tracks.add(mapRow(rs));
            }
        }
        return tracks;
    }

    public List<Track> search(String query) throws SQLException {
        String sql = "SELECT id, title, artist, album, file_path, duration_seconds, play_count "
                + "FROM tracks WHERE LOWER(title) LIKE ? OR LOWER(artist) LIKE ? OR LOWER(album) LIKE ? "
                + "ORDER BY title ASC";
        String pattern = "%" + query.toLowerCase().trim() + "%";
        List<Track> tracks = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tracks.add(mapRow(rs));
                }
            }
        }
        return tracks;
    }

    public Track insert(Track track) throws SQLException {
        String sql = "INSERT INTO tracks (title, artist, album, file_path, duration_seconds, play_count) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, track.getTitle());
                ps.setString(2, track.getArtist());
                ps.setString(3, track.getAlbum());
                ps.setString(4, track.getFilePath());
                ps.setInt(5, track.getDurationSeconds());
                ps.setInt(6, track.getPlayCount());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        track.setId(keys.getInt(1));
                    }
                }
                conn.commit();
                return track;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // Batch insert tracks while ignoring duplicates
    public int insertBatchIgnoreDuplicates(List<Track> tracks) throws SQLException {
        if (tracks.isEmpty()) {
            return 0;
        }
        String sql = "INSERT IGNORE INTO tracks (title, artist, album, file_path, duration_seconds, play_count) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        int inserted = 0;

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Track t : tracks) {
                    ps.setString(1, t.getTitle());
                    ps.setString(2, t.getArtist());
                    ps.setString(3, t.getAlbum());
                    ps.setString(4, t.getFilePath());
                    ps.setInt(5, t.getDurationSeconds());
                    ps.setInt(6, t.getPlayCount());
                    ps.addBatch();
                }
                int[] counts = ps.executeBatch();
                for (int c : counts) {
                    if (c > 0) {
                        inserted += c;
                    }
                }
                conn.commit();
                return inserted;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void update(Track track) throws SQLException {
        String sql = "UPDATE tracks SET title = ?, artist = ?, album = ?, file_path = ?, duration_seconds = ? "
                + "WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, track.getTitle());
                ps.setString(2, track.getArtist());
                ps.setString(3, track.getAlbum());
                ps.setString(4, track.getFilePath());
                ps.setInt(5, track.getDurationSeconds());
                ps.setInt(6, track.getId());
                ps.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void delete(int trackId) throws SQLException {
        String deletePlaylistRefs = "DELETE FROM playlist_tracks WHERE track_id = ?";
        String deleteTrack = "DELETE FROM tracks WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psRef = conn.prepareStatement(deletePlaylistRefs);
                 PreparedStatement psTrack = conn.prepareStatement(deleteTrack)) {
                psRef.setInt(1, trackId);
                psRef.executeUpdate();

                psTrack.setInt(1, trackId);
                psTrack.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void incrementPlayCount(int trackId) throws SQLException {
        String sql = "UPDATE tracks SET play_count = play_count + 1 WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, trackId);
            ps.executeUpdate();
        }
    }

    private Track mapRow(ResultSet rs) throws SQLException {
        return new Track(
                rs.getInt("id"),
                rs.getString("title"),
                rs.getString("artist"),
                rs.getString("album"),
                rs.getString("file_path"),
                rs.getInt("duration_seconds"),
                rs.getInt("play_count")
        );
    }
}
