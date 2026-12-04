package ui.screens.reports;

import javax.swing.JButton;
import javax.swing.JPanel;

public interface ReportDefinition {
    String label();

    JPanel parameterPanel();

    void run(JButton trigger, JButton backButton);
}
