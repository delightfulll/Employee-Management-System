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
// Initials to draw (for example "JD") and the diameter of the circle in pixels
public final class AvatarIcon implements Icon {
    private final String initials;
    private final int size;

    /**
     * Creates an avatar.
     *
     * @param firstName first name (first letter is used)
     * @param lastName last name (first letter is used)
     * @param size diameter of the circle in pixels
     */
    public AvatarIcon(String firstName, String lastName, int size) {
        this.initials = initial(firstName) + initial(lastName);
        this.size = size;
    }

    /**
     * Returns the first letter of a name in upper case.
     *
     * @param name the name, which may be null or blank
     * @return the initial, or "" if there is none
     */
    private static String initial(String name) {
        return name == null || name.isBlank() ? "" : name.strip().substring(0, 1).toUpperCase();
    }

    @Override
    /**
     * Returns the icon width (equal to the diameter).
     *
     * @return width in pixels
     */
    public int getIconWidth() {
        return size;
    }

    @Override
    /**
     * Returns the icon height (equal to the diameter).
     *
     * @return height in pixels
     */
    public int getIconHeight() {
        return size;
    }

    @Override
    /**
     * Draws the circle and centers the initials inside it.
     *
     * @param component the component the icon is painted on
     * @param graphics the graphics context
     * @param x left edge of the icon
     * @param y top edge of the icon
     */
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        // Smooth edges for the circle and the text
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Pale circle background
        g2.setColor(new Color(228, 233, 244));
        g2.fillOval(x, y, size, size);
        // Initials in the accent color, with the font size proportional to the circle
        g2.setColor(UiTheme.ACCENT);
        g2.setFont(new Font("Avenir Next", Font.BOLD, size * 36 / 100));
        // FontMetrics lets us measure the text so it can be centered horizontally and vertically
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(initials,
                x + (size - metrics.stringWidth(initials)) / 2,
                y + (size - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }
}