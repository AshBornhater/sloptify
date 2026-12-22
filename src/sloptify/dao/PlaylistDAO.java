package sloptify.dao;

import sloptify.config.DatabaseConfig;
import sloptify.model.Playlist;
import sloptify.model.Track;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Data access object for playlist operations
public class PlaylistDAO {

    public List<Playlist> findAll() throws SQLException {
        String sql = "SELECT p.id, p.name, p.description, COUNT(pt.track_id) AS track_count "
                + "FROM playlists p "
                + "LEFT JOIN playlist_tracks pt ON p.id = pt.playlist_id "
                + "GROUP BY p.id, p.name, p.description "
                + "ORDER BY p.name ASC";
        List<Playlist> playlists = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                playlists.add(new Playlist(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getInt("track_count")
                ));
            }
        }
        return playlists;
    }

    public Playlist create(String name, String description) throws SQLException {
        String sql = "INSERT INTO playlists (name, description) VALUES (?, ?)";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name.trim());
                ps.setString(2, description == null ? "" : description.trim());
                ps.executeUpdate();

                int id = 0;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        id = keys.getInt(1);
                    }
                }
                conn.commit();
                return new Playlist(id, name.trim(), description == null ? "" : description.trim(), 0);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void delete(int playlistId) throws SQLException {
        String deleteItems = "DELETE FROM playlist_tracks WHERE playlist_id = ?";
        String deletePlaylist = "DELETE FROM playlists WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psItems = conn.prepareStatement(deleteItems);
                 PreparedStatement psPlaylist = conn.prepareStatement(deletePlaylist)) {
                psItems.setInt(1, playlistId);
                psItems.executeUpdate();

                psPlaylist.setInt(1, playlistId);
                psPlaylist.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Track> getTracks(int playlistId) throws SQLException {
        String sql = "SELECT t.id, t.title, t.artist, t.album, t.file_path, t.duration_seconds, t.play_count "
                + "FROM tracks t "
                + "INNER JOIN playlist_tracks pt ON t.id = pt.track_id "
                + "WHERE pt.playlist_id = ? "
                + "ORDER BY pt.position ASC, pt.added_at ASC";
        List<Track> tracks = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playlistId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tracks.add(new Track(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("artist"),
                            rs.getString("album"),
                            rs.getString("file_path"),
                            rs.getInt("duration_seconds"),
                            rs.getInt("play_count")
                    ));
                }
            }
        }
        return tracks;
    }

    public void addTrack(int playlistId, int trackId) throws SQLException {
        String nextPosSql = "SELECT COALESCE(MAX(position), 0) + 1 AS next_pos FROM playlist_tracks WHERE playlist_id = ?";
        String insertSql = "INSERT IGNORE INTO playlist_tracks (playlist_id, track_id, position) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int nextPos = 1;
                try (PreparedStatement psPos = conn.prepareStatement(nextPosSql)) {
                    psPos.setInt(1, playlistId);
                    try (ResultSet rs = psPos.executeQuery()) {
                        if (rs.next()) {
                            nextPos = rs.getInt("next_pos");
                        }
                    }
                }

                try (PreparedStatement psInsert = conn.prepareStatement(insertSql)) {
                    psInsert.setInt(1, playlistId);
                    psInsert.setInt(2, trackId);
                    psInsert.setInt(3, nextPos);
                    psInsert.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void removeTrack(int playlistId, int trackId) throws SQLException {
        String sql = "DELETE FROM playlist_tracks WHERE playlist_id = ? AND track_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playlistId);
            ps.setInt(2, trackId);
            ps.executeUpdate();
        }
    }
}
