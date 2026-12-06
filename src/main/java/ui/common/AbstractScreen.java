package ui.common;

import javax.swing.JButton;
import javax.swing.JTextField;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Base class for all screens.
 *
 * It stores the navigator (the screen's only link to the window, which keeps
 * coupling low) and provides helpers shared by every screen: running database
 * work in the background, showing messages, and validating common input formats.
 */
public abstract class AbstractScreen implements Screen {
    // The screen's gateway to the window: used to change screens and show dialogs
    protected final ScreenNavigator navigator;

    /**
     * Creates a screen.
     *
     * @param navigator the window controller; must not be null
     * @throws NullPointerException if navigator is null
     */
    protected AbstractScreen(ScreenNavigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    /**
     * Runs a task off the user-interface thread so the window stays responsive.
     * The call is forwarded to the navigator, which handles the progress bar, disabling
     * buttons and error messages.
     *
     * @param trigger the button that started the task (disabled while it runs)
     * @param request the work to do in the background (for example a database call)
     * @param onSuccess code to run on the UI thread with the result
     * @param errorMessage text shown if the task fails
     * @param otherButtons additional buttons to disable while the task runs
     * @param <T> the type of result the task produces
     */
    protected final <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons) {
        navigator.runRequest(trigger, request, onSuccess, errorMessage, otherButtons);
    }

    /**
     * Shows an error dialog.
     *
     * @param message the text to display
     */
    protected final void showError(String message) {
        navigator.showError(message);
    }

    /**
     * Shows an information dialog.
     *
     * @param message the text to display
     */
    protected final void showInfo(String message) {
        navigator.showInfo(message);
    }

    /**
     * Reads a text field and insists that it is not empty.
     *
     * @param field the text field to read
     * @param label the field's name used in the error message
     * @return the trimmed text
     * @throws IllegalArgumentException if the field is blank
     */
    protected static String required(JTextField field, String label) {
        String value = field.getText().strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value;
    }

    /**
     * Converts null to an empty string so it can be placed safely in text fields.
     *
     * @param value a string that may be null
     * @return the same string, or "" if null
     */
    protected static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * Validates an SSN in ###-##-#### format.
     *
     * @param value the text to check
     * @return the trimmed SSN
     * @throws IllegalArgumentException if the format is wrong
     */
    protected static String requireFormattedSsn(String value) {
        String ssn = value == null ? "" : value.strip();
        if (!ssn.matches("[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "Enter SSN in XXX-XX-XXXX format (e.g. 123-45-6789).");
        }
        return ssn;
    }

    /**
     * Validates a phone number in ###-###-#### format.
     *
     * @param value the text to check
     * @param label the field's name used in the error message
     * @return the trimmed phone number
     * @throws IllegalArgumentException if the format is wrong
     */
    protected static String requireFormattedPhone(String value, String label) {
        String phone = value == null ? "" : value.strip();
        if (!phone.matches("[0-9]{3}-[0-9]{3}-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "Enter " + label + " as a 10-digit number (XXX-XXX-XXXX).");
        }
        return phone;
    }

    /**
     * Validates a five-digit ZIP code.
     *
     * @param value the text to check
     * @return the trimmed ZIP code
     * @throws IllegalArgumentException if it is not exactly five digits
     */
    protected static String requireValidZip(String value) {
        String zip = value == null ? "" : value.strip();
        if (!zip.matches("[0-9]{5}")) {
            throw new IllegalArgumentException("Enter a valid 5-digit ZIP code.");
        }
        return zip;
    }
}
