package sloptify.ui;

import sloptify.config.DatabaseConfig;
import sloptify.dao.PlaylistDAO;
import sloptify.dao.TrackDAO;
import sloptify.model.Playlist;
import sloptify.model.Track;
import sloptify.service.AsyncTaskRunner;
import sloptify.service.AudioPlayerService;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Main window coordinating views and playback
public class MainFrame extends JFrame implements AudioPlayerService.PlaybackListener {

    private static final String CARD_LIBRARY = "LIBRARY";
    private static final String CARD_QUEUE = "QUEUE";

    private final TrackDAO trackDAO = new TrackDAO();
    private final PlaylistDAO playlistDAO = new PlaylistDAO();
    private final AudioPlayerService audioPlayer = new AudioPlayerService();
    private final Random random = new Random();

    private final SidebarPanel sidebar = new SidebarPanel();
    private final LibraryPanel libraryPanel = new LibraryPanel();
    private final QueuePanel queuePanel = new QueuePanel();
    private final PlayerBarPanel playerBar = new PlayerBarPanel();

    private final CardLayout centerLayout = new CardLayout();
    private final JPanel centerCards = new JPanel(centerLayout);

    private volatile boolean dbConnected = false;
    private Playlist activePlaylist = null;
    private List<Track> allTracks = new ArrayList<>();
    private List<Track> queue = new ArrayList<>();
    private int queueIndex = -1;
    private boolean shuffle = false;
    private boolean repeat = false;

    public MainFrame() {
        super("Sloptify");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 620));
        setSize(1120, 720);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG_CANVAS);
        setLayout(new BorderLayout());

        audioPlayer.setListener(this);

        centerCards.setBackground(Theme.BG_CANVAS);
        centerCards.add(libraryPanel, CARD_LIBRARY);
        centerCards.add(queuePanel, CARD_QUEUE);

        add(sidebar, BorderLayout.WEST);
        add(centerCards, BorderLayout.CENTER);
        add(playerBar, BorderLayout.SOUTH);

        wireCallbacks();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                audioPlayer.stop();
            }
        });
        initializeAndLoad();
    }

    private void wireCallbacks() {
        sidebar.setCallbacks(
                () -> {
                    activePlaylist = null;
                    centerLayout.show(centerCards, CARD_LIBRARY);
                    loadLibraryTracks(libraryPanel.getSearchText());
                },
                () -> {
                    queuePanel.setQueue(queue, queueIndex);
                    centerLayout.show(centerCards, CARD_QUEUE);
                },
                this::promptCreatePlaylist,
                playlist -> {
                    activePlaylist = playlist;
                    centerLayout.show(centerCards, CARD_LIBRARY);
                    loadPlaylistTracks(playlist);
                },
                this::deletePlaylist,
                this::initializeAndLoad
        );

        libraryPanel.setCallbacks(
                this::playFromCurrentList,
                this::addToQueue,
                this::openAddTrackDialog,
                this::scanFolderForTracks,
                this::openEditTrackDialog,
                this::deleteTrack,
                this::addTrackToPlaylist,
                this::removeTrackFromPlaylist,
                this::handleSearch
        );

        queuePanel.setCallbacks(
                index -> {
                    if (index >= 0 && index < queue.size()) {
                        queueIndex = index;
                        playTrackAtQueueIndex();
                    }
                },
                () -> {
                    queue.clear();
                    queueIndex = -1;
                    sidebar.setQueueCount(0);
                    queuePanel.setQueue(queue, queueIndex);
                }
        );

        playerBar.setCallbacks(
                this::togglePlayPause,
                this::playNext,
                this::playPrevious,
                () -> shuffle = !shuffle,
                () -> repeat = !repeat,
                audioPlayer::seekToFraction,
                vol -> audioPlayer.setVolume((float) vol)
        );
    }

    private void initializeAndLoad() {
        sidebar.setDbStatus(false, "Connecting MySQL...");
        libraryPanel.setBusy(true, "Loading library...");

        AsyncTaskRunner.run("init-db", () -> {
            DatabaseConfig.initializeDatabase();
            List<Playlist> playlists = playlistDAO.findAll();
            return new InitResult(true, new ArrayList<>(), playlists, null);
        }, result -> {
            dbConnected = true;
            sidebar.setDbStatus(true, "MySQL Connected");
            allTracks = new ArrayList<>();
            queue = new ArrayList<>();
            queueIndex = -1;
            sidebar.setQueueCount(0);
            sidebar.setPlaylists(result.playlists);
            libraryPanel.setAvailablePlaylists(result.playlists);
            libraryPanel.setBusy(false, "Scan a folder to add tracks");
            libraryPanel.setViewMode(null, allTracks);
        }, ex -> {
            // Start empty when database is offline
            dbConnected = false;
            sidebar.setDbStatus(false, "Local Mode (DB Offline)");
            allTracks = new ArrayList<>();
            queue = new ArrayList<>();
            queueIndex = -1;
            sidebar.setQueueCount(0);
            libraryPanel.setBusy(false, "MySQL offline, scan a folder to add tracks");
            libraryPanel.setViewMode(null, allTracks);
        });
    }

    private void loadLibraryTracks(String query) {
        List<Track> filtered = filterLocally(allTracks, query);
        libraryPanel.setViewMode(null, filtered);
    }

    private void handleSearch(String query) {
        if (activePlaylist != null) {
            loadPlaylistTracks(activePlaylist);
            return;
        }
        loadLibraryTracks(query);
    }

    private void loadPlaylistTracks(Playlist playlist) {
        if (!dbConnected) {
            libraryPanel.setStatus("Connect MySQL to view playlists", true);
            return;
        }
        libraryPanel.setStatus("Loading playlist...", false);
        AsyncTaskRunner.run("load-playlist", () -> playlistDAO.getTracks(playlist.getId()), tracks -> {
            String q = libraryPanel.getSearchText();
            List<Track> displayed = (q == null || q.trim().isEmpty()) ? tracks : filterLocally(tracks, q);
            libraryPanel.setViewMode(playlist, displayed);
            libraryPanel.setStatus(" ", false);
        }, ex -> libraryPanel.setStatus("Failed to load playlist: " + ex.getMessage(), true));
    }

    private void refreshPlaylists() {
        if (!dbConnected) return;
        AsyncTaskRunner.run("refresh-playlists", playlistDAO::findAll, playlists -> {
            sidebar.setPlaylists(playlists);
            libraryPanel.setAvailablePlaylists(playlists);
        }, ex -> libraryPanel.setStatus("Playlist refresh error: " + ex.getMessage(), true));
    }

    private void promptCreatePlaylist() {
        if (!dbConnected) {
            JOptionPane.showMessageDialog(this,
                    "Start MySQL/MariaDB and click Retry to create persistent playlists.",
                    "Database Offline", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String name = JOptionPane.showInputDialog(this, "Playlist name:", "New Playlist", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        libraryPanel.setStatus("Saving playlist...", false);
        AsyncTaskRunner.run("create-playlist", () -> playlistDAO.create(name.trim(), ""), created -> {
            libraryPanel.setStatus("Created playlist \"" + created.getName() + "\"", false);
            refreshPlaylists();
        }, ex -> libraryPanel.setStatus("Could not create playlist: " + ex.getMessage(), true));
    }

    private void deletePlaylist(Playlist playlist) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete playlist \"" + playlist.getName() + "\"?",
                "Delete Playlist", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        libraryPanel.setStatus("Deleting playlist...", false);
        AsyncTaskRunner.run("delete-playlist", () -> {
            playlistDAO.delete(playlist.getId());
            return null;
        }, ignored -> {
            if (activePlaylist != null && activePlaylist.getId() == playlist.getId()) {
                activePlaylist = null;
                sidebar.selectLibraryView();
                loadLibraryTracks(libraryPanel.getSearchText());
            }
            refreshPlaylists();
            libraryPanel.setStatus("Deleted playlist", false);
        }, ex -> libraryPanel.setStatus("Delete failed: " + ex.getMessage(), true));
    }

    private void openAddTrackDialog() {
        TrackDialog dialog = new TrackDialog(this, null, trackDAO, dbConnected, saved -> {
            allTracks.add(saved);
            libraryPanel.setViewMode(null, filterLocally(allTracks, libraryPanel.getSearchText()));
            libraryPanel.setStatus("Saved \"" + saved.getTitle() + "\"", false);
        });
        dialog.setVisible(true);
    }

    private void openEditTrackDialog(Track track) {
        TrackDialog dialog = new TrackDialog(this, track, trackDAO, dbConnected, saved -> {
            if (dbConnected && activePlaylist != null) {
                loadPlaylistTracks(activePlaylist);
            } else {
                libraryPanel.setTracks(filterLocally(allTracks, libraryPanel.getSearchText()));
            }
            libraryPanel.setStatus("Updated \"" + saved.getTitle() + "\"", false);
        });
        dialog.setVisible(true);
    }

    private void deleteTrack(Track track) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Remove \"" + track.getTitle() + "\" from the library?",
                "Delete Track", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        libraryPanel.setBusy(true, "Deleting...");
        AsyncTaskRunner.run("delete-track", () -> {
            if (dbConnected) {
                trackDAO.delete(track.getId());
            }
            return null;
        }, ignored -> {
            allTracks.removeIf(t -> t.getId() == track.getId() && t.getFilePath().equals(track.getFilePath()));
            libraryPanel.setBusy(false, "Removed \"" + track.getTitle() + "\"");
            libraryPanel.setViewMode(null, filterLocally(allTracks, libraryPanel.getSearchText()));
            if (dbConnected) {
                refreshPlaylists();
            }
        }, ex -> libraryPanel.setBusy(false, "Delete failed: " + ex.getMessage()));
    }

    private void scanFolderForTracks() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File dir = chooser.getSelectedFile();
        libraryPanel.setBusy(true, "Scanning folder...");
        AsyncTaskRunner.run("scan-folder", () -> {
            List<Track> found = scanDirectory(dir);
            if (dbConnected && !found.isEmpty()) {
                trackDAO.insertBatchIgnoreDuplicates(found);
                List<Track> dbTracks = trackDAO.findAll();
                for (Track fTrack : found) {
                    for (Track dbTrack : dbTracks) {
                        if (dbTrack.getFilePath().equals(fTrack.getFilePath())) {
                            fTrack.setId(dbTrack.getId());
                            fTrack.setPlayCount(dbTrack.getPlayCount());
                            break;
                        }
                    }
                }
            }
            return found;
        }, tracks -> {
            for (Track t : tracks) {
                boolean exists = allTracks.stream().anyMatch(x -> x.getFilePath().equals(t.getFilePath()));
                if (!exists) allTracks.add(t);
            }
            libraryPanel.setViewMode(null, allTracks);
            if (queue.isEmpty() && !allTracks.isEmpty()) {
                queue = new ArrayList<>(allTracks);
                sidebar.setQueueCount(queue.size());
            }
            libraryPanel.setBusy(false, "Loaded " + allTracks.size() + " tracks");
        }, ex -> libraryPanel.setBusy(false, "Scan failed: " + ex.getMessage()));
    }

    private void addTrackToPlaylist(Playlist playlist, Track track) {
        if (!dbConnected) return;
        libraryPanel.setStatus("Saving to " + playlist.getName() + "...", false);
        AsyncTaskRunner.run("add-to-playlist", () -> {
            playlistDAO.addTrack(playlist.getId(), track.getId());
            return null;
        }, ignored -> {
            libraryPanel.setStatus("Added \"" + track.getTitle() + "\" to " + playlist.getName(), false);
            refreshPlaylists();
        }, ex -> libraryPanel.setStatus("Failed: " + ex.getMessage(), true));
    }

    private void removeTrackFromPlaylist(Playlist playlist, Track track) {
        if (!dbConnected) return;
        libraryPanel.setStatus("Updating playlist...", false);
        AsyncTaskRunner.run("remove-from-playlist", () -> {
            playlistDAO.removeTrack(playlist.getId(), track.getId());
            return null;
        }, ignored -> {
            loadPlaylistTracks(playlist);
            refreshPlaylists();
            libraryPanel.setStatus("Removed from " + playlist.getName(), false);
        }, ex -> libraryPanel.setStatus("Failed: " + ex.getMessage(), true));
    }

    // Playback and queue coordination

    private void playFromCurrentList(Track track) {
        List<Track> displayed = libraryPanel.getDisplayedTracks();
        if (!displayed.isEmpty()) {
            queue = new ArrayList<>(displayed);
            queueIndex = -1;
            for (int i = 0; i < queue.size(); i++) {
                if (queue.get(i).getFilePath().equals(track.getFilePath())) {
                    queueIndex = i;
                    break;
                }
            }
            if (queueIndex < 0) {
                queue.add(0, track);
                queueIndex = 0;
            }
        } else {
            queue = new ArrayList<>();
            queue.add(track);
            queueIndex = 0;
        }
        sidebar.setQueueCount(queue.size());
        queuePanel.setQueue(queue, queueIndex);
        playTrackAtQueueIndex();
    }

    private void addToQueue(Track track) {
        queue.add(track);
        sidebar.setQueueCount(queue.size());
        queuePanel.setQueue(queue, queueIndex);
        libraryPanel.setStatus("Queued \"" + track.getTitle() + "\"", false);
    }

    private void playTrackAtQueueIndex() {
        if (queueIndex < 0 || queueIndex >= queue.size()) {
            return;
        }
        Track track = queue.get(queueIndex);
        audioPlayer.play(track);
        libraryPanel.setActiveTrack(track);
        queuePanel.setQueue(queue, queueIndex);

        if (dbConnected && track.getId() > 0) {
            AsyncTaskRunner.run("inc-play-count", () -> {
                trackDAO.incrementPlayCount(track.getId());
                return null;
            }, null, null);
        }
    }

    private void togglePlayPause() {
        switch (audioPlayer.getState()) {
            case PLAYING -> audioPlayer.pause();
            case PAUSED -> audioPlayer.resume();
            case STOPPED -> {
                if (queueIndex >= 0 && queueIndex < queue.size()) {
                    playTrackAtQueueIndex();
                } else if (!queue.isEmpty()) {
                    queueIndex = 0;
                    playTrackAtQueueIndex();
                } else if (!allTracks.isEmpty()) {
                    playFromCurrentList(allTracks.get(0));
                }
            }
        }
    }

    private void playNext() {
        if (queue.isEmpty()) return;
        if (shuffle && queue.size() > 1) {
            int next;
            do {
                next = random.nextInt(queue.size());
            } while (next == queueIndex);
            queueIndex = next;
        } else {
            queueIndex++;
            if (queueIndex >= queue.size()) {
                if (repeat) {
                    queueIndex = 0;
                } else {
                    queueIndex = queue.size() - 1;
                    audioPlayer.stop();
                    return;
                }
            }
        }
        playTrackAtQueueIndex();
    }

    private void playPrevious() {
        if (queue.isEmpty()) return;
        queueIndex = (queueIndex - 1 + queue.size()) % queue.size();
        playTrackAtQueueIndex();
    }

    // Audio playback listener on EDT

    @Override
    public void onStateChanged(AudioPlayerService.State state, Track track) {
        playerBar.updateState(state, track);
        libraryPanel.setActiveTrack(track);
    }

    @Override
    public void onProgress(int currentSeconds, int totalSeconds) {
        playerBar.updateProgress(currentSeconds, totalSeconds);
    }

    @Override
    public void onTrackCompleted(Track track) {
        if (repeat && queue.size() == 1) {
            playTrackAtQueueIndex();
        } else {
            playNext();
        }
    }

    @Override
    public void onPlaybackError(String message) {
        libraryPanel.setStatus(message, true);
    }

    // Helpers

    private static List<Track> scanDirectory(File dir) {
        List<Track> result = new ArrayList<>();
        if (dir == null || !dir.isDirectory()) {
            return result;
        }
        File[] files = dir.listFiles((d, name) -> {
            String lower = name.toLowerCase();
            return lower.endsWith(".mp3") || lower.endsWith(".wav");
        });
        if (files != null) {
            for (File f : files) {
                int duration = AudioPlayerService.probeDurationSeconds(f);
                result.add(Track.fromFile(f, duration));
            }
        }
        return result;
    }

    private static List<Track> filterLocally(List<Track> source, String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>(source);
        }
        String q = query.toLowerCase().trim();
        List<Track> out = new ArrayList<>();
        for (Track t : source) {
            if (t.getTitle().toLowerCase().contains(q)
                    || t.getArtist().toLowerCase().contains(q)
                    || t.getAlbum().toLowerCase().contains(q)) {
                out.add(t);
            }
        }
        return out;
    }

    private record InitResult(boolean connected, List<Track> tracks, List<Playlist> playlists, String note) {
    }
}
