package ui.common;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Circle showing a person's initials. */
public final class AvatarIcon implements Icon {
    private final String initials;
    private final int size;

    public AvatarIcon(String firstName, String lastName, int size) {
        this.initials = initial(firstName) + initial(lastName);
        this.size = size;
    }

    private static String initial(String name) {
        return name == null || name.isBlank() ? "" : name.strip().substring(0, 1).toUpperCase();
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
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(228, 233, 244));
        g2.fillOval(x, y, size, size);
        g2.setColor(UiTheme.ACCENT);
        g2.setFont(new Font("Avenir Next", Font.BOLD, size * 36 / 100));
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(initials,
                x + (size - metrics.stringWidth(initials)) / 2,
                y + (size - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }
}