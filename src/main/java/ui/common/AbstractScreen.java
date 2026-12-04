package ui.common;

import javax.swing.JButton;
import javax.swing.JTextField;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public abstract class AbstractScreen implements Screen {
    protected final ScreenNavigator navigator;

    protected AbstractScreen(ScreenNavigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    protected final <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons) {
        navigator.runRequest(trigger, request, onSuccess, errorMessage, otherButtons);
    }

    protected final void showError(String message) {
        navigator.showError(message);
    }

    protected final void showInfo(String message) {
        navigator.showInfo(message);
    }

    protected static String required(JTextField field, String label) {
        String value = field.getText().strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value;
    }

    protected static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    protected static String requireFormattedSsn(String value) {
        String ssn = value == null ? "" : value.strip();
        if (!ssn.matches("[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "Enter SSN in XXX-XX-XXXX format (e.g. 123-45-6789).");
        }
        return ssn;
    }

    protected static String requireFormattedPhone(String value, String label) {
        String phone = value == null ? "" : value.strip();
        if (!phone.matches("[0-9]{3}-[0-9]{3}-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "Enter " + label + " as a 10-digit number (XXX-XXX-XXXX).");
        }
        return phone;
    }

    protected static String requireValidZip(String value) {
        String zip = value == null ? "" : value.strip();
        if (!zip.matches("[0-9]{5}")) {
            throw new IllegalArgumentException("Enter a valid 5-digit ZIP code.");
        }
        return zip;
    }
}
