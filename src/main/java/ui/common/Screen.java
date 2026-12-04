package ui.common;

import javax.swing.JButton;
import javax.swing.JPanel;

public interface Screen {
    String title();

    JPanel buildContent();

    JButton defaultButton();

    default void onShown() {
    }
}
