package ui.common;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;

public final class Tables {
    private Tables() {
    }

    /** Read-only table. Columns listed in rightAligned are aligned right. */
    public static JScrollPane create(String[] headers, Object[][] rows, int width, int height,
            int... rightAligned) {
        JTable table = new JTable(new DefaultTableModel(rows, headers) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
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

        for (int i = 0; i < headers.length; i++) {
            boolean right = false;
            for (int column : rightAligned) {
                right |= column == i;
            }
            int alignment = right ? SwingConstants.RIGHT : SwingConstants.LEFT;
            boolean badge = headers[i].equals("Division");
            table.getColumnModel().getColumn(i).setCellRenderer(renderer(alignment, badge));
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

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.WHITE);
        scroll.setPreferredSize(new Dimension(width, height));
        return scroll;
    }

    private static DefaultTableCellRenderer renderer(int alignment, boolean badge) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setHorizontalAlignment(alignment);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setToolTipText(String.valueOf(value));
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