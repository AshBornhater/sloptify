-- MySQL / MariaDB Schema for Minimalist Music Player
CREATE DATABASE IF NOT EXISTS music_player_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE music_player_db;

CREATE TABLE IF NOT EXISTS tracks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    artist VARCHAR(255) NOT NULL DEFAULT 'Unknown Artist',
    album VARCHAR(255) NOT NULL DEFAULT 'Single',
    file_path VARCHAR(1024) NOT NULL,
    duration_seconds INT NOT NULL DEFAULT 0,
    play_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_file_path (file_path(512))
);

CREATE TABLE IF NOT EXISTS playlists (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(500) DEFAULT '',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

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
);
