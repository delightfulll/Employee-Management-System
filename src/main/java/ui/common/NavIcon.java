package ui.common;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Small line icon on a translucent tile, used on menu buttons. */
/**
 * Icon shown on a menu button.
 *
 * Each icon is drawn with Java 2D primitives (lines and shapes) instead of image
 * files, so no external resources are needed and the icons stay sharp at any size.
 * The Kind enum selects which symbol to draw.
 */
public final class NavIcon implements Icon {
    // The available symbols
    public enum Kind { CHART, PLUS, LIST, SEARCH, MONEY, PERSON, UNDO, BRIEFCASE }

    // Which symbol this instance draws
    private final Kind kind;

    /**
     * Creates an icon.
     *
     * @param kind which symbol to draw
     */
    public NavIcon(Kind kind) {
        this.kind = kind;
    }

    @Override
    /**
     * Returns the icon width.
     *
     * @return 42 pixels
     */
    public int getIconWidth() {
        return 42;
    }

    @Override
    /**
     * Returns the icon height.
     *
     * @return 42 pixels
     */
    public int getIconHeight() {
        return 42;
    }

    @Override
    /**
     * Draws the tile and the selected symbol.
     *
     * @param component the component the icon is painted on
     * @param graphics the graphics context
     * @param x left edge of the icon
     * @param y top edge of the icon
     */
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Move the origin to the icon position so symbols can use simple coordinates
        g.translate(x, y);
        // Translucent white rounded tile as the background
        g.setColor(new Color(255, 255, 255, 36));
        g.fillRoundRect(0, 0, 42, 42, 12, 12);
        // Offset the symbols inside the tile and draw them in white with rounded line ends
        g.translate(9, 9);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Choose the symbol to draw
        switch (kind) {
            // Bar chart: three vertical bars
            case CHART -> {
                g.drawLine(5, 20, 5, 11);
                g.drawLine(12, 20, 12, 4);
                g.drawLine(19, 20, 19, 14);
            }
            // Plus sign
            case PLUS -> {
                g.drawLine(12, 5, 12, 19);
                g.drawLine(5, 12, 19, 12);
            }
            // List: three bullet dots, each with a line of text next to it
            case LIST -> {
                for (int row = 6; row <= 18; row += 6) {
                    g.drawLine(4, row, 4, row);
                    g.drawLine(9, row, 20, row);
                }
            }
            // Magnifying glass: circle plus handle
            case SEARCH -> {
                g.drawOval(4, 4, 12, 12);
                g.drawLine(15, 15, 20, 20);
            }
            // Dollar sign made of a vertical line and two arcs
            case MONEY -> {
                g.drawLine(12, 2, 12, 22);
                g.drawArc(7, 5, 10, 7, 20, 250);
                g.drawArc(7, 12, 10, 7, 200, 250);
            }
            // Person: head (circle) and shoulders (arc)
            case PERSON -> {
                g.drawOval(8, 3, 8, 8);
                g.drawArc(4, 14, 16, 12, 0, 180);
            }
            // Undo: arrow head, then curved tail
            case UNDO -> {
                g.drawLine(4, 9, 9, 4);
                g.drawLine(4, 9, 9, 14);
                g.drawLine(4, 9, 14, 9);
                g.drawArc(9, 9, 11, 11, -90, 180);
                g.drawLine(10, 20, 14, 20);
            }
            // Briefcase: body and handle
            case BRIEFCASE -> {
                g.drawRoundRect(3, 8, 18, 12, 3, 3);
                g.drawRect(9, 4, 6, 4);
            }
        }
        g.dispose();
    }
}