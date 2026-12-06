package ui.common;

import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Contract for one page of the application (Strategy-style interface).
 *
 * The main window does not know what any specific screen looks like. It only asks
 * a Screen for its title, its content panel and its default button, so new screens
 * can be added without changing the window code (open/closed principle).
 */
public interface Screen {
    /**
     * Returns the heading text shown for this screen.
     *
     * @return the screen title
     */
    String title();

    /**
     * Builds the Swing panel that holds this screen's components.
     *
     * @return the content panel to display in the window
     */
    JPanel buildContent();

    /**
     * Returns the button that is triggered when the user presses Enter.
     *
     * @return the default button, or null if the screen has none
     */
    JButton defaultButton();

    /** Screens that draw their own header return false. */
    default boolean usesStandardLayout() {
        return true;
    }

    /**
     * Hook called by the window right after the screen becomes visible.
     * The default does nothing; screens override it for things like focusing a field
     * or starting an animation.
     */
    default void onShown() {
    }
}