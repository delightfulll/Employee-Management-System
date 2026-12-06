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

public abstract class AbstractReportDefinition implements ReportDefinition {
    protected final ScreenNavigator navigator;
    protected final AccountSession session;
    protected final ReportRepository repository;

    protected AbstractReportDefinition(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        this.navigator = navigator;
        this.session = session;
        this.repository = repository;
    }

    protected final void showHtmlDialog(String html) {
        if (html == null) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        JEditorPane output = createHtmlPane(html);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(760, 360));

        showCloseDialog(scroll);
    }

    protected final void showCloseDialog(Object content) {
        JButton close = UiTheme.createButton("Close");
        JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new Object[] { close }, close);
        JDialog dialog = pane.createDialog(navigator.parentFrame(), label());
        close.addActionListener(event -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(close);
        dialog.setVisible(true);
    }

    protected final void showFilterableDialog(
            String filterLabel,
            String allOption,
            String initialSelection,
            Set<String> options,
            Function<String, String> htmlBuilder) {
        String initialHtml = htmlBuilder.apply(initialSelection);
        if (initialHtml == null) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        JEditorPane output = createHtmlPane(initialHtml);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(760, 360));

        JComboBox<String> dialogFilter = UiTheme.createComboBox();
        dialogFilter.addItem(allOption);
        options.forEach(dialogFilter::addItem);
        dialogFilter.setSelectedItem(initialSelection);
        dialogFilter.setPreferredSize(new Dimension(260, 30));

        dialogFilter.addActionListener(event -> {
            String chosen = (String) dialogFilter.getSelectedItem();
            String updated = htmlBuilder.apply(chosen);
            output.setText(updated == null ? "" : updated);
            output.setCaretPosition(0);
        });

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

    private static JEditorPane createHtmlPane(String html) {
        JEditorPane output = new JEditorPane("text/html", html);
        output.setEditable(false);
        output.setBackground(UiTheme.WHITE);
        output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        output.setCaretPosition(0);
        return output;
    }

    protected static String reportHtml(String[] headers, List<String[]> rows) {
        if (rows.isEmpty()) {
            return null;
        }

        StringBuilder html = new StringBuilder("""
                <html>
                <body style="font-family: 'Avenir Next', sans-serif; font-size: 13px; color: #233044; margin: 0;">
                <table cellspacing="0" cellpadding="6" style="width: 100%; border-collapse: collapse;">
                <tr style="background-color: #f5f7fa; border-bottom: 1px solid #e1e6ed;">
                """);

        for (String header : headers) {
            html.append("<th align=\"left\" style=\"color: #30486e; font-weight: bold; border-bottom: 2px solid #e1e6ed;\">")
                    .append(escapeHtml(header))
                    .append("</th>");
        }
        html.append("</tr>");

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

    protected static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}