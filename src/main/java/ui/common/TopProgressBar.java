package ui.common;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Thin page-load style bar along the top of the window. Install it as the frame's glass pane;
 * call {@link #start()} when a request begins and {@link #finish()} when it ends.
 */
public final class TopProgressBar extends JComponent {
    private static final int BAR_HEIGHT = 3;

    private final Timer timer = new Timer(16, event -> tick());
    private int active;
    private double value;
    private float alpha;
    private boolean finishing;

    public TopProgressBar() {
        setOpaque(false);
    }

    /** Lets every mouse click pass through to the screen underneath. */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    public void start() {
        active++;
        if (active == 1) {
            value = 0.05;
            alpha = 1f;
            finishing = false;
            timer.start();
        }
    }

    public void finish() {
        active = Math.max(0, active - 1);
        if (active == 0) {
            finishing = true;
        }
    }

    private void tick() {
        if (finishing) {
            value += (1.0 - value) * 0.35;
            if (value > 0.995) {
                value = 1.0;
                alpha -= 0.07f;
            }
            if (alpha <= 0f) {
                alpha = 0f;
                finishing = false;
                timer.stop();
            }
        } else {
            value += (0.9 - value) * 0.03; // slows down as it nears the end, like a real page load
        }
        repaint(0, 0, getWidth(), BAR_HEIGHT + 2);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (alpha <= 0f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha)));
        int width = (int) Math.round(getWidth() * value);
        g2.setPaint(new GradientPaint(0, 0, new Color(60, 96, 170), Math.max(1, width), 0, new Color(110, 160, 235)));
        g2.fillRect(0, 0, width, BAR_HEIGHT);
        g2.setPaint(new GradientPaint(width - 70, 0, new Color(255, 255, 255, 0), width, 0, new Color(255, 255, 255, 150)));
        g2.fillRect(Math.max(0, width - 70), 0, Math.min(70, width), BAR_HEIGHT);
        g2.dispose();
    }
}