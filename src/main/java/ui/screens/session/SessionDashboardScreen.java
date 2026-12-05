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

public final class SessionDashboardScreen extends AbstractScreen {
    private final AccountSession session;
    private JButton defaultBtn;

    public SessionDashboardScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    public String title() {
        return "Hello, " + session.displayName() + "!";
    }

    @Override
    public JPanel buildContent() {
        JButton reports = UiTheme.navigationButton(
                "Reports",
                () -> navigator.showScreen(new ReportsScreen(navigator, session)));

        JButton logout = UiTheme.smallNavigationButton(
                "Log out",
                "↪",
                // Log out lands on the login screen (Back from there goes to the role menu).
                () -> navigator.showScreen(SignInScreen.forRole(navigator, session.role(), "")));

        defaultBtn = reports;

        if (session.role() == Role.HR_ADMIN) {
            JButton add = UiTheme.navigationButton("Add an employee", () -> {
            });
            JButton viewEmployees = UiTheme.navigationButton("View employees", () -> {
            });
            JButton search = UiTheme.navigationButton(
                    "Search employees",
                    () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));
            JButton salaryManagement = UiTheme.navigationButton(
                    "Manage salary increases",
                    () -> SalaryAdjustmentWindow.open(navigator.parentFrame(), session));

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

            viewEmployees.addActionListener(event -> runRequest(
                    viewEmployees,
                    () -> new MySqlReportRepository().employeesByTitle(),
                    members -> navigator.showScreen(
                            new ViewEmployeesScreen(navigator, session, members)),
                    "The database could not load employees.",
                    reports, add, search, salaryManagement, logout));

            return UiTheme.navigationOptions(
                    reports, add, viewEmployees, search, salaryManagement, logout);
        }

        JButton myInformation = UiTheme.navigationButton("My information", () -> {
        });
        JButton search = UiTheme.navigationButton(
                "Search employees",
                () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));

        myInformation.addActionListener(event -> loadMyInformation(myInformation, reports, search, logout));

        return UiTheme.navigationOptions(reports, myInformation, search, logout);
    }

    private void loadMyInformation(JButton trigger, JButton... otherButtons) {
        Integer employeeId = session.employeeId();
        if (employeeId == null || employeeId <= 0) {
            showError("Your account is not linked to a valid employee record.");
            return;
        }

        runRequest(
                trigger,
                () -> new EmployeeDAO().getEmployeeForEdit(employeeId),
                (Employee employee) -> {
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

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

    private record AddEmployeeData(Map<Integer, String> jobTitles, Map<Integer, String> divisions) {
    }
}