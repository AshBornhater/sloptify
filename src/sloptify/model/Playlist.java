package sloptify.model;

// Represents a user playlist in MySQL
public class Playlist {
    private int id;
    private String name;
    private String description;
    private int trackCount;

    public Playlist() {
    }

    public Playlist(int id, String name, String description, int trackCount) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.trackCount = trackCount;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getTrackCount() {
        return trackCount;
    }

    public void setTrackCount(int trackCount) {
        this.trackCount = trackCount;
    }

    @Override
    public String toString() {
        return name;
    }
}
