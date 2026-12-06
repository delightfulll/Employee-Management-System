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
    private static final Color MUTED = new Color(95, 103, 119);
    private static final int[] DELAYS_MS = {0, 90, 170, 240, 340, 460};

    private final List<Reveal> reveals = new ArrayList<>();
    private JButton defaultBtn;

    public WelcomeScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    public String title() {
        return "Welcome";
    }

    @Override
    public boolean usesStandardLayout() {
        return false;
    }

    @Override
    public JPanel buildContent() {
        reveals.clear();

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
        defaultBtn = hr.loginButton();

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        Reveal hrReveal = new Reveal(hr, 22);
        Reveal employeeReveal = new Reveal(employee, 22);
        cards.add(hrReveal);
        cards.add(employeeReveal);
        Dimension cardsSize = new Dimension(556, hr.getPreferredSize().height);
        cards.setPreferredSize(cardsSize);
        cards.setMaximumSize(new Dimension(580, cardsSize.height));
        cards.setAlignmentX(Component.CENTER_ALIGNMENT);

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

    private void addRevealed(JPanel page, JComponent component, int rise, boolean stretch) {
        Reveal reveal = new Reveal(component, rise);
        reveal.setAlignmentX(Component.CENTER_ALIGNMENT);
        int height = reveal.getPreferredSize().height;
        reveal.setMaximumSize(new Dimension(stretch ? Integer.MAX_VALUE : reveal.getPreferredSize().width, height));
        reveals.add(reveal);
        page.add(reveal);
    }

    private void createAccount(Role role) {
        if (role == Role.EMPLOYEE) {
            navigator.showScreen(new EmployeeVerificationScreen(navigator));
        } else if (navigator.accountService().testRegistrationEnabled()) {
            navigator.showScreen(new CreateAccountScreen(navigator, null, role));
        } else {
            showError("Account creation from this menu is available in test mode. Contact HR for an account.");
        }
    }

    @Override
    public void onShown() {
        for (int i = 0; i < reveals.size(); i++) {
            reveals.get(i).start(DELAYS_MS[Math.min(i, DELAYS_MS.length - 1)], 520);
        }
    }

    private static JLabel text(String value, Font font, Color color) {
        JLabel label = new JLabel(value, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

    // ------------------------------------------------------------------------------------------

    /** White card for one role: icon + title, a one-line blurb, then Log in and Create account. */
    private static final class RoleCard extends JPanel {
        private final JButton login = UiTheme.createButton("Log in");
        private final JButton create = new OutlineButton("Create account");
        private final Timer hoverTimer = new Timer(16, event -> stepHover());
        private float hover;
        private float target;

        RoleCard(NavIcon.Kind kind, String title, String blurb, Runnable onLogin, Runnable onCreate) {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(18, 18, 22, 18));

            JLabel heading = new JLabel(title);
            heading.setFont(new Font("Avenir Next", Font.BOLD, 16));
            heading.setForeground(UiTheme.FOREGROUND);

            JPanel header = new JPanel(new BorderLayout(12, 0));
            header.setOpaque(false);
            header.add(new JLabel(new TileIcon(kind)), BorderLayout.WEST);
            header.add(heading, BorderLayout.CENTER);
            header.setAlignmentX(Component.LEFT_ALIGNMENT);
            header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));

            JLabel description = new JLabel(blurb);
            description.setFont(UiTheme.REGULAR_FONT.deriveFont(12f));
            description.setForeground(MUTED);
            description.setAlignmentX(Component.LEFT_ALIGNMENT);

            sizeButton(login);
            sizeButton(create);
            login.getAccessibleContext().setAccessibleName("Log in as " + title);
            create.getAccessibleContext().setAccessibleName("Create account as " + title);
            login.addActionListener(event -> onLogin.run());
            create.addActionListener(event -> onCreate.run());

            add(header);
            add(Box.createVerticalStrut(10));
            add(description);
            add(Box.createVerticalStrut(16));
            add(login);
            add(Box.createVerticalStrut(8));
            add(create);

            setPreferredSize(new Dimension(270, getPreferredSize().height));
            installHover(this);
        }

        JButton loginButton() {
            return login;
        }

        private static void sizeButton(JButton button) {
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setPreferredSize(new Dimension(100, 40));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }

        /** Hover is tracked on the card and every child, so moving onto a button keeps it lit. */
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
            Point mouse = getMousePosition(true);
            target = mouse != null ? 1f : 0f;
            if (!hoverTimer.isRunning()) {
                hoverTimer.start();
            }
        }

        private void stepHover() {
            hover += (target - hover) * 0.22f;
            if (Math.abs(target - hover) < 0.01f) {
                hover = target;
                hoverTimer.stop();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight() - 5;

            g2.setColor(new Color(38, 48, 100, 10 + Math.round(8 * hover)));
            for (int offset = 1; offset <= 4; offset++) {
                g2.fillRoundRect(0, offset, w, h, 20, 20);
            }
            g2.setColor(UiTheme.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h, 20, 20);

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
        OutlineButton(String text) {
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

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel model = getModel();
            if (model.isPressed()) {
                g2.setColor(new Color(214, 222, 238));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            } else if (model.isRollover()) {
                g2.setColor(new Color(232, 237, 245));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            }
            g2.setColor(UiTheme.ACCENT);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            if (isFocusOwner()) {
                g2.setColor(new Color(48, 72, 110, 110));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(4, 4, getWidth() - 9, getHeight() - 9, 12, 12);
            }
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Accent-coloured rounded tile that holds the role icon. */
    private static final class TileIcon implements Icon {
        private final NavIcon icon;

        TileIcon(NavIcon.Kind kind) {
            this.icon = new NavIcon(kind);
        }

        @Override
        public int getIconWidth() {
            return 44;
        }

        @Override
        public int getIconHeight() {
            return 44;
        }

        @Override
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