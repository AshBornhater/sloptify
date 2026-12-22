package sloptify.ui;

import sloptify.model.Track;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.IntConsumer;

// Panel displaying the active playback queue
public class QueuePanel extends JPanel {

    private final DefaultListModel<Track> model = new DefaultListModel<>();
    private final JList<Track> list = new JList<>(model);
    private final JLabel subtitleLabel = new JLabel("0 tracks in queue");

    private int activeIndex = -1;
    private IntConsumer onPlayIndex;
    private Runnable onClearQueue;

    public QueuePanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel(new BorderLayout(0, 4));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("Up Next");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        titleBox.add(title, BorderLayout.NORTH);
        titleBox.add(subtitleLabel, BorderLayout.SOUTH);
        header.add(titleBox, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton clearBtn = Theme.createGhostButton("Clear Queue");
        clearBtn.addActionListener(e -> {
            if (onClearQueue != null) onClearQueue.run();
        });
        actions.add(clearBtn);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        list.setBackground(Theme.BG_CANVAS);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(48);
        list.setCellRenderer(new QueueCellRenderer());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int idx = list.locationToIndex(e.getPoint());
                    if (idx >= 0 && onPlayIndex != null) {
                        onPlayIndex.accept(idx);
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        Theme.styleScrollPane(scroll);
        add(scroll, BorderLayout.CENTER);
    }

    public void setCallbacks(IntConsumer onPlayIndex, Runnable onClearQueue) {
        this.onPlayIndex = onPlayIndex;
        this.onClearQueue = onClearQueue;
    }

    public void setQueue(List<Track> tracks, int currentIndex) {
        this.activeIndex = currentIndex;
        model.clear();
        if (tracks != null) {
            for (Track t : tracks) {
                model.addElement(t);
            }
        }
        int count = model.getSize();
        subtitleLabel.setText(count + (count == 1 ? " track in queue" : " tracks in queue"));
        list.repaint();
    }

    private class QueueCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> jList, Object value, int index, boolean isSelected, boolean cellHasFocus
        ) {
            Track t = (Track) value;
            JPanel row = new JPanel(new BorderLayout(14, 0));
            boolean isCurrent = (index == activeIndex);
            row.setBackground(isCurrent ? Theme.BG_SELECTED : (isSelected ? Theme.BG_HOVER : Theme.BG_CANVAS));
            row.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

            JLabel num = new JLabel(String.format("%02d", index + 1));
            num.setFont(Theme.FONT_MONO);
            num.setForeground(isCurrent ? Theme.ACCENT : Theme.TEXT_MUTED);
            row.add(num, BorderLayout.WEST);

            JPanel info = new JPanel(new BorderLayout(0, 2));
            info.setOpaque(false);
            JLabel title = new JLabel(t.getTitle());
            title.setFont(isCurrent ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            title.setForeground(isCurrent ? Theme.ACCENT : Theme.TEXT_PRIMARY);
            JLabel artist = new JLabel(t.getArtist() + "  •  " + t.getAlbum());
            artist.setFont(Theme.FONT_SMALL);
            artist.setForeground(Theme.TEXT_SECONDARY);
            info.add(title, BorderLayout.NORTH);
            info.add(artist, BorderLayout.SOUTH);
            row.add(info, BorderLayout.CENTER);

            JLabel dur = new JLabel(t.getFormattedDuration());
            dur.setFont(Theme.FONT_MONO);
            dur.setForeground(Theme.TEXT_SECONDARY);
            row.add(dur, BorderLayout.EAST);

            return row;
        }
    }
}
