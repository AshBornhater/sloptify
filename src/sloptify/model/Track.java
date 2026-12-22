package sloptify.model;

import java.io.File;

// Represents an audio track in library
public class Track {
    private int id;
    private String title;
    private String artist;
    private String album;
    private String filePath;
    private int durationSeconds;
    private int playCount;

    public Track() {
    }

    public Track(int id, String title, String artist, String album, String filePath, int durationSeconds, int playCount) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.filePath = filePath;
        this.durationSeconds = durationSeconds;
        this.playCount = playCount;
    }

    // Parse track metadata from audio filename
    public static Track fromFile(File file, int durationSeconds) {
        String name = file.getName();
        int dotIndex = name.lastIndexOf('.');
        String baseName = (dotIndex > 0) ? name.substring(0, dotIndex) : name;

        String artist = "Unknown Artist";
        String title = baseName.trim();

        int sepIndex = baseName.indexOf(" - ");
        if (sepIndex > 0 && sepIndex + 3 < baseName.length()) {
            artist = baseName.substring(0, sepIndex).trim();
            title = baseName.substring(sepIndex + 3).trim();
        }

        return new Track(0, title, artist, "Local Library", file.getAbsolutePath(), durationSeconds, 0);
    }

    public static String formatDuration(int totalSeconds) {
        if (totalSeconds <= 0) {
            return "0:00";
        }
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%d:%02d", mins, secs);
    }

    public String getFormattedDuration() {
        return formatDuration(durationSeconds);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public int getPlayCount() {
        return playCount;
    }

    public void setPlayCount(int playCount) {
        this.playCount = playCount;
    }

    @Override
    public String toString() {
        return title + " — " + artist;
    }
}
