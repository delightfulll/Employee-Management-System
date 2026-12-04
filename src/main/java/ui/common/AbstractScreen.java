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
}
