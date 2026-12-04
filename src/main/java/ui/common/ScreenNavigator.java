package ui.common;

import auth.AccountService;

import javax.swing.JButton;
import javax.swing.JFrame;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public interface ScreenNavigator {
    void showScreen(Screen screen);

    <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons);

    void showError(String message);

    void showInfo(String message);

    JFrame parentFrame();

    void packWindow();

    AccountService accountService();

    boolean isMainApplication();
}
