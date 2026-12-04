package ui.screens.employee;

import auth.AccountSession;
import dao.EmployeeDAO;
import dao.EmployeeDAO.EmployeeSearchResult;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

public final class EmployeeSearchScreen extends AbstractFormScreen {
    private final AccountSession session;

    private JComboBox<String> searchType;
    private JTextField firstValue;
    private JTextField secondValue;
    private JLabel firstLabel;
    private JLabel secondLabel;
    private JButton search;
    private JButton back;

    public EmployeeSearchScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    public String title() {
        return "Search employees";
    }

    @Override
    protected JPanel buildFormBody() {
        String[] searchOptions = { "Employee ID", "Name", "Date of birth", "SSN" };
        searchType = UiTheme.createComboBox(searchOptions);
        firstValue = new JTextField(22);
        secondValue = new JTextField(22);

        firstLabel = new JLabel("Employee ID");
        secondLabel = new JLabel("Last name");

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Search by", searchType);
        UiTheme.addField(fields, firstLabel, firstValue);
        UiTheme.addField(fields, secondLabel, secondValue);

        secondLabel.setVisible(false);
        secondValue.setVisible(false);

        searchType.addActionListener(event -> {
            String selected = (String) searchType.getSelectedItem();
            firstLabel.setText(switch (selected) {
                case "Employee ID" -> "Employee ID";
                case "Name" -> "First name";
                case "Date of birth" -> "Date of birth (YYYY-MM-DD)";
                case "SSN" -> "SSN (XXX-XX-XXXX)";
                default -> "Search value";
            });

            boolean nameSearch = "Name".equals(selected);
            secondLabel.setVisible(nameSearch);
            secondValue.setVisible(nameSearch);

            if ("SSN".equals(selected)) {
                UiTheme.installSsnFormatter(firstValue);
            } else {
                UiTheme.clearDocumentFilter(firstValue);
            }
            firstValue.setText("");
            secondValue.setText("");
            navigator.packWindow();
        });

        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        search = UiTheme.createButton("Search");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        search.addActionListener(event -> submit());
        return UiTheme.actions(search, back);
    }

    private void submit() {
        String selected = (String) searchType.getSelectedItem();
        String value = firstValue.getText().strip();

        if (value.isEmpty()) {
            showError("Enter a search value.");
            return;
        }

        EmployeeDAO dao = new EmployeeDAO();
        Callable<List<EmployeeSearchResult>> request;
        String subtitle;

        try {
            switch (selected) {
                case "Employee ID" -> {
                    int id = Integer.parseInt(value);
                    subtitle = "Employee ID: " + id;
                    request = () -> dao.searchEmployeesById(id);
                }
                case "Name" -> {
                    String lastName = secondValue.getText().strip();
                    if (lastName.isEmpty()) {
                        showError("Enter the employee's last name.");
                        return;
                    }
                    subtitle = "Name: " + value + " " + lastName;
                    request = () -> dao.searchEmployeesByName(value, lastName);
                }
                case "Date of birth" -> {
                    LocalDate dob = LocalDate.parse(value);
                    subtitle = "Date of birth: " + dob;
                    request = () -> dao.searchEmployeesByDOB(dob);
                }
                case "SSN" -> {
                    String formattedSsn = requireFormattedSsn(value);
                    subtitle = "SSN match";
                    request = () -> dao.searchEmployeesBySSN(formattedSsn);
                }
                default -> {
                    showError("Select a valid search type.");
                    return;
                }
            }
        } catch (NumberFormatException e) {
            showError("Enter a valid numeric employee ID.");
            return;
        } catch (DateTimeParseException e) {
            showError("Enter the date of birth in YYYY-MM-DD format.");
            return;
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        runRequest(
                search,
                () -> {
                    List<EmployeeSearchResult> results = request.call();
                    if (results.size() == 1) {
                        Employee single = dao.getEmployeeForEdit(
                                results.get(0).employee().getEmpID());
                        return new SearchOutcome(results, single);
                    }
                    return new SearchOutcome(results, null);
                },
                outcome -> {
                    if (outcome.results().isEmpty()) {
                        showError("No matching employee was found.");
                    } else if (outcome.results().size() == 1) {
                        if (outcome.singleEmployee() == null) {
                            showError("No matching employee was found.");
                        } else {
                            navigator.showScreen(new EmployeeDetailsScreen(
                                    navigator, outcome.singleEmployee(), false, Map.of(), session));
                        }
                    } else {
                        navigator.showScreen(new EmployeeSearchResultsScreen(
                                navigator, session, subtitle, outcome.results()));
                    }
                },
                "The database could not search for the employee.",
                back);
    }

    private record SearchOutcome(List<EmployeeSearchResult> results, Employee singleEmployee) {
    }

    @Override
    public JButton defaultButton() {
        return search;
    }
}
