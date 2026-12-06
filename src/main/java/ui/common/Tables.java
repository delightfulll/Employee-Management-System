package ui.common;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dimension;

/**
 * Factory for consistently styled read-only tables.
 *
 * Utility class: all methods are static and the constructor is private. Putting
 * table setup in one place avoids repeating the same styling in every report screen.
 */
public final class Tables {
    // Private constructor prevents instantiation
    private Tables() {
    }

    // Creates a table wrapped in a scroll pane.
    // @param headers column titles
    // @param rows table data, one array per row
    // @param width preferred width in pixels
    // @param height preferred height in pixels
    // @param rightAligned indexes of columns to right-align (usually numbers)
    /** Read-only table. Columns listed in rightAligned are aligned right. */
    public static JScrollPane create(String[] headers, Object[][] rows, int width, int height,
            int... rightAligned) {
        // Anonymous subclass of the table model that makes every cell read-only
        JTable table = new JTable(new DefaultTableModel(rows, headers) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        // Apply the application theme to the table
        table.setFont(UiTheme.REGULAR_FONT);
        table.setForeground(UiTheme.FOREGROUND);
        table.setBackground(UiTheme.WHITE);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(UiTheme.BORDER);
        table.setFocusable(false);
        table.setRowSelectionAllowed(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(width, 38));

        // Configure each column: alignment, cell renderer and header renderer
        for (int i = 0; i < headers.length; i++) {
            // Check whether this column is in the right-aligned list
            boolean right = false;
            for (int column : rightAligned) {
                right |= column == i;
            }
            int alignment = right ? SwingConstants.RIGHT : SwingConstants.LEFT;
            // A column titled "Division" is displayed as a small colored badge
            boolean badge = headers[i].equals("Division");
            table.getColumnModel().getColumn(i).setCellRenderer(renderer(alignment, badge));
            // Custom header look: themed background, bold accent-colored text
            table.getColumnModel().getColumn(i).setHeaderRenderer((t, value, selected, focus, row, column) -> {
                JLabel label = new JLabel(String.valueOf(value), alignment);
                label.setOpaque(true);
                label.setBackground(UiTheme.BACKGROUND);
                label.setForeground(UiTheme.ACCENT);
                label.setFont(UiTheme.BOLD_FONT);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return label;
            });
        }

        // Wrap in a scroll pane without a border
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.WHITE);
        scroll.setPreferredSize(new Dimension(width, height));
        return scroll;
    }

    /**
     * Creates a cell renderer with the chosen alignment and optional badge styling.
     *
     * @param alignment SwingConstants.LEFT or SwingConstants.RIGHT
     * @param badge true to show the text as a highlighted badge
     * @return the renderer
     */
    private static DefaultTableCellRenderer renderer(int alignment, boolean badge) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                // Let the default renderer set up the cell, but ignore selection and focus colors
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setHorizontalAlignment(alignment);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                // Tooltip shows the full text when a column is too narrow
                setToolTipText(String.valueOf(value));
                // Badge: HTML span with a background color; the text is escaped so characters in the data cannot be read as HTML
                if (badge) {
                    setText("<html><span style='background-color:#e4e9f4;color:#30486e'>&nbsp;"
                            + String.valueOf(value).replace("&", "&amp;").replace("<", "&lt;")
                            + "&nbsp;</span></html>");
                }
                return this;
            }
        };
    }
}