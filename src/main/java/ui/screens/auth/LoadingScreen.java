package ui.screens.auth;

import ui.common.AbstractScreen;
import ui.common.BrandBadge;
import ui.common.ProgressTrack;
import ui.common.Screen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Supplier;

/**
 * Website-style start-up screen: a logo, a progress bar and status text, then the next screen.
 * The progress is simulated (it does not wait on the database); it only runs for about two seconds.
 */
public final class LoadingScreen extends AbstractScreen {
    private static final Color MUTED = new Color(95, 103, 119);
    private static final long HOLD_MS = 280;

    /** {time in ms, progress} - uneven on purpose so it feels like real loading. */
    private static final double[][] CURVE = {
            {0, 0.0}, {350, 0.14}, {800, 0.40}, {1050, 0.44},
            {1650, 0.76}, {1850, 0.80}, {2250, 1.0}
    };

    private final Supplier<Screen> next;
    private final ProgressTrack track = new ProgressTrack();
    private final JLabel status = new JLabel("Starting up\u2026");
    private final JLabel percent = new JLabel("0%", SwingConstants.RIGHT);
    private final Timer timer = new Timer(16, event -> tick());
    private long startedAt;
    private boolean finished;

    public LoadingScreen(ScreenNavigator navigator, Supplier<Screen> next) {
        super(navigator);
        this.next = next;
    }

    @Override
    public String title() {
        return "Loading";
    }

    @Override
    public boolean usesStandardLayout() {
        return false;
    }

    @Override
    public JPanel buildContent() {
        JLabel name = new JLabel("Employee Management System", SwingConstants.CENTER);
        name.setFont(new Font("Avenir Next", Font.BOLD, 22));
        name.setForeground(UiTheme.FOREGROUND);

        JLabel tagline = new JLabel("Company Z", SwingConstants.CENTER);
        tagline.setFont(UiTheme.REGULAR_FONT);
        tagline.setForeground(UiTheme.ACCENT);

        status.setFont(UiTheme.REGULAR_FONT.deriveFont(12f));
        status.setForeground(MUTED);
        percent.setFont(UiTheme.BOLD_FONT.deriveFont(12f));
        percent.setForeground(MUTED);

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.setOpaque(false);
        statusRow.add(status, BorderLayout.WEST);
        statusRow.add(percent, BorderLayout.EAST);
        Dimension rowSize = new Dimension(360, statusRow.getPreferredSize().height);
        statusRow.setPreferredSize(rowSize);
        statusRow.setMaximumSize(rowSize);

        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setOpaque(false);
        page.setPreferredSize(new Dimension(570, 400));

        page.add(Box.createVerticalGlue());
        center(page, new BrandBadge());
        page.add(Box.createVerticalStrut(8));
        center(page, name);
        page.add(Box.createVerticalStrut(2));
        center(page, tagline);
        page.add(Box.createVerticalStrut(30));
        center(page, track);
        page.add(Box.createVerticalStrut(8));
        center(page, statusRow);
        page.add(Box.createVerticalGlue());
        return page;
    }

    private static void center(JPanel page, JComponent component) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (component instanceof JLabel) {
            component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        }
        page.add(component);
    }

    @Override
    public JButton defaultButton() {
        return null;
    }

    @Override
    public void onShown() {
        startedAt = System.currentTimeMillis();
        timer.start();
    }

    private void tick() {
        long elapsed = System.currentTimeMillis() - startedAt;
        double value = valueAt(elapsed);
        track.setValue(value);
        percent.setText(Math.round(value * 100) + "%");
        status.setText(statusFor(value));

        double endMs = CURVE[CURVE.length - 1][0];
        if (!finished && elapsed >= endMs + HOLD_MS) {
            finished = true;
            timer.stop();
            navigator.showScreen(next.get());
        }
    }

    private static double valueAt(long elapsed) {
        for (int i = 1; i < CURVE.length; i++) {
            if (elapsed <= CURVE[i][0]) {
                double t = (elapsed - CURVE[i - 1][0]) / (CURVE[i][0] - CURVE[i - 1][0]);
                t = t * t * (3 - 2 * t); // smoothstep
                return CURVE[i - 1][1] + (CURVE[i][1] - CURVE[i - 1][1]) * t;
            }
        }
        return 1.0;
    }

    private static String statusFor(double value) {
        if (value < 0.35) {
            return "Starting up\u2026";
        }
        if (value < 0.70) {
            return "Connecting to the database\u2026";
        }
        if (value < 0.97) {
            return "Loading your workspace\u2026";
        }
        return "Ready";
    }
}