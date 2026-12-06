package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Base class for reports.
 *
 * Holds the collaborators every report needs (navigator, session, repository) and the
 * shared display helpers: HTML tables, a Close dialog and a dialog with a filter drop-down.
 * Concrete reports only supply their own input fields and data.
 */
public abstract class AbstractReportDefinition implements ReportDefinition {
    // Window services (dialogs, background requests)
    protected final ScreenNavigator navigator;
    // The signed-in user (some reports use the employee ID)
    protected final AccountSession session;
    // Source of report data (an interface, so no SQL appears in this package)
    protected final ReportRepository repository;

    /**
     * Stores the collaborators shared by all reports.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param repository where the report data comes from
     */
    protected AbstractReportDefinition(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        this.navigator = navigator;
        this.session = session;
        this.repository = repository;
    }

    /**
     * Shows report content in a scrollable HTML dialog.
     *
     * @param html the HTML to display, or null when the report has no rows
     */
    protected final void showHtmlDialog(String html) {
        // null means there is nothing to show
        if (html == null) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        // Read-only HTML pane inside a scroll pane
        JEditorPane output = createHtmlPane(html);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(760, 360));

        showCloseDialog(scroll);
    }

    /**
     * Shows any content in a dialog with a single themed Close button.
     *
     * @param content the component or message to display
     */
    protected final void showCloseDialog(Object content) {
        JButton close = UiTheme.createButton("Close");
        JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new Object[] { close }, close);
        JDialog dialog = pane.createDialog(navigator.parentFrame(), label());
        close.addActionListener(event -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(close);
        // Enter and Esc-style closing: Close is the default button
        dialog.setVisible(true);
    }

    /**
     * Shows a report dialog with a drop-down that changes what is displayed.
     *
     * @param filterLabel text next to the drop-down
     * @param allOption text of the "everything" entry
     * @param initialSelection which entry to select first
     * @param options the entries to offer after the "everything" entry
     * @param htmlBuilder creates the HTML for a chosen entry (null means no rows)
     */
    protected final void showFilterableDialog(
            String filterLabel,
            String allOption,
            String initialSelection,
            Set<String> options,
            Function<String, String> htmlBuilder) {
        // Build the first view; if nothing matches there is no dialog to show
        String initialHtml = htmlBuilder.apply(initialSelection);
        if (initialHtml == null) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        JEditorPane output = createHtmlPane(initialHtml);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(760, 360));

        // Drop-down: the "all" entry first, then each option
        JComboBox<String> dialogFilter = UiTheme.createComboBox();
        dialogFilter.addItem(allOption);
        options.forEach(dialogFilter::addItem);
        dialogFilter.setSelectedItem(initialSelection);
        dialogFilter.setPreferredSize(new Dimension(260, 30));

        // Changing the selection rebuilds the HTML in place
        dialogFilter.addActionListener(event -> {
            String chosen = (String) dialogFilter.getSelectedItem();
            String updated = htmlBuilder.apply(chosen);
            output.setText(updated == null ? "" : updated);
            output.setCaretPosition(0);
        });

        // Label and drop-down side by side above the report
        JPanel filterBar = new JPanel(new BorderLayout(10, 0));
        filterBar.setBackground(UiTheme.WHITE);
        filterBar.add(new JLabel(filterLabel), BorderLayout.WEST);
        filterBar.add(dialogFilter, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(UiTheme.WHITE);
        content.add(filterBar, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);

        showCloseDialog(content);
    }

    /**
     * Creates a read-only HTML viewer.
     *
     * @param html the HTML text
     * @return the configured editor pane
     */
    private static JEditorPane createHtmlPane(String html) {
        JEditorPane output = new JEditorPane("text/html", html);
        output.setEditable(false);
        output.setBackground(UiTheme.WHITE);
        output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        output.setCaretPosition(0);
        return output;
    }

    /**
     * Turns tabular data into a styled HTML table with zebra striping.
     *
     * @param headers the column titles
     * @param rows the data rows
     * @return the HTML, or null if there are no rows
     */
    protected static String reportHtml(String[] headers, List<String[]> rows) {
        if (rows.isEmpty()) {
            return null;
        }

        // Start of the HTML document and the header row
        StringBuilder html = new StringBuilder("""
                <html>
                <body style="font-family: 'Avenir Next', sans-serif; font-size: 13px; color: #233044; margin: 0;">
                <table cellspacing="0" cellpadding="6" style="width: 100%; border-collapse: collapse;">
                <tr style="background-color: #f5f7fa; border-bottom: 1px solid #e1e6ed;">
                """);

        // Header cells (escaped so data cannot inject markup)
        for (String header : headers) {
            html.append("<th align=\"left\" style=\"color: #30486e; font-weight: bold; border-bottom: 2px solid #e1e6ed;\">")
                    .append(escapeHtml(header))
                    .append("</th>");
        }
        html.append("</tr>");

        // Data rows with alternating background colors
        for (int r = 0; r < rows.size(); r++) {
            String bg = (r % 2 == 1) ? "#fafbfd" : "#ffffff";
            html.append("<tr style=\"background-color: ").append(bg).append(";\">");
            for (String cell : rows.get(r)) {
                html.append("<td style=\"border-bottom: 1px solid #eef1f5;\">")
                        .append(escapeHtml(cell == null ? "" : cell))
                        .append("</td>");
            }
            html.append("</tr>");
        }

        html.append("</table></body></html>");
        return html.toString();
    }

    /**
     * Escapes the characters that have a special meaning in HTML so data is shown as plain text.
     *
     * @param text the raw text
     * @return the escaped text
     */
    protected static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}