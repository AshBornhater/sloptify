package sloptify.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// Centralized dark theme tokens and styling
public final class Theme {

    // Dark surface palette
    public static final Color BG_CANVAS = new Color(0x12, 0x12, 0x14);
    public static final Color BG_SIDEBAR = new Color(0x18, 0x18, 0x1C);
    public static final Color BG_ELEVATED = new Color(0x20, 0x20, 0x25);
    public static final Color BG_HOVER = new Color(0x2A, 0x2A, 0x30);
    public static final Color BG_SELECTED = new Color(0x16, 0x35, 0x2E);
    public static final Color BG_PLAYER_BAR = new Color(0x15, 0x15, 0x18);
    public static final Color BG_INPUT = new Color(0x1D, 0x1D, 0x22);

    // Borders and dividers
    public static final Color BORDER_SUBTLE = new Color(0x36, 0x36, 0x3E);
    public static final Color BORDER_FOCUS = new Color(0x58, 0xFF, 0xD8);

    // Text hierarchy
    public static final Color TEXT_PRIMARY = new Color(0xFF, 0xFF, 0xFF);
    public static final Color TEXT_SECONDARY = new Color(0xB8, 0xBF, 0xC7);
    public static final Color TEXT_MUTED = new Color(0x88, 0x92, 0x9B);

    // Cyan accent and semantic colors
    public static final Color ACCENT = new Color(0x58, 0xFF, 0xD8);
    public static final Color ACCENT_HOVER = new Color(0x7D, 0xFF, 0xE2);
    public static final Color ACCENT_SOFT = new Color(0x58, 0xFF, 0xD8, 42);
    public static final Color DANGER = new Color(0xFF, 0x4D, 0x4D);
    public static final Color WARNING = new Color(0xE3, 0xA0, 0x3B);

    // Bold typography with Helvetica and Comic Sans
    public static final Font FONT_TITLE = new Font("Helvetica-BlackOblique", Font.BOLD, 24);
    public static final Font FONT_SUBTITLE = new Font("Helvetica-BlackOblique", Font.BOLD, 16);
    public static final Font FONT_BODY = new Font("Comic Sans MS", Font.BOLD, 13);
    public static final Font FONT_BODY_BOLD = new Font("Comic Sans MS", Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font("Comic Sans MS", Font.BOLD, 12);
    public static final Font FONT_MONO = new Font("Comic Sans MS", Font.BOLD, 12);

    private Theme() {
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = !isEnabled() ? BG_HOVER
                        : getModel().isRollover() ? ACCENT_HOVER : ACCENT;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BODY_BOLD);
        btn.setForeground(BG_CANVAS);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        return btn;
    }

    public static JButton createGhostButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover() && isEnabled()) {
                    g2.setColor(BG_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BODY);
        btn.setForeground(TEXT_PRIMARY);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        return btn;
    }

    public static JButton createIconButton(String tooltip) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (getModel().isRollover() && isEnabled()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(BG_HOVER);
                    g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setToolTipText(tooltip);
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(34, 34));
        return btn;
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_CANVAS);
        scrollPane.setBackground(BG_CANVAS);
        scrollPane.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scrollPane.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
    }

    public static void styleSlider(JSlider slider) {
        slider.setOpaque(false);
        slider.setFocusable(false);
        slider.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        slider.setUI(new MinimalSliderUI(slider));
    }

    private static class DarkScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            this.thumbColor = new Color(0x2C, 0x35, 0x3D);
            this.trackColor = BG_CANVAS;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isThumbRollover() ? new Color(0x42, 0x4E, 0x59) : thumbColor);
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2,
                    Math.max(4, thumbBounds.width - 4), Math.max(4, thumbBounds.height - 4), 6, 6);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(BG_CANVAS);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }
    }

    private static class MinimalSliderUI extends BasicSliderUI {
        private boolean hovering = false;

        MinimalSliderUI(JSlider slider) {
            super(slider);
            slider.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovering = true;
                    slider.repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovering = false;
                    slider.repaint();
                }
            });
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(12, 12);
        }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int trackH = 4;
            int y = trackRect.y + (trackRect.height - trackH) / 2;

            g2.setColor(new Color(0x28, 0x30, 0x36));
            g2.fillRoundRect(trackRect.x, y, trackRect.width, trackH, trackH, trackH);

            int fillW = thumbRect.x + thumbRect.width / 2 - trackRect.x;
            fillW = Math.max(0, Math.min(trackRect.width, fillW));
            g2.setColor(hovering ? ACCENT_HOVER : ACCENT);
            g2.fillRoundRect(trackRect.x, y, fillW, trackH, trackH, trackH);
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            if (!hovering && !slider.getValueIsAdjusting()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int d = 12;
            int x = thumbRect.x + (thumbRect.width - d) / 2;
            int y = thumbRect.y + (thumbRect.height - d) / 2;
            g2.setColor(TEXT_PRIMARY);
            g2.fillOval(x, y, d, d);
            g2.dispose();
        }
    }
}
