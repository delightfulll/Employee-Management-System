package ui.common;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Ellipse2D;

/** Round app emblem with two slowly expanding "pulse" rings. Only animates while it is visible. */
public final class BrandBadge extends JComponent {
    // Overall size of the badge, diameter of the colored disc and time (in nanoseconds) for one ring pulse
    private static final int SIZE = 104;
    private static final int DISC = 68;
    private static final long PERIOD_NS = 2_600_000_000L;

    // Start time, used to calculate the animation phase
    private final long origin = System.nanoTime();
    // Redraws about 30 times per second while running
    private final Timer timer = new Timer(33, event -> repaint());

    /**
     * Creates the badge with a fixed size.
     */
    public BrandBadge() {
        Dimension size = new Dimension(SIZE, SIZE);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        setOpaque(false);
        // Start the animation when the badge becomes visible and stop it when hidden, to save CPU
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    timer.start();
                } else {
                    timer.stop();
                }
            }
        });
    }

    /**
     * Paints the pulse rings, the disc and the briefcase symbol.
     *
     * @param graphics the graphics context supplied by Swing
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Center of the component
        double center = SIZE / 2.0;
        // How far through the pulse cycle we are (0 to 1)
        double phase = ((System.nanoTime() - origin) % PERIOD_NS) / (double) PERIOD_NS;

        Color accent = UiTheme.ACCENT;
        // Two rings, offset by half a cycle: each grows and fades out as it expands
        g2.setStroke(new BasicStroke(2f));
        for (int ring = 0; ring < 2; ring++) {
            // Ring position within its own cycle
            double p = (phase + ring * 0.5) % 1.0;
            // Radius grows from 40 to 52 pixels
            double radius = 40 + p * 12;
            // Transparency decreases as the ring grows
            int alpha = (int) Math.round(80 * (1 - p));
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), alpha));
            g2.draw(new Ellipse2D.Double(center - radius, center - radius, radius * 2, radius * 2));
        }

        // Light circle behind the disc
        g2.setColor(new Color(228, 233, 244));
        g2.fill(new Ellipse2D.Double(center - 40, center - 40, 80, 80));
        // Accent-colored disc
        g2.setColor(accent);
        g2.fill(new Ellipse2D.Double(center - DISC / 2.0, center - DISC / 2.0, DISC, DISC));

        // briefcase glyph (same drawing as before, scaled to the disc)
        // Briefcase glyph drawn on a 84x84 grid, scaled to fit the disc
        g2.translate(center, center);
        double scale = DISC / 84.0;
        g2.scale(scale, scale);
        g2.translate(-42, -42);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawRoundRect(27, 35, 30, 20, 5, 5);
        g2.drawRoundRect(36, 28, 12, 7, 3, 3);
        g2.drawLine(27, 44, 57, 44);
        g2.dispose();
    }
}