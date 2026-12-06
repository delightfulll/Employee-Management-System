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
/**
 * The application's main window (a JFrame).
 *
 * It is the concrete implementation of ScreenNavigator: it displays one Screen at a
 * time, wraps it in the shared layout (heading, card, back link), runs database
 * work in the background with a progress bar, and shows message dialogs. Screens
 * never reference this class directly, only the ScreenNavigator interface.
 */
public final class AccountWindow extends JFrame implements ScreenNavigator {
    // Shared account service handed to screens through accountService()
    private final AccountService accounts = new AccountService();
    // True when started through Main (full application); false when launched on its own for account management
    private final boolean mainApplication;

    /** Back link of the screen currently shown (null when the screen has none). Used by Esc. */
    private JButton backButton;

    /** Thin page-load style bar across the top while a database request is running. */
    private final TopProgressBar progressBar = new TopProgressBar();

    /**
     * Stand-alone entry point that opens the account-management sign-in only.
     */
    public static void main(String[] args) {
        // Swing components must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new AccountWindow(false).setVisible(true));
    }

    /**
     * Entry point used by Main to open the full application with its start-up animation.
     */
    public static void launchMain() {
        SwingUtilities.invokeLater(() -> new AccountWindow(true).setVisible(true));
    }

    /**
     * Builds the window.
     *
     * @param mainApplication true for the full application, false for the account-management tool
     */
    private AccountWindow(boolean mainApplication) {
        // Window title depends on which mode was started
        super(mainApplication
                ? "Employee Management System"
                : "Company Z | Account Management");
        this.mainApplication = mainApplication;

        // Apply colors and fonts before any component is created
        UiTheme.applyTheme();
        // Closing the window ends the program
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // Smallest size the window may be shrunk to
        setMinimumSize(new Dimension(650, 450));
        // Esc key acts as Back
        installEscapeShortcut();
        // The glass pane sits above all content, so the progress bar can be drawn across the top
        setGlassPane(progressBar);
        progressBar.setVisible(true);

        // Full application starts with the loading animation, which then shows the welcome page; the tool mode goes straight to sign-in
        if (mainApplication) {
            // website-style start-up: progress bar first, then the animated welcome page
            showScreen(new LoadingScreen(this, () -> new WelcomeScreen(this)));
        } else {
            showScreen(SignInScreen.forManagement(this));
        }

        // Center the window on the display
        setLocationRelativeTo(null);
    }

    /** Esc = Back, on every screen that has a Back link. */
    private void installEscapeShortcut() {
        JComponent root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "goBack");
        root.getActionMap().put("goBack", new AbstractAction() {
            // Register a keyboard action that clicks the current Back link
            @Override
            public void actionPerformed(ActionEvent event) {
                // Only react if the Back link exists, is enabled and is visible
                if (backButton != null && backButton.isEnabled() && backButton.isShowing()) {
                    backButton.doClick();
                }
            }
        });
    }

    /**
     * Displays a screen: builds its content, wraps it in the standard layout and updates the window.
     *
     * @param screen the screen to display
     */
    @Override
    public void showScreen(Screen screen) {
        // Ask the screen to create its components
        JPanel body = screen.buildContent();
        JButton defaultButton = screen.defaultButton();

        // Outer panel with page margins
        JPanel background = new JPanel(new BorderLayout(0, 18));
        background.setBackground(UiTheme.BACKGROUND);
        background.setBorder(BorderFactory.createEmptyBorder(24, 40, 28, 40));

        // Header area holds the Back link and the screen title
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);

        // Move the screen's Back link out of the body into the header so it appears in the same place on every screen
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
        // Standard screens get a heading and a white card; custom screens (such as the welcome page) draw their own layout on a plain transparent panel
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

        // Body is placed at the top of its container so it is not stretched
        JPanel bodyContainer = new JPanel(new BorderLayout());
        bodyContainer.setOpaque(false);
        bodyContainer.add(body, BorderLayout.NORTH);
        content.add(bodyContainer, BorderLayout.CENTER);

        background.add(header, BorderLayout.NORTH);
        background.add(content, BorderLayout.CENTER);

        // A default button that is not already in the layout (for example an invisible one) is attached so Enter still works
        if (defaultButton != null && defaultButton.getParent() == null) {
            background.add(defaultButton, BorderLayout.SOUTH);
        }

        // Swap in the new page and make the default button react to Enter
        setContentPane(background);
        getRootPane().setDefaultButton(defaultButton);

        // Resize the window to the new content, tell the screen it is visible, then place the cursor
        repack();
        screen.onShown();
        focusFirstField(body);
    }

    /**
     * Re-sizes the window to fit the new screen but keeps its top edge and horizontal centre where
     * they were, so the window does not "jump" toward the bottom-right when screens change size.
     */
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

    // Does nothing if the screen already focused something
    /** Puts the cursor in the first editable text field so people can start typing right away. */
    private static void focusFirstField(JPanel body) {
        SwingUtilities.invokeLater(() -> {
            Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (owner != null && SwingUtilities.isDescendingFrom(owner, body)) {
                // the screen already placed focus itself
                return; // the screen already placed focus itself
            }
            JTextComponent field = findFirstField(body);
            if (field != null) {
                field.requestFocusInWindow();
            }
        });
    }

    /**
     * Searches a container (and everything inside it) for the first usable text field.
     *
     * @param container where to start searching
     * @return the first editable, enabled, visible text field, or null if none exists
     */
    private static JTextComponent findFirstField(Container container) {
        // Skip text fields that belong to a combo box
        for (Component child : container.getComponents()) {
            if (child instanceof JTextComponent text
                    && text.isEditable()
                    && text.isEnabled()
                    && text.isVisible()
                    && !(text.getParent() instanceof JComboBox)) {
                return text;
            }
            // Look inside nested containers (recursive search)
            if (child instanceof Container nested) {
                JTextComponent found = findFirstField(nested);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Searches a container for the Back link button, which was tagged with a client property.
     *
     * @param container where to start searching
     * @return the Back button, or null if none exists
     */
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

    /**
     * Runs a task on a background thread (SwingWorker) so the interface does not freeze
     * while the database is busy, then handles the result on the UI thread.
     * Any exception is logged, and the user sees either the validation message (for an
     * IllegalArgumentException) or the generic error text.
     */
    @Override
    public <T> void runRequest(
            JButton trigger,
            Callable<T> request,
            Consumer<T> onSuccess,
            String errorMessage,
            JButton... otherButtons) {
        // Lock the other buttons too so a second click while the database is loading cannot start a second navigation.
        // Lock the other buttons too (they used to be re-enabled below but never disabled), so a
        // second click while the database is loading cannot start a second navigation.
        trigger.setEnabled(false);
        for (JButton other : otherButtons) {
            if (other != null) {
                other.setEnabled(false);
            }
        }
        // Show the busy cursor and start the progress bar
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        progressBar.start();

        // SwingWorker: doInBackground runs off the UI thread, done() runs on it
        new SwingWorker<T, Void>() {
            @Override
            // Background part: call the supplied task (for example a database query)
            protected T doInBackground() throws Exception {
                return request.call();
            }

            @Override
            protected void done() {
                // UI part: pass the result to the success handler
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    // The task failed; get() wraps the real exception
                    Throwable cause = e.getCause();
                    // Log technical details to the console for developers
                    System.err.println("Application request failed:");
                    cause.printStackTrace();

                    // Validation messages are meant for the user; other errors get the generic text
                    showError(cause instanceof IllegalArgumentException
                            ? cause.getMessage()
                            : errorMessage);
                } catch (InterruptedException e) {
                    // The thread was interrupted: restore the flag and report
                    Thread.currentThread().interrupt();
                    System.err.println("Application request interrupted:");
                    e.printStackTrace();
                    showError(errorMessage);
                } finally {
                    // Always restore the UI whether the task succeeded or not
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

    /**
     * Shows an error dialog over the window.
     *
     * @param message the text to display
     */
    @Override
    public void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                getTitle(),
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Shows an information dialog over the window.
     *
     * @param message the text to display
     */
    @Override
    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Message", JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Returns this window so dialogs can use it as their parent.
     *
     * @return the main frame
     */
    @Override
    public JFrame parentFrame() {
        return this;
    }

    /**
     * Resizes the window to fit the current content.
     */
    @Override
    public void packWindow() {
        repack();
    }

    /**
     * Gives screens access to the shared account service.
     *
     * @return the account service
     */
    @Override
    public AccountService accountService() {
        return accounts;
    }

    /**
     * Reports whether this is the full application.
     *
     * @return true for the main application
     */
    @Override
    public boolean isMainApplication() {
        return mainApplication;
    }
}