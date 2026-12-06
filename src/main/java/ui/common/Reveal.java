package ui.common;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Wraps one component and fades/slides it into place. Call {@link #start} when the screen is
 * shown; until then (or after it finishes) the child is drawn normally.
 */
public final class Reveal extends JPanel {
    // How many pixels the child starts below its final position
    private final int rise;
    // Timer that drives the animation (about 66 frames per second)
    private final Timer timer = new Timer(15, event -> tick());
    // Animation progress from 0 (hidden) to 1 (fully shown); starts at 1 so it is visible when no animation runs
    private float progress = 1f;
    // Time at which the animation starts and how long it lasts, in milliseconds
    private long beginAt;
    private long durationMs = 1;

    /**
     * Creates a reveal wrapper.
     *
     * @param child the component to animate
     * @param rise distance in pixels the child slides up while it fades in
     */
    public Reveal(JComponent child, int rise) {
        super(new BorderLayout());
        this.rise = rise;
        setOpaque(false);
        add(child, BorderLayout.CENTER);
    }

    /** Hides the child, waits {@code delayMs}, then eases it in over {@code durationMs}. */
    public void start(int delayMs, int durationMs) {
        this.durationMs = Math.max(1, durationMs);
        this.beginAt = System.currentTimeMillis() + delayMs;
        setProgress(0f);
        timer.restart();
    }

    /** 0 = invisible and shifted down, 1 = fully shown. */
    public void setProgress(float value) {
        progress = Math.max(0f, Math.min(1f, value));
        repaint();
    }

    /**
     * Called by the timer on every frame to advance the animation.
     */
    private void tick() {
        long now = System.currentTimeMillis();
        // Delay has not elapsed yet: keep waiting
        if (now < beginAt) {
            return;
        }
        // Fraction of the animation completed
        float t = (now - beginAt) / (float) durationMs;
        if (t >= 1f) {
            timer.stop();
            setProgress(1f);
        } else {
            setProgress(t);
        }
    }

    /**
     * Draws the child with transparency and an upward offset while the animation is running.
     *
     * @param graphics the graphics context supplied by Swing
     */
    @Override
    public void paint(Graphics graphics) {
        // Animation finished: normal painting
        if (progress >= 1f) {
            super.paint(graphics);
            return;
        }
        // Cubic ease-out curve: moves quickly at first, then slows to a stop
        float inverse = 1f - progress;
        float eased = 1f - inverse * inverse * inverse;
        // Apply the fade (alpha) and the slide (vertical offset)
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, eased))));
        g2.translate(0, Math.round((1f - eased) * rise));
        super.paint(g2);
        g2.dispose();
    }
}