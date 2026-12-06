package ui.common;

import auth.AccountService;

import javax.swing.JButton;
import javax.swing.JFrame;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Services the application window offers to screens.
 *
 * Screens depend on this interface rather than on the concrete window class
 * (dependency inversion). That removes the circular dependency between window and
 * screens and makes it possible to test a screen with a fake navigator.
 */
public interface ScreenNavigator {
    /**
     * Replaces the current page with another screen.
     *
     * @param screen the screen to display
     */
    void showScreen(Screen screen);

    /**
     * Runs a long task in the background and then reports back on the UI thread.
     * While it runs the progress bar is shown and the trigger and other buttons are
     * disabled to prevent double clicks.
     *
     * @param trigger the button that started the task
     * @param request the background work
     * @param onSuccess handler for the result, run on the UI thread
     * @param errorMessage message shown if the work fails
     * @param otherButtons more buttons to disable while it runs
     * @param <T> the result type
     */
    <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons);

    /**
     * Shows an error dialog.
     *
     * @param message the text to display
     */
    void showError(String message);

    /**
     * Shows an information dialog.
     *
     * @param message the text to display
     */
    void showInfo(String message);

    /**
     * Gives access to the window frame, used as the parent of dialogs.
     *
     * @return the main frame
     */
    JFrame parentFrame();

    /**
     * Resizes the window to fit the current screen's content.
     */
    void packWindow();

    /**
     * Gives screens access to the shared account service.
     *
     * @return the account service
     */
    AccountService accountService();

    /**
     * Tells whether this window is the main application window (as opposed to a standalone tool window).
     *
     * @return true for the main window
     */
    boolean isMainApplication();
}
