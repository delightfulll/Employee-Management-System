package ui.common;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** White rounded panel with a soft shadow. */
// Panel is made non-opaque because the rounded shape and shadow are drawn manually below
public final class Card extends JPanel {
    /**
     * Creates a card.
     *
     * @param layout layout manager for the card's contents
     * @param padding empty space, in pixels, between the card edge and its contents
     */
    public Card(LayoutManager layout, int padding) {
        super(layout);
        setOpaque(false);
        setBackground(UiTheme.WHITE);
        // Extra 4 pixels at the bottom leave room for the drop shadow
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding + 4, padding));
    }

    /**
     * Paints the card: a faint stacked shadow, a white rounded body and a thin border.
     *
     * @param graphics the graphics context supplied by Swing
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        // Work on a copy so the caller's graphics settings are not changed
        Graphics2D g2 = (Graphics2D) graphics.create();
        // Smooth the rounded edges
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Shadow: several translucent rounded rectangles, each one pixel lower than the last, create a soft blur
        g2.setColor(new Color(38, 48, 100, 10));
        for (int offset = 1; offset <= 4; offset++) {
            g2.fillRoundRect(0, offset, getWidth(), getHeight() - 4, 20, 20);
        }
        // Card body
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 5, 20, 20);
        // Border line
        g2.setColor(UiTheme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 5, 20, 20);
        // Release the copy
        g2.dispose();
    }
}