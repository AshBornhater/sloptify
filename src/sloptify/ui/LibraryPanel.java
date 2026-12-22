package sloptify.ui;

import sloptify.model.Playlist;
import sloptify.model.Track;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// Panel displaying music library or playlist
public class LibraryPanel extends JPanel {

    private final JLabel headingLabel = new JLabel("Library");
    private final JLabel countLabel = new JLabel("0 tracks");
    private final JLabel statusLabel = new JLabel(" ");
    private final JTextField searchField = new JTextField();
    private final JButton addTrackBtn = Theme.createPrimaryButton("+ Add Track");
    private final JButton scanFolderBtn = Theme.createGhostButton("Scan Folder");

    private final TrackTableModel tableModel = new TrackTableModel();
    private final JTable table = new JTable(tableModel);

    private int hoveredRow = -1;
    private int activeTrackId = -1;
    private String activeFilePath = null;
    private Playlist currentPlaylist = null;
    private List<Playlist> availablePlaylists = new ArrayList<>();

    private Consumer<Track> onPlayTrack;
    private Consumer<Track> onQueueTrack;
    private Runnable onAddTrack;
    private Runnable onScanFolder;
    private Consumer<Track> onEditTrack;
    private Consumer<Track> onDeleteTrack;
    private BiConsumer<Playlist, Track> onAddToPlaylist;
    private BiConsumer<Playlist, Track> onRemoveFromPlaylist;
    private Consumer<String> onSearchChanged;

    public LibraryPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 12, 28));

        // Top Header
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);

        JPanel titleLeft = new JPanel(new BorderLayout(0, 3));
        titleLeft.setOpaque(false);
        headingLabel.setFont(Theme.FONT_TITLE);
        headingLabel.setForeground(Theme.TEXT_PRIMARY);
        countLabel.setFont(Theme.FONT_BODY);
        countLabel.setForeground(Theme.TEXT_SECONDARY);
        titleLeft.add(headingLabel, BorderLayout.NORTH);
        titleLeft.add(countLabel, BorderLayout.SOUTH);
        titleRow.add(titleLeft, BorderLayout.WEST);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        actionBtns.setOpaque(false);
        actionBtns.add(scanFolderBtn);
        actionBtns.add(addTrackBtn);
        titleRow.add(actionBtns, BorderLayout.EAST);

        top.add(titleRow, BorderLayout.NORTH);

        // Search + Status Bar
        JPanel searchRow = new JPanel(new BorderLayout(12, 0));
        searchRow.setOpaque(false);

        JPanel searchBox = new JPanel(new BorderLayout(8, 0));
        searchBox.setBackground(Theme.BG_INPUT);
        searchBox.setPreferredSize(new Dimension(320, 36));
        searchBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        JLabel searchIcon = new JLabel(Icons.of(Icons.Type.SEARCH, 15, Theme.TEXT_MUTED));
        searchField.setBackground(Theme.BG_INPUT);
        searchField.setForeground(Theme.TEXT_PRIMARY);
        searchField.setCaretColor(Theme.ACCENT);
        searchField.setFont(Theme.FONT_BODY);
        searchField.setBorder(BorderFactory.createEmptyBorder());
        searchField.setToolTipText("Search by title, artist, or album");
        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);

        searchRow.add(searchBox, BorderLayout.WEST);

        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.ACCENT);
        statusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        searchRow.add(statusLabel, BorderLayout.CENTER);

        top.add(searchRow, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // Table styling
        configureTable();
        JScrollPane scroll = new JScrollPane(table);
        Theme.styleScrollPane(scroll);
        add(scroll, BorderLayout.CENTER);

        // Listeners
        addTrackBtn.addActionListener(e -> {
            if (onAddTrack != null) onAddTrack.run();
        });
        scanFolderBtn.addActionListener(e -> {
            if (onScanFolder != null) onScanFolder.run();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                fireSearch();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                fireSearch();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                fireSearch();
            }

            private void fireSearch() {
                if (onSearchChanged != null) {
                    onSearchChanged.accept(searchField.getText());
                }
            }
        });
    }

    private void configureTable() {
        table.setBackground(Theme.BG_CANVAS);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setSelectionBackground(Theme.BG_SELECTED);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(44);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(false);

        JTableHeader header = table.getTableHeader();
        header.setBackground(Theme.BG_CANVAS);
        header.setForeground(Theme.TEXT_MUTED);
        header.setFont(Theme.FONT_SMALL);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_SUBTLE));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 32));

        TrackCellRenderer renderer = new TrackCellRenderer();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        table.getColumnModel().getColumn(0).setMaxWidth(48);
        table.getColumnModel().getColumn(0).setPreferredWidth(44);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setMaxWidth(84);
        table.getColumnModel().getColumn(4).setPreferredWidth(76);

        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != hoveredRow) {
                    hoveredRow = row;
                    table.repaint();
                }
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredRow = -1;
                table.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1) {
                    Track t = tableModel.getTrackAt(row);
                    if (t != null && onPlayTrack != null) {
                        onPlayTrack.accept(t);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowPopup(e);
            }

            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0) {
                    return;
                }
                table.setRowSelectionInterval(row, row);
                Track selected = tableModel.getTrackAt(row);
                if (selected != null) {
                    showContextMenu(selected, e.getComponent(), e.getX(), e.getY());
                }
            }
        });
    }

    private void showContextMenu(Track track, Component invoker, int x, int y) {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem playItem = new JMenuItem("Play Now");
        playItem.addActionListener(e -> {
            if (onPlayTrack != null) onPlayTrack.accept(track);
        });
        menu.add(playItem);

        JMenuItem queueItem = new JMenuItem("Add to Queue");
        queueItem.addActionListener(e -> {
            if (onQueueTrack != null) onQueueTrack.accept(track);
        });
        menu.add(queueItem);

        if (!availablePlaylists.isEmpty()) {
            JMenu addPlMenu = new JMenu("Add to Playlist");
            for (Playlist pl : availablePlaylists) {
                JMenuItem plItem = new JMenuItem(pl.getName());
                plItem.addActionListener(e -> {
                    if (onAddToPlaylist != null) onAddToPlaylist.accept(pl, track);
                });
                addPlMenu.add(plItem);
            }
            menu.add(addPlMenu);
        }

        menu.addSeparator();

        JMenuItem editItem = new JMenuItem("Edit Details");
        editItem.addActionListener(e -> {
            if (onEditTrack != null) onEditTrack.accept(track);
        });
        menu.add(editItem);

        if (currentPlaylist != null) {
            JMenuItem removeFromPl = new JMenuItem("Remove from Playlist");
            removeFromPl.addActionListener(e -> {
                if (onRemoveFromPlaylist != null) onRemoveFromPlaylist.accept(currentPlaylist, track);
            });
            menu.add(removeFromPl);
        } else {
            JMenuItem deleteItem = new JMenuItem("Delete Track");
            deleteItem.addActionListener(e -> {
                if (onDeleteTrack != null) onDeleteTrack.accept(track);
            });
            menu.add(deleteItem);
        }

        menu.show(invoker, x, y);
    }

    public void setCallbacks(
            Consumer<Track> onPlayTrack,
            Consumer<Track> onQueueTrack,
            Runnable onAddTrack,
            Runnable onScanFolder,
            Consumer<Track> onEditTrack,
            Consumer<Track> onDeleteTrack,
            BiConsumer<Playlist, Track> onAddToPlaylist,
            BiConsumer<Playlist, Track> onRemoveFromPlaylist,
            Consumer<String> onSearchChanged
    ) {
        this.onPlayTrack = onPlayTrack;
        this.onQueueTrack = onQueueTrack;
        this.onAddTrack = onAddTrack;
        this.onScanFolder = onScanFolder;
        this.onEditTrack = onEditTrack;
        this.onDeleteTrack = onDeleteTrack;
        this.onAddToPlaylist = onAddToPlaylist;
        this.onRemoveFromPlaylist = onRemoveFromPlaylist;
        this.onSearchChanged = onSearchChanged;
    }

    public void setViewMode(Playlist playlist, List<Track> tracks) {
        this.currentPlaylist = playlist;
        if (playlist == null) {
            headingLabel.setText("Music Library");
            scanFolderBtn.setVisible(true);
            addTrackBtn.setVisible(true);
        } else {
            headingLabel.setText(playlist.getName());
            scanFolderBtn.setVisible(false);
            addTrackBtn.setVisible(false);
        }
        setTracks(tracks);
    }

    public void setTracks(List<Track> tracks) {
        tableModel.setTracks(tracks);
        int size = tracks == null ? 0 : tracks.size();
        countLabel.setText(size + (size == 1 ? " track" : " tracks"));
    }

    public void setAvailablePlaylists(List<Playlist> playlists) {
        this.availablePlaylists = playlists != null ? playlists : new ArrayList<>();
    }

    public void setActiveTrack(Track track) {
        if (track == null) {
            this.activeTrackId = -1;
            this.activeFilePath = null;
        } else {
            this.activeTrackId = track.getId();
            this.activeFilePath = track.getFilePath();
        }
        table.repaint();
    }

    public void setStatus(String text, boolean isError) {
        statusLabel.setForeground(isError ? Theme.DANGER : Theme.ACCENT);
        statusLabel.setText(text == null ? " " : text);
    }

    public void setBusy(boolean busy, String message) {
        addTrackBtn.setEnabled(!busy);
        scanFolderBtn.setEnabled(!busy);
        setStatus(message, false);
    }

    public String getSearchText() {
        return searchField.getText();
    }

    public List<Track> getDisplayedTracks() {
        return tableModel.getTracks();
    }

    private class TrackTableModel extends AbstractTableModel {
        private final String[] columns = {"#", "TITLE", "ARTIST", "ALBUM", "TIME"};
        private List<Track> tracks = new ArrayList<>();

        void setTracks(List<Track> tracks) {
            this.tracks = tracks != null ? new ArrayList<>(tracks) : new ArrayList<>();
            fireTableDataChanged();
        }

        List<Track> getTracks() {
            return tracks;
        }

        Track getTrackAt(int row) {
            if (row >= 0 && row < tracks.size()) {
                return tracks.get(row);
            }
            return null;
        }

        @Override
        public int getRowCount() {
            return tracks.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Track t = tracks.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> String.format("%02d", rowIndex + 1);
                case 1 -> t.getTitle();
                case 2 -> t.getArtist();
                case 3 -> t.getAlbum();
                case 4 -> t.getFormattedDuration();
                default -> "";
            };
        }
    }

    private class TrackCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
            Track t = tableModel.getTrackAt(row);
            boolean isCurrent = t != null && ((activeTrackId > 0 && t.getId() == activeTrackId)
                    || (activeFilePath != null && activeFilePath.equals(t.getFilePath())));

            if (isCurrent) {
                lbl.setBackground(Theme.BG_SELECTED);
            } else if (isSelected) {
                lbl.setBackground(Theme.BG_HOVER);
            } else if (row == hoveredRow) {
                lbl.setBackground(Theme.BG_ELEVATED);
            } else {
                lbl.setBackground(Theme.BG_CANVAS);
            }

            if (column == 0 || column == 4) {
                lbl.setFont(Theme.FONT_MONO);
                lbl.setForeground(isCurrent ? Theme.ACCENT : Theme.TEXT_MUTED);
                lbl.setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.RIGHT);
            } else if (column == 1) {
                lbl.setFont(isCurrent ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
                lbl.setForeground(isCurrent ? Theme.ACCENT : Theme.TEXT_PRIMARY);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
            } else {
                lbl.setFont(Theme.FONT_BODY);
                lbl.setForeground(Theme.TEXT_SECONDARY);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
            }

            int rightPad = (column == 4) ? 14 : 10;
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, rightPad));
            return lbl;
        }
    }
}
