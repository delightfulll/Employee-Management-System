package ui.screens.auth;

import auth.AccountSession.Role;
import ui.common.AbstractScreen;
import ui.common.BrandBadge;
import ui.common.NavIcon;
import ui.common.Reveal;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Animated landing page. Each role card has its own "Log in" and "Create account" buttons, so the
 * old role menu screen is no longer needed.
 */
public final class WelcomeScreen extends AbstractScreen {
    // Muted gray for secondary text
    private static final Color MUTED = new Color(95, 103, 119);
    // Start delay (ms) for each animated element, in order: badge, heading, subtitle, hint, HR card, employee card; later items reuse the last value
    private static final int[] DELAYS_MS = {0, 90, 170, 240, 340, 460};

    // Every animated wrapper, so onShown() can start them all
    private final List<Reveal> reveals = new ArrayList<>();
    // The button triggered by Enter (the HR "Log in" button)
    private JButton defaultBtn;

    /**
     * Creates the welcome page.
     *
     * @param navigator the window controller
     */
    public WelcomeScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    /**
     * Returns the screen title.
     *
     * @return "Welcome"
     */
    public String title() {
        return "Welcome";
    }

    @Override
    /**
     * This page draws its own layout, so the window should not add the standard heading and card.
     *
     * @return false
     */
    public boolean usesStandardLayout() {
        return false;
    }

    @Override
    /**
     * Builds the badge, headings and the two role cards.
     *
     * @return the content panel
     */
    public JPanel buildContent() {
        // Reset the animation list because buildContent() may be called more than once
        reveals.clear();

        // One card per role; each receives the actions for its Log in and Create account buttons
        RoleCard hr = new RoleCard(
                NavIcon.Kind.BRIEFCASE,
                "HR administrator",
                "Manage records, pay and reports",
                () -> navigator.showScreen(SignInScreen.forRole(navigator, Role.HR_ADMIN, "")),
                () -> createAccount(Role.HR_ADMIN));
        RoleCard employee = new RoleCard(
                NavIcon.Kind.PERSON,
                "Employee",
                "View your record and pay history",
                () -> navigator.showScreen(SignInScreen.forRole(navigator, Role.EMPLOYEE, "")),
                () -> createAccount(Role.EMPLOYEE));
        // Enter key logs in as HR administrator
        defaultBtn = hr.loginButton();

        // Two cards side by side with a gap
        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        Reveal hrReveal = new Reveal(hr, 22);
        Reveal employeeReveal = new Reveal(employee, 22);
        cards.add(hrReveal);
        cards.add(employeeReveal);
        // Preferred width keeps both cards the same size
        Dimension cardsSize = new Dimension(556, hr.getPreferredSize().height);
        cards.setPreferredSize(cardsSize);
        cards.setMaximumSize(new Dimension(580, cardsSize.height));
        cards.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Vertical stack: everything is centered
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(4, 0, 14, 0));

        // entrance order (see DELAYS_MS): badge, heading, subtitle, hint, then the two cards
        addRevealed(page, new BrandBadge(), 14, false);
        page.add(Box.createVerticalStrut(4));
        addRevealed(page, text("Welcome", new Font("Avenir Next", Font.BOLD, 34), UiTheme.FOREGROUND), 14, true);
        page.add(Box.createVerticalStrut(2));
        addRevealed(page, text("Employee Management System",
                new Font("Avenir Next", Font.BOLD, 15), UiTheme.ACCENT), 14, true);
        page.add(Box.createVerticalStrut(6));
        addRevealed(page, text("Choose your role to log in or create an account",
                UiTheme.REGULAR_FONT, MUTED), 14, true);
        page.add(Box.createVerticalStrut(22));
        page.add(cards);
        reveals.add(hrReveal);
        reveals.add(employeeReveal);
        return page;
    }

    /**
     * Adds a component to the page wrapped in a Reveal so it animates in.
     *
     * @param page the container to add to
     * @param component the component to animate
     * @param rise how many pixels it slides up
     * @param stretch true to let the component use the full width (for centered text)
     */
    private void addRevealed(JPanel page, JComponent component, int rise, boolean stretch) {
        Reveal reveal = new Reveal(component, rise);
        reveal.setAlignmentX(Component.CENTER_ALIGNMENT);
        int height = reveal.getPreferredSize().height;
        reveal.setMaximumSize(new Dimension(stretch ? Integer.MAX_VALUE : reveal.getPreferredSize().width, height));
        reveals.add(reveal);
        page.add(reveal);
    }

    /**
     * Handles "Create account" for a role.
     * Employees verify their identity first; HR accounts can only be created here in test mode.
     *
     * @param role the role the user chose
     */
    private void createAccount(Role role) {
        if (role == Role.EMPLOYEE) {
            // Employees must prove they exist in the employee table before choosing a username
            navigator.showScreen(new EmployeeVerificationScreen(navigator));
        } else if (navigator.accountService().testRegistrationEnabled()) {
            // Test mode allows creating an HR account without an existing administrator
            navigator.showScreen(new CreateAccountScreen(navigator, null, role));
        } else {
            // Otherwise the user is told to ask HR
            showError("Account creation from this menu is available in test mode. Contact HR for an account.");
        }
    }

    /**
     * Starts the entrance animations when the page appears, each one slightly later than the one before.
     */
    @Override
    public void onShown() {
        for (int i = 0; i < reveals.size(); i++) {
            reveals.get(i).start(DELAYS_MS[Math.min(i, DELAYS_MS.length - 1)], 520);
        }
    }

    /**
     * Creates a centered label.
     *
     * @param value the text
     * @param font the font
     * @param color the text color
     * @return the label
     */
    private static JLabel text(String value, Font font, Color color) {
        JLabel label = new JLabel(value, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the HR log in button
     */
    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

    // ------------------------------------------------------------------------------------------

    /** White card for one role: icon + title, a one-line blurb, then Log in and Create account. */
    // The login and create buttons for this card
    private static final class RoleCard extends JPanel {
        private final JButton login = UiTheme.createButton("Log in");
        private final JButton create = new OutlineButton("Create account");
        // Animation timer for the hover effect; "hover" is the current glow level and "target" where it is heading (0 or 1)
        private final Timer hoverTimer = new Timer(16, event -> stepHover());
        private float hover;
        private float target;

        /**
         * Creates a role card.
         *
         * @param kind icon to show
         * @param title role name
         * @param blurb one-line description
         * @param onLogin action for the Log in button
         * @param onCreate action for the Create account button
         */
        RoleCard(NavIcon.Kind kind, String title, String blurb, Runnable onLogin, Runnable onCreate) {
            // Transparent panel: the rounded background is painted manually in paintComponent
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(18, 18, 22, 18));

            // Title and icon at the top
            JLabel heading = new JLabel(title);
            heading.setFont(new Font("Avenir Next", Font.BOLD, 16));
            heading.setForeground(UiTheme.FOREGROUND);

            JPanel header = new JPanel(new BorderLayout(12, 0));
            header.setOpaque(false);
            header.add(new JLabel(new TileIcon(kind)), BorderLayout.WEST);
            header.add(heading, BorderLayout.CENTER);
            header.setAlignmentX(Component.LEFT_ALIGNMENT);
            header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));

            // Small descriptive line
            JLabel description = new JLabel(blurb);
            description.setFont(UiTheme.REGULAR_FONT.deriveFont(12f));
            description.setForeground(MUTED);
            description.setAlignmentX(Component.LEFT_ALIGNMENT);

            // Same size for both buttons; accessible names let screen readers tell the two cards apart
            sizeButton(login);
            sizeButton(create);
            login.getAccessibleContext().setAccessibleName("Log in as " + title);
            create.getAccessibleContext().setAccessibleName("Create account as " + title);
            login.addActionListener(event -> onLogin.run());
            create.addActionListener(event -> onCreate.run());

            // Stack the pieces vertically
            add(header);
            add(Box.createVerticalStrut(10));
            add(description);
            add(Box.createVerticalStrut(16));
            add(login);
            add(Box.createVerticalStrut(8));
            add(create);

            // Fixed width, natural height
            setPreferredSize(new Dimension(270, getPreferredSize().height));
            installHover(this);
        }

        /**
         * Returns the Log in button (used as the default button).
         *
         * @return the log in button
         */
        JButton loginButton() {
            return login;
        }

        /**
         * Gives a button a uniform size and left alignment.
         *
         * @param button the button to size
         */
        private static void sizeButton(JButton button) {
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setPreferredSize(new Dimension(100, 40));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }

        /** Hover is tracked on the card and every child, so moving onto a button keeps it lit. */
        // Registers mouse listeners recursively on all children
        private void installHover(Component component) {
            component.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    updateHover();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    updateHover();
                }
            });
            if (component instanceof Container container) {
                for (Component child : container.getComponents()) {
                    installHover(child);
                }
            }
        }

        private void updateHover() {
            /**
             * Works out whether the mouse is over the card and starts the animation toward that state.
             */
            Point mouse = getMousePosition(true);
            // getMousePosition(true) also counts positions over child components
            target = mouse != null ? 1f : 0f;
            if (!hoverTimer.isRunning()) {
                hoverTimer.start();
            }
        }

        /**
         * Moves the hover value a step toward its target; stops the timer when it arrives.
         */
        private void stepHover() {
            // Ease toward the target by 22 percent per frame
            hover += (target - hover) * 0.22f;
            if (Math.abs(target - hover) < 0.01f) {
                hover = target;
                hoverTimer.stop();
            }
            repaint();
        }

        @Override
        /**
         * Paints the shadow, white body and a border whose color and thickness change with the hover value.
         *
         * @param graphics the graphics context supplied by Swing
         */
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight() - 5;

            // Shadow gets slightly stronger on hover
            g2.setColor(new Color(38, 48, 100, 10 + Math.round(8 * hover)));
            for (int offset = 1; offset <= 4; offset++) {
                g2.fillRoundRect(0, offset, w, h, 20, 20);
            }
            // White card body
            g2.setColor(UiTheme.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h, 20, 20);

            // Border blends from light gray to accent color as the mouse approaches
            Color from = UiTheme.BORDER;
            Color to = UiTheme.ACCENT;
            g2.setColor(new Color(
                    Math.round(from.getRed() + (to.getRed() - from.getRed()) * hover),
                    Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * hover),
                    Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * hover)));
            g2.setStroke(new BasicStroke(1f + 0.8f * hover));
            g2.drawRoundRect(0, 0, w - 1, h, 20, 20);
            g2.dispose();
        }
    }

    /** Outlined secondary button (white fill that tints on hover). */
    private static final class OutlineButton extends JButton {
        /**
         * Constructor: applies the outline-button look.
         */
        OutlineButton(String text) {
            // Swing's default painting is turned off; the outline is drawn manually
            super(text);
            setFont(UiTheme.BOLD_FONT);
            setForeground(UiTheme.ACCENT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        }

        /**
         * Draws the hover/pressed background, the outline and a focus ring, then the text.
         *
         * @param graphics the graphics context supplied by Swing
         */
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Light fill while the mouse is over or pressing the button
            ButtonModel model = getModel();
            if (model.isPressed()) {
                g2.setColor(new Color(214, 222, 238));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            } else if (model.isRollover()) {
                g2.setColor(new Color(232, 237, 245));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            }
            // Outline
            g2.setColor(UiTheme.ACCENT);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            // Extra ring so keyboard users can see which button has focus
            if (isFocusOwner()) {
                g2.setColor(new Color(48, 72, 110, 110));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(4, 4, getWidth() - 9, getHeight() - 9, 12, 12);
            }
            g2.dispose();
            // The text is drawn by the superclass on top
            super.paintComponent(graphics);
        }
    }

    /** Accent-coloured rounded tile that holds the role icon. */
    private static final class TileIcon implements Icon {
        // Wraps a NavIcon in an accent-colored rounded tile
        private final NavIcon icon;

        TileIcon(NavIcon.Kind kind) {
            /**
             * Creates the tile.
             *
             * @param kind which symbol to show
             */
            this.icon = new NavIcon(kind);
        }

        @Override
        /**
         * Returns the icon width.
         *
         * @return 44 pixels
         */
        public int getIconWidth() {
            return 44;
        }

        @Override
        /**
         * Returns the icon height.
         *
         * @return 44 pixels
         */
        public int getIconHeight() {
            return 44;
        }

        @Override
        /**
         * Draws the colored tile, then the symbol on top of it.
         *
         * @param component the component the icon is painted on
         * @param graphics the graphics context
         * @param x left edge
         * @param y top edge
         */
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.ACCENT);
            g2.fillRoundRect(x, y, 44, 44, 14, 14);
            g2.dispose();
            icon.paintIcon(component, graphics, x + 1, y + 1);
        }
    }
}