# Sloptify

[![Language](https://img.shields.io/badge/LANGUAGE-JAVA%2017-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Interface](https://img.shields.io/badge/INTERFACE-JAVA%20SWING-E52424?style=for-the-badge&logo=java&logoColor=white)](#features)
[![Database](https://img.shields.io/badge/DATABASE-MYSQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](#database-schema)
[![Audio](https://img.shields.io/badge/AUDIO-MP3%20%7C%20WAV-6DB33F?style=for-the-badge&logo=youtubemusic&logoColor=white)](#features)
[![Application](https://img.shields.io/badge/APPLICATION-DESKTOP%20PLAYER-E52424?style=for-the-badge&logo=windows&logoColor=white)](#overview)
[![Architecture](https://img.shields.io/badge/ARCHITECTURE-OOP-8250DF?style=for-the-badge)](#object-oriented-design)
[![Build](https://img.shields.io/badge/BUILD-JDK%2017%2B-007396?style=for-the-badge&logo=openjdk&logoColor=white)](#requirements)

Sloptify is a desktop music player built with Java 17, Java Swing, and MySQL as the final project for the Object Oriented Programming course.

**Author:** Lalu Muhammad Izza Abda Maulana  
**Student ID:** F1D02510067

## Overview

Sloptify lets you scan any local music folder, organize tracks into playlists, manage an active playback queue, and play local audio files without freezing the user interface. It starts with an empty library so you can point it to whichever folder holds your music, rather than locking you into one hardcoded directory.

When a MySQL or MariaDB server is running, Sloptify stores track metadata, play counts, and playlists in the `music_player_db` database. If the database is offline, the app switches to local mode so you can still scan folders and play music, and you can reconnect anytime using the Retry button in the sidebar.

## Screenshots

<div align="center">

### 1. Main library view and player bar
<img src="images/ss1.png" alt="Main library view and player bar" width="720"/>

---

### 2. Playback queue and playlist management
<img src="images/ss2.png" alt="Playback queue and playlist management" width="720"/>

---

### 3. Add or edit track dialog
<img src="images/ss3.png" alt="Add or edit track dialog" width="400"/>

---

</div>

## Features

- Folder scanning and track management: scan any directory for `.mp3` and `.wav` files, or add, edit, and delete individual tracks through a modal form.
- Audio playback: play, pause, resume, seek, adjust volume, mute, skip forward or backward, shuffle, and repeat.
- Format support: decodes standard MP3 frames through JLayer, plays WAV files through Java Sound, and handles MP4/M4A audio containers (including `.mp3` files wrapped in MP4 containers) or fallback MP3 streams through Windows `MediaPlayer`.
- Clean shutdown: stops active audio lines and terminates any child media host process automatically when you close the window or exit from the terminal.
- Live search and queue: filter tracks by title, artist, or album in real time, and manage the Up Next queue.
- Persistent playlists: create and delete playlists, and add or remove tracks with JDBC transactions.
- Responsive interface: dark surfaces with red accents (`#E52424`), bold `Helvetica-BlackOblique` headings, bold `Comic Sans MS` body text, and custom `Graphics2D` vector icons.

## Project structure

```text
musicPlayer/         
├── lib/
│   ├── jlayer-1.0.1.jar       # MP3 decoding library
│   └── mysql-connector-j-26.10.0.jar
├── sql/
│   └── schema.sql             # MySQL schema for tracks, playlists, and playlist_tracks
├── src/
│   └── sloptify/
│       ├── Main.java          # Application entry point and UI font defaults
│       ├── config/
│       │   └── DatabaseConfig.java
│       ├── dao/
│       │   ├── PlaylistDAO.java
│       │   └── TrackDAO.java
│       ├── model/
│       │   ├── Playlist.java
│       │   └── Track.java
│       ├── service/
│       │   ├── AsyncTaskRunner.java
│       │   └── AudioPlayerService.java
│       └── ui/
│           ├── Icons.java
│           ├── LibraryPanel.java
│           ├── MainFrame.java
│           ├── PlayerBarPanel.java
│           ├── QueuePanel.java
│           ├── SidebarPanel.java
│           ├── Theme.java
│           └── TrackDialog.java
├── bin/                       # Compiled .class files (bin/sloptify/...)
└── run.bat                    # Windows compile and launch script
```

## Object-oriented design

The codebase separates responsibilities across five packages under `src/sloptify/`:

1. `model`: `Track` and `Playlist` hold domain data and helper methods such as filename parsing (`Artist - Title`) and duration formatting.
2. `config`: `DatabaseConfig` centralizes JDBC connection settings and initializes the database schema if it does not exist yet.
3. `dao`: `TrackDAO` and `PlaylistDAO` isolate SQL queries, `PreparedStatement` parameters, `ResultSet` mapping, and manual transactions (`setAutoCommit(false)`, `commit()`, `rollback()`).
4. `service`: `AudioPlayerService` handles multi-format audio playback on background threads, while `AsyncTaskRunner` runs database work off the Swing Event Dispatch Thread and returns results via `SwingUtilities.invokeLater()`.
5. `ui`: Swing panels (`MainFrame`, `SidebarPanel`, `LibraryPanel`, `QueuePanel`, `PlayerBarPanel`, `TrackDialog`) communicate through callbacks and listeners (`AudioPlayerService.PlaybackListener`), keeping UI components decoupled from raw SQL and audio decoding.

## Database schema

The schema in [sql/schema.sql](sql/schema.sql) defines three tables in `music_player_db`:

- `tracks`: stores `id`, `title`, `artist`, `album`, `file_path` (unique), `duration_seconds`, `play_count`, and `created_at`.
- `playlists`: stores `id`, `name` (unique), `description`, and `created_at`.
- `playlist_tracks`: junction table linking `playlist_id` and `track_id` with `position` and cascading deletes.

## Requirements

- Java Development Kit (JDK) 17 or newer
- Windows (required only for the optional `PresentationCore` / `MediaPlayer` fallback used on MP4/M4A containers)
- MySQL or MariaDB server (optional; the player works in local mode without it)

## How to compile and run

### Using run.bat (Windows)

Run the batch script from the project root:

```bat
run.bat
```

### Manual compile and run (CMD)

1. Compile all Java sources into `bin/`:

```bat
dir /s /b src\*.java > sources.txt && javac -encoding UTF-8 -cp "lib\*" -d bin @sources.txt && del sources.txt
```

2. Run the application:

```bat
java -cp "bin;lib\*" sloptify.Main
```

### Custom database configuration

By default, `DatabaseConfig` connects to `localhost:3306`, database `music_player_db`, user `root`, and an empty password. You can override these with JVM system properties:

```bat
java -Ddb.host=localhost -Ddb.port=3306 -Ddb.name=music_player_db -Ddb.user=root -Ddb.password=yourpass -cp "bin;lib\*" sloptify.Main
```
