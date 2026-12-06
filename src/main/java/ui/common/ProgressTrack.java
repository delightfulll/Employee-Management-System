package ui.common;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** Rounded loading bar with a soft moving shimmer, like a web page's progress bar. */
public final class ProgressTrack extends JComponent {
    // Height of the bar in pixels
    private static final int HEIGHT = 10;
    // Current progress between 0.0 (empty) and 1.0 (full)
    private double value;

    /**
     * Creates a progress track with a fixed size of 360 by 10 pixels.
     */
    public ProgressTrack() {
        setOpaque(false);
        Dimension size = new Dimension(360, HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    // Clamp the value to the valid range, then redraw
    /** 0.0 to 1.0. */
    public void setValue(double value) {
        this.value = Math.max(0, Math.min(1, value));
        repaint();
    }

    /**
     * Paints the track, the filled portion and the moving shimmer highlight.
     *
     * @param graphics the graphics context supplied by Swing
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Width and height of the component
        int w = getWidth();
        int h = getHeight();

        // Empty track (light gray rounded bar)
        g2.setColor(new Color(222, 228, 238));
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

        // The filled part is never narrower than the bar height so the rounded end looks right
        double fill = Math.max(h, w * value);
        if (value > 0) {
            // Clip to a rounded shape so the fill has rounded ends
            g2.setClip(new RoundRectangle2D.Double(0, 0, fill, h, h, h));
            // Blue gradient fill
            g2.setPaint(new GradientPaint(0, 0, UiTheme.ACCENT, (float) fill, 0, new Color(86, 124, 200)));
            g2.fillRect(0, 0, (int) Math.ceil(fill), h);

            // Shimmer position is based on the clock, so it keeps moving each time the bar repaints
            double shimmerX = ((System.currentTimeMillis() % 1100) / 1100.0) * (fill + 80) - 80;
            // Shimmer highlight, left half: fades in
            g2.setPaint(new GradientPaint(
                    (float) shimmerX, 0, new Color(255, 255, 255, 0),
                    (float) shimmerX + 40, 0, new Color(255, 255, 255, 90)));
            g2.fillRect((int) shimmerX, 0, 40, h);
            // Shimmer highlight, right half: fades out
            g2.setPaint(new GradientPaint(
                    (float) shimmerX + 40, 0, new Color(255, 255, 255, 90),
                    (float) shimmerX + 80, 0, new Color(255, 255, 255, 0)));
            g2.fillRect((int) shimmerX + 40, 0, 40, h);
        }
        g2.dispose();
    }
}