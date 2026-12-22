package sloptify.ui;

import sloptify.model.Playlist;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// Left navigation sidebar panel
public class SidebarPanel extends JPanel {

    public enum NavTarget {
        LIBRARY,
        QUEUE,
        PLAYLIST
    }

    private final JPanel navContainer = new JPanel();
    private final JPanel playlistListPanel = new JPanel();
    private final JLabel queueBadge = new JLabel("0");
    private final JLabel dbStatusDot = new JLabel();
    private final JLabel dbStatusText = new JLabel("Connecting...");
    private final JButton retryDbBtn = new JButton("Retry");

    private NavTarget activeTarget = NavTarget.LIBRARY;
    private int activePlaylistId = -1;
    private List<Playlist> playlists = new ArrayList<>();

    private NavRow libraryRow;
    private NavRow queueRow;
    private final List<NavRow> playlistRows = new ArrayList<>();

    private Runnable onSelectLibrary;
    private Runnable onSelectQueue;
    private Runnable onCreatePlaylist;
    private Consumer<Playlist> onSelectPlaylist;
    private Consumer<Playlist> onDeletePlaylist;
    private Runnable onRetryDb;

    public SidebarPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_SIDEBAR);
        setPreferredSize(new Dimension(256, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_SUBTLE));

        // Top brand and primary navigation
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(BorderFactory.createEmptyBorder(20, 14, 10, 14));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel logoIcon = new JLabel(Icons.of(Icons.Type.MUSIC, 20, Theme.ACCENT));
        JLabel brandName = new JLabel("SLOPTIFY");
        brandName.setFont(new java.awt.Font("Helvetica-BlackOblique", java.awt.Font.BOLD, 18));
        brandName.setForeground(Theme.TEXT_PRIMARY);
        brandRow.add(logoIcon);
        brandRow.add(brandName);
        top.add(brandRow);
        top.add(Box.createVerticalStrut(20));

        libraryRow = new NavRow("Library", Icons.Type.MUSIC, null, () -> {
            activeTarget = NavTarget.LIBRARY;
            activePlaylistId = -1;
            refreshSelectionStates();
            if (onSelectLibrary != null) onSelectLibrary.run();
        });
        queueBadge.setFont(Theme.FONT_SMALL);
        queueBadge.setForeground(Theme.TEXT_SECONDARY);
        queueRow = new NavRow("Up Next", Icons.Type.QUEUE, queueBadge, () -> {
            activeTarget = NavTarget.QUEUE;
            activePlaylistId = -1;
            refreshSelectionStates();
            if (onSelectQueue != null) onSelectQueue.run();
        });

        top.add(libraryRow);
        top.add(Box.createVerticalStrut(4));
        top.add(queueRow);
        top.add(Box.createVerticalStrut(18));

        // Playlists header
        JPanel playlistHeader = new JPanel(new BorderLayout());
        playlistHeader.setOpaque(false);
        playlistHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        playlistHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        playlistHeader.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

        JLabel plTitle = new JLabel("PLAYLISTS");
        plTitle.setFont(Theme.FONT_SMALL);
        plTitle.setForeground(Theme.TEXT_MUTED);
        playlistHeader.add(plTitle, BorderLayout.WEST);

        JButton addPlBtn = Theme.createIconButton("New Playlist");
        addPlBtn.setPreferredSize(new Dimension(26, 26));
        addPlBtn.setIcon(Icons.of(Icons.Type.PLUS, 14, Theme.TEXT_SECONDARY));
        addPlBtn.addActionListener(e -> {
            if (onCreatePlaylist != null) onCreatePlaylist.run();
        });
        playlistHeader.add(addPlBtn, BorderLayout.EAST);
        top.add(playlistHeader);

        add(top, BorderLayout.NORTH);

        // Scrollable playlists
        playlistListPanel.setOpaque(false);
        playlistListPanel.setLayout(new BoxLayout(playlistListPanel, BoxLayout.Y_AXIS));
        playlistListPanel.setBorder(BorderFactory.createEmptyBorder(4, 14, 10, 14));

        JScrollPane scroll = new JScrollPane(playlistListPanel);
        Theme.styleScrollPane(scroll);
        scroll.getViewport().setBackground(Theme.BG_SIDEBAR);
        scroll.setBackground(Theme.BG_SIDEBAR);
        add(scroll, BorderLayout.CENTER);

        // Bottom DB status bar
        JPanel dbPanel = new JPanel(new BorderLayout(8, 0));
        dbPanel.setBackground(Theme.BG_ELEVATED);
        dbPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        JPanel leftDb = new JPanel(new BorderLayout(8, 0));
        leftDb.setOpaque(false);
        JPanel dotWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        dotWrap.setOpaque(false);
        dbStatusDot.setPreferredSize(new Dimension(8, 8));
        dbStatusDot.setOpaque(true);
        dbStatusDot.setBackground(Theme.WARNING);
        dotWrap.add(dbStatusDot);
        dbStatusText.setFont(Theme.FONT_SMALL);
        dbStatusText.setForeground(Theme.TEXT_SECONDARY);
        leftDb.add(dotWrap, BorderLayout.WEST);
        leftDb.add(dbStatusText, BorderLayout.CENTER);
        dbPanel.add(leftDb, BorderLayout.CENTER);

        retryDbBtn.setFont(Theme.FONT_SMALL);
        retryDbBtn.setForeground(Theme.ACCENT);
        retryDbBtn.setOpaque(false);
        retryDbBtn.setContentAreaFilled(false);
        retryDbBtn.setBorderPainted(false);
        retryDbBtn.setFocusPainted(false);
        retryDbBtn.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        retryDbBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        retryDbBtn.setVisible(false);
        retryDbBtn.addActionListener(e -> {
            if (onRetryDb != null) onRetryDb.run();
        });
        dbPanel.add(retryDbBtn, BorderLayout.EAST);

        add(dbPanel, BorderLayout.SOUTH);
        refreshSelectionStates();
    }

    public void setCallbacks(
            Runnable onSelectLibrary,
            Runnable onSelectQueue,
            Runnable onCreatePlaylist,
            Consumer<Playlist> onSelectPlaylist,
            Consumer<Playlist> onDeletePlaylist,
            Runnable onRetryDb
    ) {
        this.onSelectLibrary = onSelectLibrary;
        this.onSelectQueue = onSelectQueue;
        this.onCreatePlaylist = onCreatePlaylist;
        this.onSelectPlaylist = onSelectPlaylist;
        this.onDeletePlaylist = onDeletePlaylist;
        this.onRetryDb = onRetryDb;
    }

    public void setPlaylists(List<Playlist> playlists) {
        this.playlists = playlists != null ? playlists : new ArrayList<>();
        playlistListPanel.removeAll();
        playlistRows.clear();

        if (this.playlists.isEmpty()) {
            JLabel empty = new JLabel("No playlists yet");
            empty.setFont(Theme.FONT_SMALL);
            empty.setForeground(Theme.TEXT_MUTED);
            empty.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 8));
            playlistListPanel.add(empty);
        } else {
            for (Playlist pl : this.playlists) {
                JLabel countLbl = new JLabel(String.valueOf(pl.getTrackCount()));
                countLbl.setFont(Theme.FONT_SMALL);
                countLbl.setForeground(Theme.TEXT_MUTED);

                NavRow row = new NavRow(pl.getName(), Icons.Type.PLAYLIST, countLbl, () -> {
                    activeTarget = NavTarget.PLAYLIST;
                    activePlaylistId = pl.getId();
                    refreshSelectionStates();
                    if (onSelectPlaylist != null) onSelectPlaylist.accept(pl);
                });
                row.putClientProperty("playlistId", pl.getId());

                // Right-click or delete option
                javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
                javax.swing.JMenuItem del = new javax.swing.JMenuItem("Delete Playlist");
                del.addActionListener(e -> {
                    if (onDeletePlaylist != null) onDeletePlaylist.accept(pl);
                });
                menu.add(del);
                row.setComponentPopupMenu(menu);

                playlistRows.add(row);
                playlistListPanel.add(row);
                playlistListPanel.add(Box.createVerticalStrut(3));
            }
        }

        refreshSelectionStates();
        playlistListPanel.revalidate();
        playlistListPanel.repaint();
    }

    public void setQueueCount(int count) {
        queueBadge.setText(String.valueOf(count));
    }

    public void setDbStatus(boolean connected, String message) {
        dbStatusDot.setBackground(connected ? Theme.ACCENT : Theme.WARNING);
        dbStatusText.setText(message);
        retryDbBtn.setVisible(!connected);
    }

    public void selectLibraryView() {
        activeTarget = NavTarget.LIBRARY;
        activePlaylistId = -1;
        refreshSelectionStates();
    }

    private void refreshSelectionStates() {
        libraryRow.setActive(activeTarget == NavTarget.LIBRARY);
        queueRow.setActive(activeTarget == NavTarget.QUEUE);
        for (NavRow row : playlistRows) {
            Object idObj = row.getClientProperty("playlistId");
            boolean isSel = activeTarget == NavTarget.PLAYLIST
                    && idObj instanceof Integer id && id == activePlaylistId;
            row.setActive(isSel);
        }
    }

    private static class NavRow extends JPanel {
        private final JLabel titleLabel;
        private final JLabel iconLabel;
        private final Icons.Type iconType;
        private boolean active = false;
        private boolean hovered = false;

        NavRow(String text, Icons.Type iconType, JLabel trailing, Runnable onClick) {
            this.iconType = iconType;
            setLayout(new BorderLayout(10, 0));
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            setPreferredSize(new Dimension(200, 36));
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            iconLabel = new JLabel(Icons.of(iconType, 16, Theme.TEXT_SECONDARY));
            titleLabel = new JLabel(text);
            titleLabel.setFont(Theme.FONT_BODY);
            titleLabel.setForeground(Theme.TEXT_SECONDARY);

            add(iconLabel, BorderLayout.WEST);
            add(titleLabel, BorderLayout.CENTER);
            if (trailing != null) {
                add(trailing, BorderLayout.EAST);
            }

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1 && onClick != null) {
                        onClick.run();
                    }
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            titleLabel.setFont(active ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            Color fg = active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY;
            titleLabel.setForeground(fg);
            iconLabel.setIcon(Icons.of(iconType, 16, active ? Theme.ACCENT : Theme.TEXT_SECONDARY));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hovered) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? Theme.BG_SELECTED : Theme.BG_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
