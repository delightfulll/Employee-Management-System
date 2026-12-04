package ui;

import auth.AccountService;
import ui.common.Screen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.auth.SignInScreen;
import ui.screens.auth.WelcomeScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class AccountWindow extends JFrame implements ScreenNavigator {
    private final AccountService accounts = new AccountService();
    private final boolean mainApplication;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AccountWindow(false).setVisible(true));
    }

    public static void launchMain() {
        SwingUtilities.invokeLater(() -> new AccountWindow(true).setVisible(true));
    }

    private AccountWindow(boolean mainApplication) {
        super(mainApplication
                ? "Employee Management System"
                : "Company Z | Account Management");
        this.mainApplication = mainApplication;

        UiTheme.applyTheme();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(650, 450));

        if (mainApplication) {
            showScreen(new WelcomeScreen(this));
        } else {
            showScreen(SignInScreen.forManagement(this));
        }

        setLocationRelativeTo(null);
    }

    @Override
    public void showScreen(Screen screen) {
        JPanel body = screen.buildContent();
        JButton defaultButton = screen.defaultButton();

        JPanel background = new JPanel(new BorderLayout(0, 24));
        background.setBackground(UiTheme.BACKGROUND);
        background.setBorder(BorderFactory.createEmptyBorder(35, 45, 35, 45));

        JLabel heading = new JLabel(screen.title());
        heading.setFont(new Font("Avenir Next", Font.BOLD, 23));
        heading.setForeground(UiTheme.FOREGROUND);

        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(28, 30, 28, 30)));

        body.setBackground(UiTheme.WHITE);

        JPanel bodyContainer = new JPanel(new BorderLayout());
        bodyContainer.setBackground(UiTheme.WHITE);
        bodyContainer.add(body, BorderLayout.NORTH);
        card.add(bodyContainer, BorderLayout.CENTER);

        background.add(heading, BorderLayout.NORTH);
        background.add(card, BorderLayout.CENTER);

        if (defaultButton != null && defaultButton.getParent() == null) {
            background.add(defaultButton, BorderLayout.SOUTH);
        }

        setContentPane(background);
        getRootPane().setDefaultButton(defaultButton);

        pack();
        setLocationRelativeTo(null);
        screen.onShown();
    }

    @Override
    public <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons) {
        trigger.setEnabled(false);

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return request.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    System.err.println("Application request failed:");
                    cause.printStackTrace();

                    showError(cause instanceof IllegalArgumentException
                            ? cause.getMessage()
                            : errorMessage);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Application request interrupted:");
                    e.printStackTrace();
                    showError(errorMessage);
                } finally {
                    trigger.setEnabled(true);
                    for (JButton other : otherButtons) {
                        if (other != null) {
                            other.setEnabled(true);
                        }
                    }
                }
            }
        }.execute();
    }

    @Override
    public void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Account Management",
                JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    @Override
    public JFrame parentFrame() {
        return this;
    }

    @Override
    public void packWindow() {
        pack();
    }

    @Override
    public AccountService accountService() {
        return accounts;
    }

    @Override
    public boolean isMainApplication() {
        return mainApplication;
    }
}
