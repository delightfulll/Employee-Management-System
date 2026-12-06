import ui.AccountWindow;

/**
 * Application entry point for the Employee Management System (EMS).
 *
 * This class intentionally contains no business logic: it only delegates to the
 * UI layer so the startup code stays tiny and the rest of the program remains
 * decoupled from the JVM launch mechanism. It is declared final with a single
 * static main method because it is never meant to be instantiated or extended.
 */
public final class Main {
    /**
     * Starts the program.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        // Hand control to the main application window, which builds the Swing UI on the correct thread
        AccountWindow.launchMain();
    }
}
