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
    // Height of the bar in pixels
    private static final int BAR_HEIGHT = 3;

    // Timer for the animation (about 60 frames per second)
    private final Timer timer = new Timer(16, event -> tick());
    // Number of requests currently running; the bar stays visible until all of them finish
    private int active;
    // Fill level from 0 to 1, current opacity, and whether the bar is in its "finishing" phase
    private double value;
    private float alpha;
    private boolean finishing;

    /**
     * Creates the bar. It is transparent so only the colored strip is drawn.
     */
    public TopProgressBar() {
        setOpaque(false);
    }

    /** Lets every mouse click pass through to the screen underneath. */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    /**
     * Called when a background request begins. Only the first request starts the animation; later ones are counted.
     */
    public void start() {
        active++;
        // First active request: reset the bar and start animating
        if (active == 1) {
            value = 0.05;
            alpha = 1f;
            finishing = false;
            timer.start();
        }
    }

    /**
     * Called when a background request ends. The bar completes and fades out once no requests remain.
     */
    public void finish() {
        active = Math.max(0, active - 1);
        if (active == 0) {
            finishing = true;
        }
    }

    /**
     * Advances the animation by one frame.
     */
    private void tick() {
        // Finishing: rush to 100 percent, then fade out and stop the timer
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
            // Loading: creep toward 90 percent but never reach it until the request finishes
            value += (0.9 - value) * 0.03; // slows down as it nears the end, like a real page load
        }
        // Repaint only the strip along the top, not the whole window
        repaint(0, 0, getWidth(), BAR_HEIGHT + 2);
    }

    /**
     * Paints the colored bar with a bright highlight at its leading edge.
     *
     * @param graphics the graphics context supplied by Swing
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        // Nothing visible: skip painting
        if (alpha <= 0f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        // Apply the fade-out transparency
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha)));
        // Bar width is a fraction of the window width
        int width = (int) Math.round(getWidth() * value);
        // Blue gradient bar
        g2.setPaint(new GradientPaint(0, 0, new Color(60, 96, 170), Math.max(1, width), 0, new Color(110, 160, 235)));
        g2.fillRect(0, 0, width, BAR_HEIGHT);
        // Soft white glow at the leading edge
        g2.setPaint(new GradientPaint(width - 70, 0, new Color(255, 255, 255, 0), width, 0, new Color(255, 255, 255, 150)));
        g2.fillRect(Math.max(0, width - 70), 0, Math.min(70, width), BAR_HEIGHT);
        g2.dispose();
    }
}