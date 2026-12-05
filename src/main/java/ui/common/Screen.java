package ui.common;

import javax.swing.JButton;
import javax.swing.JPanel;

public interface Screen {
    String title();

    JPanel buildContent();

    JButton defaultButton();

    /** Screens that draw their own header return false. */
    default boolean usesStandardLayout() {
        return true;
    }

    default void onShown() {
    }
}