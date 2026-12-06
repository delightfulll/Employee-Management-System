package ui.screens.session;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import model.Employee;
import reports.MySqlReportRepository;
import ui.SalaryAdjustmentWindow;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.auth.SignInScreen;
import ui.screens.employee.AddEmployeeScreen;
import ui.screens.employee.EmployeeDetailsScreen;
import ui.screens.employee.EmployeeSearchScreen;
import ui.screens.employee.ViewEmployeesScreen;
import ui.screens.reports.ReportsScreen;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.util.Map;

/**
 * Main menu shown after a successful sign-in.
 *
 * The buttons depend on the user's role: HR administrators get the full set (reports,
 * add/view/search employees, salary management) while employees only see reports,
 * their own information and search. It only decides where to navigate; the actual
 * work is done by other screens and the DAO classes.
 */
public final class SessionDashboardScreen extends AbstractScreen {
    // The signed-in user, passed on to every screen opened from here
    private final AccountSession session;
    // The button triggered by Enter
    private JButton defaultBtn;

    /**
     * Creates the dashboard.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     */
    public SessionDashboardScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    /**
     * Returns a greeting heading using the user's first name (or username).
     *
     * @return the heading text
     */
    @Override
    public String title() {
        return "Hello, " + session.displayName() + "!";
    }

    /**
     * Builds the menu buttons for the user's role.
     *
     * @return the content panel
     */
    @Override
    public JPanel buildContent() {
        // Reports are available to every role
        JButton reports = UiTheme.navigationButton(
                "Reports",
                () -> navigator.showScreen(new ReportsScreen(navigator, session)));

        JButton logout = UiTheme.smallNavigationButton(
                "Log out",
                "↪",
                // Log out lands on the login screen (Back from there goes to the role menu).
                // Log out lands on the login screen (Back from there goes to the role menu).
                () -> navigator.showScreen(SignInScreen.forRole(navigator, session.role(), "")));

        // Pressing Enter opens Reports
        defaultBtn = reports;

        // ----- HR administrator menu -----
        if (session.role() == Role.HR_ADMIN) {
            // The Add and View buttons get their action listeners below because they need the other buttons to disable during loading
            JButton add = UiTheme.navigationButton("Add an employee", () -> {
            });
            JButton viewEmployees = UiTheme.navigationButton("View employees", () -> {
            });
            // Search goes straight to the search screen
            JButton search = UiTheme.navigationButton(
                    "Search employees",
                    () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));
            // Salary management opens in its own window
            JButton salaryManagement = UiTheme.navigationButton(
                    "Manage salary increases",
                    () -> SalaryAdjustmentWindow.open(navigator.parentFrame(), session));

            // Load job titles and divisions in the background before opening the Add form, because the form needs them for its drop-down lists
            add.addActionListener(event -> runRequest(
                    add,
                    () -> {
                        EmployeeDAO dao = new EmployeeDAO();
                        return new AddEmployeeData(dao.getJobTitles(), dao.getDivisions());
                    },
                    data -> navigator.showScreen(new AddEmployeeScreen(
                            navigator, session, data.jobTitles(), data.divisions())),
                    "The database could not load job titles and divisions.",
                    reports, viewEmployees, search, salaryManagement, logout));

            // Load the employee list (grouped by job title) before showing it
            viewEmployees.addActionListener(event -> runRequest(
                    viewEmployees,
                    () -> new MySqlReportRepository().employeesByTitle(),
                    members -> navigator.showScreen(
                            new ViewEmployeesScreen(navigator, session, members)),
                    "The database could not load employees.",
                    reports, add, search, salaryManagement, logout));

            // Order of the buttons on screen
            return UiTheme.navigationOptions(
                    reports, add, viewEmployees, search, salaryManagement, logout);
        }

        // ----- Employee menu -----
        JButton myInformation = UiTheme.navigationButton("My information", () -> {
        });
        JButton search = UiTheme.navigationButton(
                "Search employees",
                () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));

        // Loads the employee's own record when "My information" is clicked
        myInformation.addActionListener(event -> loadMyInformation(myInformation, reports, search, logout));

        return UiTheme.navigationOptions(reports, myInformation, search, logout);
    }

    /**
     * Loads the signed-in employee's own record and shows it.
     *
     * @param trigger the button that was clicked
     * @param otherButtons the other menu buttons to disable while loading
     */
    private void loadMyInformation(JButton trigger, JButton... otherButtons) {
        Integer employeeId = session.employeeId();
        // An employee account must be linked to an employee record
        if (employeeId == null || employeeId <= 0) {
            showError("Your account is not linked to a valid employee record.");
            return;
        }

        // Database access runs in the background
        runRequest(
                trigger,
                () -> new EmployeeDAO().getEmployeeForEdit(employeeId),
                (Employee employee) -> {
                    // Missing record: show an error; otherwise open the details screen in "own information" mode
                    if (employee == null) {
                        showError("Your employee record could not be found.");
                    } else {
                        navigator.showScreen(new EmployeeDetailsScreen(
                                navigator, employee, true, Map.of(), session));
                    }
                },
                "Your employee information could not be loaded.",
                otherButtons);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the Reports button
     */
    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

    /**
     * Holds the two lookup maps (job titles and divisions) that the Add form needs, so one background task can return both together.
     */
    private record AddEmployeeData(Map<Integer, String> jobTitles, Map<Integer, String> divisions) {
    }
}