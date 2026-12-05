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
    private final int rise;
    private final Timer timer = new Timer(15, event -> tick());
    private float progress = 1f;
    private long beginAt;
    private long durationMs = 1;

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

    private void tick() {
        long now = System.currentTimeMillis();
        if (now < beginAt) {
            return;
        }
        float t = (now - beginAt) / (float) durationMs;
        if (t >= 1f) {
            timer.stop();
            setProgress(1f);
        } else {
            setProgress(t);
        }
    }

    @Override
    public void paint(Graphics graphics) {
        if (progress >= 1f) {
            super.paint(graphics);
            return;
        }
        float inverse = 1f - progress;
        float eased = 1f - inverse * inverse * inverse;
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, eased))));
        g2.translate(0, Math.round((1f - eased) * rise));
        super.paint(g2);
        g2.dispose();
    }
}