package sloptify.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Manages JDBC connections and schema setup
public final class DatabaseConfig {
    private static final String HOST = System.getProperty("db.host", "localhost");
    private static final String PORT = System.getProperty("db.port", "3306");
    private static final String DB_NAME = System.getProperty("db.name", "music_player_db");
    private static final String USER = System.getProperty("db.user", "root");
    private static final String PASSWORD = System.getProperty("db.password", "");

    private static final String SERVER_URL = String.format(
            "jdbc:mysql://%s:%s/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=2500",
            HOST, PORT);

    private static final String DB_URL = String.format(
            "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=2500",
            HOST, PORT, DB_NAME);

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL Connector/J driver not found in classpath.", e);
        }
    }

    private DatabaseConfig() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASSWORD);
    }

    // Create database and tables if missing
    public static void initializeDatabase() throws SQLException {
        try (Connection serverConn = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
             Statement stmt = serverConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS tracks (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        title VARCHAR(255) NOT NULL,
                        artist VARCHAR(255) NOT NULL DEFAULT 'Unknown Artist',
                        album VARCHAR(255) NOT NULL DEFAULT 'Local Library',
                        file_path VARCHAR(1024) NOT NULL,
                        duration_seconds INT NOT NULL DEFAULT 0,
                        play_count INT NOT NULL DEFAULT 0,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY uq_file_path (file_path(512))
                    )
                    """);

            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS playlists (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(150) NOT NULL UNIQUE,
                        description VARCHAR(500) DEFAULT '',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS playlist_tracks (
                        playlist_id INT NOT NULL,
                        track_id INT NOT NULL,
                        position INT NOT NULL DEFAULT 0,
                        added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (playlist_id, track_id),
                        CONSTRAINT fk_pt_playlist FOREIGN KEY (playlist_id)
                            REFERENCES playlists(id) ON DELETE CASCADE,
                        CONSTRAINT fk_pt_track FOREIGN KEY (track_id)
                            REFERENCES tracks(id) ON DELETE CASCADE
                    )
                    """);
        }
    }
}
