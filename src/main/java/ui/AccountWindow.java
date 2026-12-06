package ui;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import auth.AccountService;
import ui.common.Card;
import ui.common.Screen;
import ui.common.ScreenNavigator;
import ui.common.TopProgressBar;
import ui.common.UiTheme;
import ui.screens.auth.LoadingScreen;
import ui.screens.auth.SignInScreen;
import ui.screens.auth.WelcomeScreen;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/*
 * LOGIN FLOW: Loading screen -> Welcome (HR / Employee cards, each with Log in and Create account).
 * RoleMenuScreen is no longer used and can be deleted.
 *
 * NAVIGATION NOTES / SUGGESTIONS (not required for the project to work)
 *
 * 1. Back stack: every screen currently hard-codes where "Back" goes. A cleaner design is a
 *    Deque<Screen> in this class plus a navigator.back() method, so screens would not need to
 *    construct their parent screen. Until then, Esc simply "clicks" the visible Back link.
 * 2. Persistent navigation: once logged in, a side/top bar (Dashboard | Search | Reports | ...)
 *    would remove the Dashboard -> feature -> Dashboard hops. NavIcon already has the icons.
 * 3. SalaryAdjustmentWindow opens as a separate window while every other feature swaps inside this
 *    frame; turning it into a Screen would make navigation consistent.
 * 4. (Done) Log in / Create account now sit directly on each role card of the Welcome screen.
 */
public final class AccountWindow extends JFrame implements ScreenNavigator {
    private final AccountService accounts = new AccountService();
    private final boolean mainApplication;

    /** Back link of the screen currently shown (null when the screen has none). Used by Esc. */
    private JButton backButton;

    /** Thin page-load style bar across the top while a database request is running. */
    private final TopProgressBar progressBar = new TopProgressBar();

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
        installEscapeShortcut();
        setGlassPane(progressBar);
        progressBar.setVisible(true);

        if (mainApplication) {
            // website-style start-up: progress bar first, then the animated welcome page
            showScreen(new LoadingScreen(this, () -> new WelcomeScreen(this)));
        } else {
            showScreen(SignInScreen.forManagement(this));
        }

        setLocationRelativeTo(null);
    }

    /** Esc = Back, on every screen that has a Back link. */
    private void installEscapeShortcut() {
        JComponent root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "goBack");
        root.getActionMap().put("goBack", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (backButton != null && backButton.isEnabled() && backButton.isShowing()) {
                    backButton.doClick();
                }
            }
        });
    }

    @Override
    public void showScreen(Screen screen) {
        JPanel body = screen.buildContent();
        JButton defaultButton = screen.defaultButton();

        JPanel background = new JPanel(new BorderLayout(0, 18));
        background.setBackground(UiTheme.BACKGROUND);
        background.setBorder(BorderFactory.createEmptyBorder(24, 40, 28, 40));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        JButton back = findBackLink(body);
        backButton = back;
        if (back != null) {
            back.getParent().remove(back);
            JPanel backRow = new JPanel(new BorderLayout());
            backRow.setOpaque(false);
            backRow.add(back, BorderLayout.WEST);
            header.add(backRow, BorderLayout.NORTH);
        }

        JPanel content;
        if (screen.usesStandardLayout()) {
            JLabel heading = new JLabel(screen.title());
            heading.setFont(new Font("Avenir Next", Font.BOLD, 24));
            heading.setForeground(UiTheme.FOREGROUND);
            header.add(heading, BorderLayout.CENTER);

            content = new Card(new BorderLayout(0, 20), 24);
            body.setBackground(UiTheme.WHITE);
        } else {
            content = new JPanel(new BorderLayout());
            content.setOpaque(false);
            body.setOpaque(false);
        }

        JPanel bodyContainer = new JPanel(new BorderLayout());
        bodyContainer.setOpaque(false);
        bodyContainer.add(body, BorderLayout.NORTH);
        content.add(bodyContainer, BorderLayout.CENTER);

        background.add(header, BorderLayout.NORTH);
        background.add(content, BorderLayout.CENTER);

        if (defaultButton != null && defaultButton.getParent() == null) {
            background.add(defaultButton, BorderLayout.SOUTH);
        }

        setContentPane(background);
        getRootPane().setDefaultButton(defaultButton);

        repack();
        screen.onShown();
        focusFirstField(body);
    }

    /**
     * Re-sizes the window to fit the new screen but keeps its top edge and horizontal centre where
     * they were, so the window no longer "jumps" toward the bottom-right when screens change size.
     */
    private void repack() {
        boolean visible = isShowing();
        int centerX = getX() + getWidth() / 2;
        int top = getY();
        pack();
        if (visible) {
            setLocation(centerX - getWidth() / 2, top);
            keepOnScreen();
        }
    }

    /** Nudges the window back if a taller or wider screen pushed it off the display. */
    private void keepOnScreen() {
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = Math.max(area.x, Math.min(getX(), area.x + area.width - getWidth()));
        int y = Math.max(area.y, Math.min(getY(), area.y + area.height - getHeight()));
        setLocation(x, y);
    }

    /** Puts the cursor in the first editable text field so people can start typing right away. */
    private static void focusFirstField(JPanel body) {
        SwingUtilities.invokeLater(() -> {
            Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (owner != null && SwingUtilities.isDescendingFrom(owner, body)) {
                return; // the screen already placed focus itself
            }
            JTextComponent field = findFirstField(body);
            if (field != null) {
                field.requestFocusInWindow();
            }
        });
    }

    private static JTextComponent findFirstField(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTextComponent text
                    && text.isEditable()
                    && text.isEnabled()
                    && text.isVisible()
                    && !(text.getParent() instanceof JComboBox)) {
                return text;
            }
            if (child instanceof Container nested) {
                JTextComponent found = findFirstField(nested);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JButton findBackLink(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JButton button && button.getClientProperty("backLink") != null) {
                return button;
            }
            if (child instanceof Container nested) {
                JButton found = findBackLink(nested);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Override
    public <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons) {
        // Lock the other buttons too (they used to be re-enabled below but never disabled), so a
        // second click while the database is loading cannot start a second navigation.
        trigger.setEnabled(false);
        for (JButton other : otherButtons) {
            if (other != null) {
                other.setEnabled(false);
            }
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        progressBar.start();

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
                    setCursor(Cursor.getDefaultCursor());
                    progressBar.finish();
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
                getTitle(),
                JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Message", JOptionPane.PLAIN_MESSAGE);
    }

    @Override
    public JFrame parentFrame() {
        return this;
    }

    @Override
    public void packWindow() {
        repack();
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