package sloptify.ui;

import sloptify.model.Track;
import sloptify.service.AudioPlayerService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.DoubleConsumer;

// Bottom playback bar with transport controls
public class PlayerBarPanel extends JPanel {

    private final JLabel trackTitleLabel = new JLabel("No track selected");
    private final JLabel trackArtistLabel = new JLabel("Choose a song from your library");
    private final JLabel currentTimeLabel = new JLabel("0:00");
    private final JLabel totalTimeLabel = new JLabel("0:00");

    private final JSlider seekSlider = new JSlider(0, 1000, 0);
    private final JSlider volumeSlider = new JSlider(0, 100, 80);

    private final JButton shuffleBtn = Theme.createIconButton("Shuffle");
    private final JButton prevBtn = Theme.createIconButton("Previous");
    private final JButton playPauseBtn = new JButton() {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? Theme.ACCENT_HOVER : Theme.ACCENT);
            g2.fillOval(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    };
    private final JButton nextBtn = Theme.createIconButton("Next");
    private final JButton repeatBtn = Theme.createIconButton("Repeat");
    private final JButton volumeBtn = Theme.createIconButton("Mute / Unmute");

    private boolean isPlaying = false;
    private boolean shuffleOn = false;
    private boolean repeatOn = false;
    private boolean muted = false;
    private int savedVolume = 80;
    private boolean userDraggingSeek = false;

    private Runnable onPlayPause;
    private Runnable onNext;
    private Runnable onPrev;
    private Runnable onToggleShuffle;
    private Runnable onToggleRepeat;
    private DoubleConsumer onSeekFraction;
    private DoubleConsumer onVolumeChange;

    public PlayerBarPanel() {
        setLayout(new BorderLayout(16, 0));
        setBackground(Theme.BG_PLAYER_BAR);
        setPreferredSize(new Dimension(0, 88));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));

        // Left track tile and text
        JPanel left = new JPanel(new BorderLayout(12, 0));
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(270, 60));

        JPanel artTile = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_ELEVATED);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(Theme.BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        artTile.setOpaque(false);
        artTile.setPreferredSize(new Dimension(48, 48));
        JLabel artIcon = new JLabel(Icons.of(Icons.Type.MUSIC, 20, Theme.ACCENT), SwingConstants.CENTER);
        artTile.add(artIcon, BorderLayout.CENTER);

        JPanel artWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 6));
        artWrapper.setOpaque(false);
        artWrapper.add(artTile);
        left.add(artWrapper, BorderLayout.WEST);

        JPanel meta = new JPanel();
        meta.setOpaque(false);
        meta.setLayout(new BoxLayout(meta, BoxLayout.Y_AXIS));
        meta.add(Box.createVerticalGlue());
        trackTitleLabel.setFont(Theme.FONT_BODY_BOLD);
        trackTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        trackArtistLabel.setFont(Theme.FONT_SMALL);
        trackArtistLabel.setForeground(Theme.TEXT_SECONDARY);
        meta.add(trackTitleLabel);
        meta.add(Box.createVerticalStrut(3));
        meta.add(trackArtistLabel);
        meta.add(Box.createVerticalGlue());
        left.add(meta, BorderLayout.CENTER);

        add(left, BorderLayout.WEST);

        // Center transport buttons and seek bar
        JPanel center = new JPanel(new BorderLayout(0, 4));
        center.setOpaque(false);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        controls.setOpaque(false);

        shuffleBtn.setIcon(Icons.of(Icons.Type.SHUFFLE, 15, Theme.TEXT_SECONDARY));
        prevBtn.setIcon(Icons.of(Icons.Type.PREVIOUS, 16, Theme.TEXT_PRIMARY));

        playPauseBtn.setPreferredSize(new Dimension(38, 38));
        playPauseBtn.setOpaque(false);
        playPauseBtn.setContentAreaFilled(false);
        playPauseBtn.setBorderPainted(false);
        playPauseBtn.setFocusPainted(false);
        playPauseBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        playPauseBtn.setIcon(Icons.of(Icons.Type.PLAY, 16, Theme.BG_CANVAS));

        nextBtn.setIcon(Icons.of(Icons.Type.NEXT, 16, Theme.TEXT_PRIMARY));
        repeatBtn.setIcon(Icons.of(Icons.Type.REPEAT, 15, Theme.TEXT_SECONDARY));

        controls.add(shuffleBtn);
        controls.add(prevBtn);
        controls.add(playPauseBtn);
        controls.add(nextBtn);
        controls.add(repeatBtn);
        center.add(controls, BorderLayout.NORTH);

        JPanel seekRow = new JPanel(new BorderLayout(10, 0));
        seekRow.setOpaque(false);
        currentTimeLabel.setFont(Theme.FONT_MONO);
        currentTimeLabel.setForeground(Theme.TEXT_MUTED);
        totalTimeLabel.setFont(Theme.FONT_MONO);
        totalTimeLabel.setForeground(Theme.TEXT_MUTED);

        Theme.styleSlider(seekSlider);
        seekSlider.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                userDraggingSeek = true;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                userDraggingSeek = false;
                if (onSeekFraction != null) {
                    onSeekFraction.accept(seekSlider.getValue() / 1000.0);
                }
            }
        });

        seekRow.add(currentTimeLabel, BorderLayout.WEST);
        seekRow.add(seekSlider, BorderLayout.CENTER);
        seekRow.add(totalTimeLabel, BorderLayout.EAST);
        center.add(seekRow, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        // Right: Volume
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(190, 60));

        volumeBtn.setIcon(Icons.of(Icons.Type.VOLUME, 16, Theme.TEXT_SECONDARY));
        Theme.styleSlider(volumeSlider);
        volumeSlider.setPreferredSize(new Dimension(105, 20));
        volumeSlider.addChangeListener(e -> {
            int val = volumeSlider.getValue();
            muted = (val == 0);
            updateVolumeIcon();
            if (onVolumeChange != null) {
                onVolumeChange.accept(val / 100.0);
            }
        });
        volumeBtn.addActionListener(e -> {
            if (muted) {
                muted = false;
                volumeSlider.setValue(savedVolume > 0 ? savedVolume : 75);
            } else {
                savedVolume = volumeSlider.getValue();
                muted = true;
                volumeSlider.setValue(0);
            }
        });

        right.add(volumeBtn);
        right.add(volumeSlider);
        add(right, BorderLayout.EAST);

        // Wire transport listeners
        playPauseBtn.addActionListener(e -> {
            if (onPlayPause != null) onPlayPause.run();
        });
        nextBtn.addActionListener(e -> {
            if (onNext != null) onNext.run();
        });
        prevBtn.addActionListener(e -> {
            if (onPrev != null) onPrev.run();
        });
        shuffleBtn.addActionListener(e -> {
            shuffleOn = !shuffleOn;
            shuffleBtn.setIcon(Icons.of(Icons.Type.SHUFFLE, 15,
                    shuffleOn ? Theme.ACCENT : Theme.TEXT_SECONDARY));
            if (onToggleShuffle != null) onToggleShuffle.run();
        });
        repeatBtn.addActionListener(e -> {
            repeatOn = !repeatOn;
            repeatBtn.setIcon(Icons.of(Icons.Type.REPEAT, 15,
                    repeatOn ? Theme.ACCENT : Theme.TEXT_SECONDARY));
            if (onToggleRepeat != null) onToggleRepeat.run();
        });
    }

    public void setCallbacks(
            Runnable onPlayPause,
            Runnable onNext,
            Runnable onPrev,
            Runnable onToggleShuffle,
            Runnable onToggleRepeat,
            DoubleConsumer onSeekFraction,
            DoubleConsumer onVolumeChange
    ) {
        this.onPlayPause = onPlayPause;
        this.onNext = onNext;
        this.onPrev = onPrev;
        this.onToggleShuffle = onToggleShuffle;
        this.onToggleRepeat = onToggleRepeat;
        this.onSeekFraction = onSeekFraction;
        this.onVolumeChange = onVolumeChange;
    }

    public void updateState(AudioPlayerService.State state, Track track) {
        this.isPlaying = (state == AudioPlayerService.State.PLAYING);
        playPauseBtn.setIcon(Icons.of(
                isPlaying ? Icons.Type.PAUSE : Icons.Type.PLAY,
                16,
                Theme.BG_CANVAS
        ));
        if (track != null) {
            trackTitleLabel.setText(track.getTitle());
            trackArtistLabel.setText(track.getArtist());
            totalTimeLabel.setText(track.getFormattedDuration());
        } else {
            trackTitleLabel.setText("No track selected");
            trackArtistLabel.setText("Choose a song from your library");
            totalTimeLabel.setText("0:00");
        }
    }

    public void updateProgress(int currentSec, int totalSec) {
        currentTimeLabel.setText(Track.formatDuration(currentSec));
        totalTimeLabel.setText(Track.formatDuration(totalSec));
        if (!userDraggingSeek && totalSec > 0) {
            int val = (int) Math.round((currentSec * 1000.0) / totalSec);
            seekSlider.setValue(Math.max(0, Math.min(1000, val)));
        }
    }

    private void updateVolumeIcon() {
        volumeBtn.setIcon(Icons.of(
                muted ? Icons.Type.MUTE : Icons.Type.VOLUME,
                16,
                muted ? Theme.TEXT_MUTED : Theme.TEXT_SECONDARY
        ));
    }
}
