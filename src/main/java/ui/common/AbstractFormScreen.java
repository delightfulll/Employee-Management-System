package ui.common;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;

public abstract class AbstractFormScreen extends AbstractScreen {
    protected AbstractFormScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    public final JPanel buildContent() {
        JPanel form = new JPanel(new BorderLayout(0, 16));
        form.setBackground(UiTheme.WHITE);
        form.add(buildFormBody(), BorderLayout.CENTER);
        form.add(buildActionBar(), BorderLayout.SOUTH);
        return form;
    }

    protected abstract JPanel buildFormBody();

    protected abstract JPanel buildActionBar();

    @Override
    public abstract JButton defaultButton();
}
