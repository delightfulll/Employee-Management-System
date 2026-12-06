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
    private static final int HEIGHT = 10;
    private double value;

    public ProgressTrack() {
        setOpaque(false);
        Dimension size = new Dimension(360, HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    /** 0.0 to 1.0. */
    public void setValue(double value) {
        this.value = Math.max(0, Math.min(1, value));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        g2.setColor(new Color(222, 228, 238));
        g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

        double fill = Math.max(h, w * value);
        if (value > 0) {
            g2.setClip(new RoundRectangle2D.Double(0, 0, fill, h, h, h));
            g2.setPaint(new GradientPaint(0, 0, UiTheme.ACCENT, (float) fill, 0, new Color(86, 124, 200)));
            g2.fillRect(0, 0, (int) Math.ceil(fill), h);

            double shimmerX = ((System.currentTimeMillis() % 1100) / 1100.0) * (fill + 80) - 80;
            g2.setPaint(new GradientPaint(
                    (float) shimmerX, 0, new Color(255, 255, 255, 0),
                    (float) shimmerX + 40, 0, new Color(255, 255, 255, 90)));
            g2.fillRect((int) shimmerX, 0, 40, h);
            g2.setPaint(new GradientPaint(
                    (float) shimmerX + 40, 0, new Color(255, 255, 255, 90),
                    (float) shimmerX + 80, 0, new Color(255, 255, 255, 0)));
            g2.fillRect((int) shimmerX + 40, 0, 40, h);
        }
        g2.dispose();
    }
}