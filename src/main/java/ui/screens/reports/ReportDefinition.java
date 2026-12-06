package ui.screens.reports;

import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Contract for one report that can appear in the Reports screen (Strategy pattern).
 *
 * The Reports screen only works with this interface: it lists every definition's label,
 * shows its parameter panel and calls run(). Adding a new report therefore means writing a
 * new class, with no change to the screen itself.
 */
public interface ReportDefinition {
    /**
     * Returns the name shown in the report drop-down.
     *
     * @return the report name
     */
    String label();

    /**
     * Returns the panel with the report's input fields (for example a month or a date range).
     *
     * @return the parameter panel, empty if the report needs no input
     */
    JPanel parameterPanel();

    /**
     * Validates the input, loads the data in the background and displays the report.
     *
     * @param trigger the Run button (disabled while the report loads)
     * @param backButton the Back button (disabled while the report loads)
     */
    void run(JButton trigger, JButton backButton);
}
