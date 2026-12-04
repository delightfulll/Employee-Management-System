package ui.common;

import javax.swing.*;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

public final class UiTheme {
    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color FOREGROUND = new Color(35, 48, 68);
    public static final Color ACCENT = new Color(48, 72, 110);
    public static final Color WHITE = Color.WHITE;
    public static final Color BORDER = new Color(225, 230, 237);

    public static final Font REGULAR_FONT = new Font("Avenir Next", Font.PLAIN, 14);
    public static final Font BOLD_FONT = new Font("Avenir Next", Font.BOLD, 14);

    private UiTheme() {
    }

    public static void applyTheme() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("OptionPane.messageForeground", FOREGROUND);
        UIManager.put("OptionPane.messageFont", REGULAR_FONT);

        UIManager.put("Label.foreground", FOREGROUND);
        UIManager.put("Label.font", REGULAR_FONT);

        UIManager.put("Button.font", BOLD_FONT);
        UIManager.put("Button.background", ACCENT);
        UIManager.put("Button.foreground", WHITE);
        UIManager.put("Button.focus", BACKGROUND);
        UIManager.put("Button.margin", new Insets(9, 16, 9, 16));

        UIManager.put("TextField.font", REGULAR_FONT);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", FOREGROUND);
        UIManager.put("TextField.caretForeground", ACCENT);

        UIManager.put("PasswordField.font", REGULAR_FONT);
        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("PasswordField.foreground", FOREGROUND);

        UIManager.put("ComboBox.font", REGULAR_FONT);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", FOREGROUND);

        UIManager.put("TextArea.font", REGULAR_FONT);
        UIManager.put("TextArea.background", WHITE);
        UIManager.put("TextArea.foreground", FOREGROUND);

        UIManager.put("ScrollPane.background", WHITE);
        UIManager.put("Viewport.background", WHITE);
    }

    public static JButton createButton(String text) {
        return new RoundedButton(text);
    }

    public static JButton navigationButton(String label, Runnable action) {
        JButton button = createButton(
                "<html><table width='440' cellpadding='5'>"
                        + "<tr><td><font color='#FFFFFF'>" + label + "</font></td></tr>"
                        + "</table></html>");

        button.setFont(REGULAR_FONT);
        button.setForeground(WHITE);
        button.setBackground(ACCENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setPreferredSize(new Dimension(500, 65));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> action.run());
        return button;
    }

    public static JButton smallNavigationButton(String label, String icon, Runnable action) {
        String buttonText = label.equals("Back") ? "←" : label;

        JButton button = createButton(buttonText);
        button.setFont(REGULAR_FONT);
        button.setForeground(WHITE);
        button.setBackground(ACCENT);
        button.setPreferredSize(new Dimension(110, 40));
        button.setMinimumSize(new Dimension(110, 40));
        button.setMaximumSize(new Dimension(110, 40));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.putClientProperty("smallNavigation", true);
        button.addActionListener(event -> action.run());
        return button;
    }

    public static JPanel navigationOptions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

        JPanel centeredButtons = new JPanel();
        centeredButtons.setLayout(new BoxLayout(centeredButtons, BoxLayout.Y_AXIS));
        centeredButtons.setBackground(WHITE);

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            if (button.getClientProperty("smallNavigation") != null) {
                bottomRight.add(button);
            } else {
                button.setAlignmentX(Component.CENTER_ALIGNMENT);
                button.setMaximumSize(new Dimension(500, 65));
                centeredButtons.add(button);
                centeredButtons.add(Box.createVerticalStrut(10));
            }
        }

        panel.add(centeredButtons, BorderLayout.CENTER);
        if (bottomRight.getComponentCount() > 0) {
            panel.add(bottomRight, BorderLayout.SOUTH);
        }
        return panel;
    }

    public static void styleActionButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(WHITE);
        button.setFont(BOLD_FONT);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public static JPanel actions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WHITE);

        JPanel centeredButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 5));
        centeredButtons.setBackground(WHITE);

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            styleActionButton(button);
            if (button.getClientProperty("smallNavigation") != null) {
                bottomRight.add(button);
            } else {
                centeredButtons.add(button);
            }
        }

        panel.add(centeredButtons, BorderLayout.CENTER);
        if (bottomRight.getComponentCount() > 0) {
            panel.add(bottomRight, BorderLayout.SOUTH);
        }
        return panel;
    }

    public static void addField(JPanel panel, String text, JComponent field) {
        addField(panel, new JLabel(text), field);
    }

    public static void addField(JPanel panel, JLabel label, JComponent field) {
        label.setLabelFor(field);
        panel.add(label);
        panel.add(field);
    }

    public static char[] takePassword(JPasswordField field) {
        char[] password = field.getPassword();
        field.setText("");
        return password;
    }

    private static final class RoundedButton extends JButton {
        private static final int ARC = 18;

        private RoundedButton(String text) {
            super(text);
            setFont(BOLD_FONT);
            setForeground(WHITE);
            setBackground(ACCENT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    public static final class EyeIcon implements Icon {
        private final boolean hidden;

        public EyeIcon(boolean hidden) {
            this.hidden = hidden;
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ACCENT);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            Path2D eye = new Path2D.Double();
            eye.moveTo(x + 2, y + 11);
            eye.curveTo(x + 6, y + 4, x + 16, y + 4, x + 20, y + 11);
            eye.curveTo(x + 16, y + 18, x + 6, y + 18, x + 2, y + 11);
            eye.closePath();
            g2.draw(eye);
            g2.fill(new Ellipse2D.Double(x + 8.5, y + 8.5, 5, 5));

            if (hidden) {
                g2.draw(new Line2D.Double(x + 3, y + 18, x + 19, y + 4));
            }
            g2.dispose();
        }
    }
}
