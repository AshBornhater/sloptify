package sloptify.ui;

import sloptify.dao.TrackDAO;
import sloptify.model.Track;
import sloptify.service.AudioPlayerService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.util.function.Consumer;

// Modal dialog for adding or editing tracks
public class TrackDialog extends JDialog {

    private final JTextField titleField = createField();
    private final JTextField artistField = createField();
    private final JTextField albumField = createField();
    private final JTextField pathField = createField();
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton saveButton;
    private final JButton cancelButton;
    private final JButton browseButton;

    private final Track existingTrack;
    private final TrackDAO trackDAO;
    private final boolean dbConnected;
    private final Consumer<Track> onSaved;
    private int probedDuration = 0;

    public TrackDialog(
            Frame owner,
            Track existingTrack,
            TrackDAO trackDAO,
            boolean dbConnected,
            Consumer<Track> onSaved
    ) {
        super(owner, existingTrack == null ? "Add Track" : "Edit Track", true);
        this.existingTrack = existingTrack;
        this.trackDAO = trackDAO;
        this.dbConnected = dbConnected;
        this.onSaved = onSaved;

        setSize(480, 340);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BG_ELEVATED);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JLabel header = new JLabel(existingTrack == null ? "Add Audio Track" : "Edit Track Details");
        header.setFont(Theme.FONT_SUBTITLE);
        header.setForeground(Theme.TEXT_PRIMARY);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        browseButton = Theme.createGhostButton("Browse");
        browseButton.addActionListener(e -> chooseAudioFile());

        JPanel pathRow = new JPanel(new BorderLayout(8, 0));
        pathRow.setOpaque(false);
        pathRow.add(pathField, BorderLayout.CENTER);
        pathRow.add(browseButton, BorderLayout.EAST);

        addRow(form, gbc, 0, "Audio File", pathRow);
        addRow(form, gbc, 1, "Title", titleField);
        addRow(form, gbc, 2, "Artist", artistField);
        addRow(form, gbc, 3, "Album", albumField);

        root.add(form, BorderLayout.CENTER);

        if (existingTrack != null) {
            pathField.setText(existingTrack.getFilePath());
            titleField.setText(existingTrack.getTitle());
            artistField.setText(existingTrack.getArtist());
            albumField.setText(existingTrack.getAlbum());
            probedDuration = existingTrack.getDurationSeconds();
        } else {
            albumField.setText("Local Library");
        }

        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.ACCENT);

        saveButton = Theme.createPrimaryButton(existingTrack == null ? "Save Track" : "Save Changes");
        cancelButton = Theme.createGhostButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> handleSave());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.add(statusLabel, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void chooseAudioFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Audio Files (MP3, WAV)", "mp3", "wav"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            pathField.setText(file.getAbsolutePath());
            probedDuration = AudioPlayerService.probeDurationSeconds(file);
            Track parsed = Track.fromFile(file, probedDuration);
            if (titleField.getText().trim().isEmpty()) {
                titleField.setText(parsed.getTitle());
            }
            if (artistField.getText().trim().isEmpty()) {
                artistField.setText(parsed.getArtist());
            }
        }
    }

    private void handleSave() {
        String title = titleField.getText().trim();
        String artist = artistField.getText().trim();
        String album = albumField.getText().trim();
        String filePath = pathField.getText().trim();

        if (title.isEmpty() || filePath.isEmpty()) {
            statusLabel.setForeground(Theme.DANGER);
            statusLabel.setText("Title and audio file are required.");
            return;
        }

        Track target = existingTrack != null ? existingTrack : new Track();
        target.setTitle(title);
        target.setArtist(artist.isEmpty() ? "Unknown Artist" : artist);
        target.setAlbum(album.isEmpty() ? "Local Library" : album);
        target.setFilePath(filePath);
        target.setDurationSeconds(probedDuration > 0 ? probedDuration
                : AudioPlayerService.probeDurationSeconds(new File(filePath)));

        // Disable buttons and show saving status
        saveButton.setEnabled(false);
        cancelButton.setEnabled(false);
        browseButton.setEnabled(false);
        statusLabel.setForeground(Theme.ACCENT);
        statusLabel.setText("Saving...");

        // Run database operation on background thread
        Thread dbThread = new Thread(() -> {
            try {
                if (dbConnected) {
                    if (existingTrack == null) {
                        trackDAO.insert(target);
                    } else {
                        trackDAO.update(target);
                    }
                }
                // Update UI on Swing event thread
                SwingUtilities.invokeLater(() -> {
                    if (onSaved != null) {
                        onSaved.accept(target);
                    }
                    dispose();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    saveButton.setEnabled(true);
                    cancelButton.setEnabled(true);
                    browseButton.setEnabled(true);
                    statusLabel.setForeground(Theme.DANGER);
                    statusLabel.setText("Save failed: " + ex.getMessage());
                });
            }
        }, "db-save-track-thread");
        dbThread.setDaemon(true);
        dbThread.start();
    }

    private static void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_SECONDARY);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(comp, gbc);
    }

    private static JTextField createField() {
        JTextField field = new JTextField();
        field.setFont(Theme.FONT_BODY);
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setCaretColor(Theme.ACCENT);
        field.setBackground(Theme.BG_INPUT);
        field.setPreferredSize(new Dimension(240, 32));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        return field;
    }
}
