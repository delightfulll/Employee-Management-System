package ui.common;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/**
 * Base class for screens that are a form (inputs plus a row of buttons).
 *
 * Template Method pattern: buildContent() is final and fixes the layout (form body
 * in the centre, action bar at the bottom). Subclasses only fill in the two
 * abstract parts, so every form in the application looks and behaves consistently.
 */
public abstract class AbstractFormScreen extends AbstractScreen {
    /**
     * Creates a form screen.
     *
     * @param navigator the window controller
     */
    protected AbstractFormScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    /**
     * Assembles the form: body in the centre, action buttons below.
     * Final so subclasses cannot change the standard layout.
     *
     * @return the finished form panel
     */
    public final JPanel buildContent() {
        JPanel form = new JPanel(new BorderLayout(0, 16));
        form.setBackground(UiTheme.WHITE);
        form.add(buildFormBody(), BorderLayout.CENTER);
        form.add(buildActionBar(), BorderLayout.SOUTH);
        return form;
    }

    /**
     * Builds the input fields of the form.
     *
     * @return the form body panel
     */
    protected abstract JPanel buildFormBody();

    /**
     * Builds the row of action buttons (for example Save and Cancel).
     *
     * @return the action bar panel
     */
    protected abstract JPanel buildActionBar();

    @Override
    // Re-declared abstract so every form must name its primary button
    public abstract JButton defaultButton();
}
