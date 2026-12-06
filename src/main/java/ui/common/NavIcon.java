package ui.common;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Small line icon on a translucent tile, used on menu buttons. */
public final class NavIcon implements Icon {
    public enum Kind { CHART, PLUS, LIST, SEARCH, MONEY, PERSON, UNDO, BRIEFCASE }

    private final Kind kind;

    public NavIcon(Kind kind) {
        this.kind = kind;
    }

    @Override
    public int getIconWidth() {
        return 42;
    }

    @Override
    public int getIconHeight() {
        return 42;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x, y);
        g.setColor(new Color(255, 255, 255, 36));
        g.fillRoundRect(0, 0, 42, 42, 12, 12);
        g.translate(9, 9);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case CHART -> {
                g.drawLine(5, 20, 5, 11);
                g.drawLine(12, 20, 12, 4);
                g.drawLine(19, 20, 19, 14);
            }
            case PLUS -> {
                g.drawLine(12, 5, 12, 19);
                g.drawLine(5, 12, 19, 12);
            }
            case LIST -> {
                for (int row = 6; row <= 18; row += 6) {
                    g.drawLine(4, row, 4, row);
                    g.drawLine(9, row, 20, row);
                }
            }
            case SEARCH -> {
                g.drawOval(4, 4, 12, 12);
                g.drawLine(15, 15, 20, 20);
            }
            case MONEY -> {
                g.drawLine(12, 2, 12, 22);
                g.drawArc(7, 5, 10, 7, 20, 250);
                g.drawArc(7, 12, 10, 7, 200, 250);
            }
            case PERSON -> {
                g.drawOval(8, 3, 8, 8);
                g.drawArc(4, 14, 16, 12, 0, 180);
            }
            case UNDO -> {
                g.drawLine(4, 9, 9, 4);
                g.drawLine(4, 9, 9, 14);
                g.drawLine(4, 9, 14, 9);
                g.drawArc(9, 9, 11, 11, -90, 180);
                g.drawLine(10, 20, 14, 20);
            }
            case BRIEFCASE -> {
                g.drawRoundRect(3, 8, 18, 12, 3, 3);
                g.drawRect(9, 4, 6, 4);
            }
        }
        g.dispose();
    }
}