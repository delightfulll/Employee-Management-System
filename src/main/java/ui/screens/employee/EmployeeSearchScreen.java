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

/**
 * Search form where a user can find employees by ID, name, date of birth or SSN.
 *
 * The form adapts to the chosen search type (labels change, a second field appears for
 * names, SSN input is auto-formatted). One match opens the details page directly; several
 * matches open a results list.
 */
public final class EmployeeSearchScreen extends AbstractFormScreen {
    // The signed-in user (passed on to the next screens)
    private final AccountSession session;

    // Search type selector and the (up to) two input fields with their labels
    private JComboBox<String> searchType;
    private JTextField firstValue;
    private JTextField secondValue;
    private JLabel firstLabel;
    private JLabel secondLabel;
    private JButton search;
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     */
    public EmployeeSearchScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    /**
     * Returns the heading.
     *
     * @return the title
     */
    public String title() {
        return "Search employees";
    }

    @Override
    /**
     * Builds the search type selector and the input fields.
     *
     * @return the form body
     */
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

        // The second field (last name) is only needed for name searches
        secondLabel.setVisible(false);
        secondValue.setVisible(false);

        // Update labels and visible fields whenever the search type changes
        searchType.addActionListener(event -> {
            String selected = (String) searchType.getSelectedItem();
            firstLabel.setText(switch (selected) {
                case "Employee ID" -> "Employee ID";
                case "Name" -> "First name";
                case "Date of birth" -> "Date of birth (YYYY-MM-DD)";
                case "SSN" -> "SSN (XXX-XX-XXXX)";
                default -> "Search value";
            });
// Name search needs two fields: first and last name

            boolean nameSearch = "Name".equals(selected);
            secondLabel.setVisible(nameSearch);
            secondValue.setVisible(nameSearch);

            // SSN input is formatted automatically; other types accept free text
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
    /**
     * Builds the Search and Back buttons.
     *
     * @return the action bar
     */
    protected JPanel buildActionBar() {
        search = UiTheme.createButton("Search");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        search.addActionListener(event -> submit());
        return UiTheme.actions(search, back);
    }

    /**
     * Validates the input and runs the chosen search in the background.
     */
    private void submit() {
        String selected = (String) searchType.getSelectedItem();
        String value = firstValue.getText().strip();

        // A value is always required
        if (value.isEmpty()) {
            showError("Enter a search value.");
            return;
        }

        // The request is a task that calls the matching DAO method; the subtitle describes the search on the results page
        EmployeeDAO dao = new EmployeeDAO();
        Callable<List<EmployeeSearchResult>> request;
        String subtitle;

        try {
            switch (selected) {
                // Employee ID must be a whole number
                case "Employee ID" -> {
                    int id = Integer.parseInt(value);
                    subtitle = "Employee ID: " + id;
                    request = () -> dao.searchEmployeesById(id);
                }
                case "Name" -> {
                    // Name search needs both first and last name
                    String lastName = secondValue.getText().strip();
                    if (lastName.isEmpty()) {
                        showError("Enter the employee's last name.");
                        return;
                    }
                    subtitle = "Name: " + value + " " + lastName;
                    request = () -> dao.searchEmployeesByName(value, lastName);
                }
                // Date of birth must be YYYY-MM-DD
                case "Date of birth" -> {
                    LocalDate dob = LocalDate.parse(value);
                    subtitle = "Date of birth: " + dob;
                    request = () -> dao.searchEmployeesByDOB(dob);
                }
                // SSN must be fully formatted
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
            // Convert input errors to friendly messages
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
                // Search in the background; if there is exactly one match, also load the full record so it can be shown directly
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
                // No match: tell the user; one match: open its details; several matches: show a list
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

    /**
     * Result of a search: the matches and, if there was exactly one, its full record.
     */
    private record SearchOutcome(List<EmployeeSearchResult> results, Employee singleEmployee) {
    }

    @Override
    /**
     * Returns the default (Enter) button.
     *
     * @return the search button
     */
    public JButton defaultButton() {
        return search;
    }
}
