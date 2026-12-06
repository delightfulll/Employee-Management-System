package ui.common;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** White rounded panel with a soft shadow. */
public final class Card extends JPanel {
    public Card(LayoutManager layout, int padding) {
        super(layout);
        setOpaque(false);
        setBackground(UiTheme.WHITE);
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding + 4, padding));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(38, 48, 100, 10));
        for (int offset = 1; offset <= 4; offset++) {
            g2.fillRoundRect(0, offset, getWidth(), getHeight() - 4, 20, 20);
        }
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 5, 20, 20);
        g2.setColor(UiTheme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 5, 20, 20);
        g2.dispose();
    }
}