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
// Muted gray used for the status text and the percentage
public final class LoadingScreen extends AbstractScreen {
    // Muted color for the status text and the percentage
    private static final Color MUTED = new Color(95, 103, 119);
    // Time to stay at 100 percent before moving on, so the user can see "Ready"
    private static final long HOLD_MS = 280;

    /** {time in ms, progress} - uneven on purpose so it feels like real loading. */
    private static final double[][] CURVE = {
            {0, 0.0}, {350, 0.14}, {800, 0.40}, {1050, 0.44},
            {1650, 0.76}, {1850, 0.80}, {2250, 1.0}
    };

    // The screen to show when loading finishes (supplied lazily so it is only created when needed)
    private final Supplier<Screen> next;
    // Visual components that the animation updates
    private final ProgressTrack track = new ProgressTrack();
    private final JLabel status = new JLabel("Starting up\u2026");
    private final JLabel percent = new JLabel("0%", SwingConstants.RIGHT);
    // Timer fires about every 16 ms (roughly 60 times per second) to advance the animation
    private final Timer timer = new Timer(16, event -> tick());
    // Start time of the animation and a flag so the next screen is shown only once
    private long startedAt;
    private boolean finished;

    /**
     * Creates the loading screen.
     *
     * @param navigator the window controller
     * @param next supplies the screen to show after loading completes
     */
    public LoadingScreen(ScreenNavigator navigator, Supplier<Screen> next) {
        super(navigator);
        this.next = next;
    }

    /**
     * Returns the screen title.
     *
     * @return "Loading"
     */
    @Override
    public String title() {
        return "Loading";
    }

    /**
     * This screen draws its own layout, so the window should not add the standard heading and card.
     *
     * @return false
     */
    @Override
    public boolean usesStandardLayout() {
        return false;
    }

    /**
     * Builds the centered logo, name, progress bar and status row.
     *
     * @return the content panel
     */
    @Override
    public JPanel buildContent() {
        // Application name
        JLabel name = new JLabel("Employee Management System", SwingConstants.CENTER);
        name.setFont(new Font("Avenir Next", Font.BOLD, 22));
        name.setForeground(UiTheme.FOREGROUND);

        // Company tagline
        JLabel tagline = new JLabel("Company Z", SwingConstants.CENTER);
        tagline.setFont(UiTheme.REGULAR_FONT);
        tagline.setForeground(UiTheme.ACCENT);

        // Status text on the left and percentage on the right, directly under the progress bar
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

        // Vertical layout with flexible space above and below to center everything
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

    /**
     * Adds a component to a vertical box layout, horizontally centered.
     *
     * @param page the container to add to
     * @param component the component to add
     */
    private static void center(JPanel page, JComponent component) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (component instanceof JLabel) {
            // Labels must not stretch vertically in a BoxLayout
            component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        }
        page.add(component);
    }

    /**
     * No default button: this screen has no user input.
     *
     * @return null
     */
    @Override
    public JButton defaultButton() {
        return null;
    }

    /**
     * Starts the animation when the screen becomes visible.
     */
    @Override
    public void onShown() {
        startedAt = System.currentTimeMillis();
        timer.start();
    }

    /**
     * Called by the timer for each frame: updates the bar, the percentage and the message,
     * and moves to the next screen when the animation has finished.
     */
    private void tick() {
        long elapsed = System.currentTimeMillis() - startedAt;
        // Look up the progress value for the elapsed time
        double value = valueAt(elapsed);
        track.setValue(value);
        percent.setText(Math.round(value * 100) + "%");
        status.setText(statusFor(value));

        // The last point of the curve is the end time
        double endMs = CURVE[CURVE.length - 1][0];
        // Hold briefly at 100 percent, then navigate (only once)
        if (!finished && elapsed >= endMs + HOLD_MS) {
            finished = true;
            timer.stop();
            navigator.showScreen(next.get());
        }
    }

    /**
     * Converts elapsed time into progress by interpolating along the CURVE points.
     *
     * @param elapsed milliseconds since the animation started
     * @return progress from 0.0 to 1.0
     */
    private static double valueAt(long elapsed) {
        // Find the curve segment containing this time
        for (int i = 1; i < CURVE.length; i++) {
            if (elapsed <= CURVE[i][0]) {
                // Position within the segment (0 to 1)
                double t = (elapsed - CURVE[i - 1][0]) / (CURVE[i][0] - CURVE[i - 1][0]);
                // smoothstep easing makes each segment start and end gently
                t = t * t * (3 - 2 * t); // smoothstep
                return CURVE[i - 1][1] + (CURVE[i][1] - CURVE[i - 1][1]) * t;
            }
        }
        return 1.0;
    }

    /**
     * Chooses the status message for a progress value.
     *
     * @param value progress from 0.0 to 1.0
     * @return the text to display
     */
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