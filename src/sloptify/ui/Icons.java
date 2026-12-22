package sloptify.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

// Custom anti-aliased vector icons
public final class Icons {

    public enum Type {
        PLAY, PAUSE, NEXT, PREVIOUS, SHUFFLE, REPEAT,
        VOLUME, MUTE, SEARCH, MUSIC, PLAYLIST, QUEUE,
        PLUS, EDIT, TRASH, FOLDER, DATABASE
    }

    private Icons() {
    }

    public static Icon of(Type type, int size, Color color) {
        return new VectorIcon(type, size, color);
    }

    private static class VectorIcon implements Icon {
        private final Type type;
        private final int size;
        private final Color color;

        VectorIcon(Type type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.setColor(color);
            float strokeW = Math.max(1.4f, size / 10.5f);
            g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            float s = size;
            switch (type) {
                case PLAY -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.28f, s * 0.18f);
                    p.lineTo(s * 0.82f, s * 0.50f);
                    p.lineTo(s * 0.28f, s * 0.82f);
                    p.closePath();
                    g2.fill(p);
                }
                case PAUSE -> {
                    float w = s * 0.18f;
                    float h = s * 0.62f;
                    float top = s * 0.19f;
                    g2.fillRoundRect(Math.round(s * 0.24f), Math.round(top), Math.round(w), Math.round(h), 3, 3);
                    g2.fillRoundRect(Math.round(s * 0.58f), Math.round(top), Math.round(w), Math.round(h), 3, 3);
                }
                case NEXT -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.20f, s * 0.22f);
                    p.lineTo(s * 0.64f, s * 0.50f);
                    p.lineTo(s * 0.20f, s * 0.78f);
                    p.closePath();
                    g2.fill(p);
                    g2.fillRoundRect(Math.round(s * 0.70f), Math.round(s * 0.22f),
                            Math.max(2, Math.round(s * 0.11f)), Math.round(s * 0.56f), 2, 2);
                }
                case PREVIOUS -> {
                    g2.fillRoundRect(Math.round(s * 0.19f), Math.round(s * 0.22f),
                            Math.max(2, Math.round(s * 0.11f)), Math.round(s * 0.56f), 2, 2);
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.80f, s * 0.22f);
                    p.lineTo(s * 0.36f, s * 0.50f);
                    p.lineTo(s * 0.80f, s * 0.78f);
                    p.closePath();
                    g2.fill(p);
                }
                case SHUFFLE -> {
                    Path2D p1 = new Path2D.Float();
                    p1.moveTo(s * 0.15f, s * 0.30f);
                    p1.lineTo(s * 0.38f, s * 0.30f);
                    p1.lineTo(s * 0.62f, s * 0.70f);
                    p1.lineTo(s * 0.84f, s * 0.70f);
                    g2.draw(p1);

                    Path2D p2 = new Path2D.Float();
                    p2.moveTo(s * 0.15f, s * 0.70f);
                    p2.lineTo(s * 0.38f, s * 0.70f);
                    p2.lineTo(s * 0.62f, s * 0.30f);
                    p2.lineTo(s * 0.84f, s * 0.30f);
                    g2.draw(p2);

                    drawArrowHead(g2, s * 0.84f, s * 0.30f, s * 0.11f);
                    drawArrowHead(g2, s * 0.84f, s * 0.70f, s * 0.11f);
                }
                case REPEAT -> {
                    g2.drawRoundRect(Math.round(s * 0.18f), Math.round(s * 0.26f),
                            Math.round(s * 0.64f), Math.round(s * 0.48f), 6, 6);
                    drawArrowHead(g2, s * 0.72f, s * 0.26f, s * 0.10f);
                }
                case VOLUME -> {
                    Path2D speaker = new Path2D.Float();
                    speaker.moveTo(s * 0.16f, s * 0.38f);
                    speaker.lineTo(s * 0.34f, s * 0.38f);
                    speaker.lineTo(s * 0.54f, s * 0.20f);
                    speaker.lineTo(s * 0.54f, s * 0.80f);
                    speaker.lineTo(s * 0.34f, s * 0.62f);
                    speaker.lineTo(s * 0.16f, s * 0.62f);
                    speaker.closePath();
                    g2.fill(speaker);
                    g2.drawArc(Math.round(s * 0.56f), Math.round(s * 0.32f),
                            Math.round(s * 0.18f), Math.round(s * 0.36f), -55, 110);
                    g2.drawArc(Math.round(s * 0.62f), Math.round(s * 0.22f),
                            Math.round(s * 0.24f), Math.round(s * 0.56f), -55, 110);
                }
                case MUTE -> {
                    Path2D speaker = new Path2D.Float();
                    speaker.moveTo(s * 0.16f, s * 0.38f);
                    speaker.lineTo(s * 0.34f, s * 0.38f);
                    speaker.lineTo(s * 0.54f, s * 0.20f);
                    speaker.lineTo(s * 0.54f, s * 0.80f);
                    speaker.lineTo(s * 0.34f, s * 0.62f);
                    speaker.lineTo(s * 0.16f, s * 0.62f);
                    speaker.closePath();
                    g2.fill(speaker);
                    g2.drawLine(Math.round(s * 0.66f), Math.round(s * 0.36f),
                            Math.round(s * 0.86f), Math.round(s * 0.64f));
                    g2.drawLine(Math.round(s * 0.86f), Math.round(s * 0.36f),
                            Math.round(s * 0.66f), Math.round(s * 0.64f));
                }
                case SEARCH -> {
                    g2.drawOval(Math.round(s * 0.18f), Math.round(s * 0.18f),
                            Math.round(s * 0.46f), Math.round(s * 0.46f));
                    g2.drawLine(Math.round(s * 0.58f), Math.round(s * 0.58f),
                            Math.round(s * 0.82f), Math.round(s * 0.82f));
                }
                case MUSIC -> {
                    g2.drawLine(Math.round(s * 0.38f), Math.round(s * 0.70f),
                            Math.round(s * 0.38f), Math.round(s * 0.22f));
                    g2.drawLine(Math.round(s * 0.38f), Math.round(s * 0.22f),
                            Math.round(s * 0.76f), Math.round(s * 0.16f));
                    g2.drawLine(Math.round(s * 0.76f), Math.round(s * 0.16f),
                            Math.round(s * 0.76f), Math.round(s * 0.62f));
                    g2.fillOval(Math.round(s * 0.20f), Math.round(s * 0.62f),
                            Math.round(s * 0.22f), Math.round(s * 0.18f));
                    g2.fillOval(Math.round(s * 0.58f), Math.round(s * 0.54f),
                            Math.round(s * 0.22f), Math.round(s * 0.18f));
                }
                case PLAYLIST -> {
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.28f),
                            Math.round(s * 0.62f), Math.round(s * 0.28f));
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.50f),
                            Math.round(s * 0.62f), Math.round(s * 0.50f));
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.72f),
                            Math.round(s * 0.46f), Math.round(s * 0.72f));
                    g2.fillOval(Math.round(s * 0.64f), Math.round(s * 0.62f),
                            Math.round(s * 0.20f), Math.round(s * 0.16f));
                    g2.drawLine(Math.round(s * 0.80f), Math.round(s * 0.68f),
                            Math.round(s * 0.80f), Math.round(s * 0.36f));
                }
                case QUEUE -> {
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.26f),
                            Math.round(s * 0.82f), Math.round(s * 0.26f));
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.50f),
                            Math.round(s * 0.82f), Math.round(s * 0.50f));
                    g2.drawLine(Math.round(s * 0.18f), Math.round(s * 0.74f),
                            Math.round(s * 0.60f), Math.round(s * 0.74f));
                }
                case PLUS -> {
                    g2.drawLine(Math.round(s * 0.50f), Math.round(s * 0.20f),
                            Math.round(s * 0.50f), Math.round(s * 0.80f));
                    g2.drawLine(Math.round(s * 0.20f), Math.round(s * 0.50f),
                            Math.round(s * 0.80f), Math.round(s * 0.50f));
                }
                case EDIT -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.22f, s * 0.78f);
                    p.lineTo(s * 0.26f, s * 0.60f);
                    p.lineTo(s * 0.68f, s * 0.18f);
                    p.lineTo(s * 0.82f, s * 0.32f);
                    p.lineTo(s * 0.40f, s * 0.74f);
                    p.closePath();
                    g2.draw(p);
                }
                case TRASH -> {
                    g2.drawLine(Math.round(s * 0.22f), Math.round(s * 0.28f),
                            Math.round(s * 0.78f), Math.round(s * 0.28f));
                    g2.drawLine(Math.round(s * 0.38f), Math.round(s * 0.18f),
                            Math.round(s * 0.62f), Math.round(s * 0.18f));
                    g2.drawRoundRect(Math.round(s * 0.28f), Math.round(s * 0.28f),
                            Math.round(s * 0.44f), Math.round(s * 0.54f), 3, 3);
                }
                case FOLDER -> {
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.16f, s * 0.26f);
                    p.lineTo(s * 0.42f, s * 0.26f);
                    p.lineTo(s * 0.50f, s * 0.34f);
                    p.lineTo(s * 0.84f, s * 0.34f);
                    p.lineTo(s * 0.84f, s * 0.76f);
                    p.lineTo(s * 0.16f, s * 0.76f);
                    p.closePath();
                    g2.draw(p);
                }
                case DATABASE -> {
                    g2.drawOval(Math.round(s * 0.22f), Math.round(s * 0.16f),
                            Math.round(s * 0.56f), Math.round(s * 0.20f));
                    g2.drawLine(Math.round(s * 0.22f), Math.round(s * 0.26f),
                            Math.round(s * 0.22f), Math.round(s * 0.74f));
                    g2.drawLine(Math.round(s * 0.78f), Math.round(s * 0.26f),
                            Math.round(s * 0.78f), Math.round(s * 0.74f));
                    g2.drawArc(Math.round(s * 0.22f), Math.round(s * 0.40f),
                            Math.round(s * 0.56f), Math.round(s * 0.20f), 180, 180);
                    g2.drawArc(Math.round(s * 0.22f), Math.round(s * 0.64f),
                            Math.round(s * 0.56f), Math.round(s * 0.20f), 180, 180);
                }
            }
            g2.dispose();
        }

        private void drawArrowHead(Graphics2D g2, float x, float y, float d) {
            g2.drawLine(Math.round(x - d), Math.round(y - d), Math.round(x), Math.round(y));
            g2.drawLine(Math.round(x - d), Math.round(y + d), Math.round(x), Math.round(y));
        }
    }
}
