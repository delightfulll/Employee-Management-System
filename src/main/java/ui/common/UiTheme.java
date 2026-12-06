package ui.common;

import javax.swing.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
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
        NavIcon.Kind kind = switch (label) {
            case "Reports" -> NavIcon.Kind.CHART;
            case "Add an employee", "Create account" -> NavIcon.Kind.PLUS;
            case "View employees" -> NavIcon.Kind.LIST;
            case "Search employees" -> NavIcon.Kind.SEARCH;
            case "Manage salary increases" -> NavIcon.Kind.MONEY;
            case "HR administrator" -> NavIcon.Kind.BRIEFCASE;
            default -> NavIcon.Kind.PERSON;
        };
        String description = switch (label) {
            case "HR administrator" -> "Sign in as an HR administrator";
            case "Employee" -> "Sign in as an employee";
            case "Log in" -> "Use an existing account";
            case "Create account" -> "Set up a new account";
            case "Reports" -> "View reports";
            case "Add an employee" -> "Create a new record";
            case "View employees" -> "Browse by job title";
            case "Search employees" -> "Find a specific person";
            case "Manage salary increases" -> "Apply or revert increases";
            case "My information" -> "View your own record";
            default -> "";
        };
        JButton button = menuButton(label, description, kind);
        button.addActionListener(event -> action.run());
        return button;
    }

    public static JButton menuButton(String label, String description, NavIcon.Kind kind) {
        JButton button = new RoundedButton(
                "<html><b>" + label + "</b><br><font size='-1' color='#D3D9E8'>"
                        + description + "</font></html>") {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(WHITE);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int x = getWidth() - 26;
                int y = getHeight() / 2;
                g2.drawLine(x, y - 5, x + 5, y);
                g2.drawLine(x + 5, y, x, y + 5);
                g2.dispose();
            }
        };
        button.getAccessibleContext().setAccessibleName(label);
        button.setFont(REGULAR_FONT.deriveFont(15f));
        button.setIcon(new NavIcon(kind));
        button.setIconTextGap(16);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 40));
        button.setPreferredSize(new Dimension(500, 66));
        return button;
    }

    public static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BOLD_FONT);
        button.setForeground(ACCENT);
        button.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 12));
        button.setBorderPainted(true);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton smallNavigationButton(String label, String icon, Runnable action) {
        if (label.equals("Back")) {
            JButton back = linkButton("\u2190 Back");
            back.putClientProperty("backLink", true);
            back.addActionListener(event -> action.run());
            return back;
        }

        JButton button = createButton(label);
        button.setPreferredSize(new Dimension(110, 40));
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
            if (button.getClientProperty("smallNavigation") != null
                    || button.getClientProperty("backLink") != null) {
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
            boolean backLink = button.getClientProperty("backLink") != null;
            if (!backLink) {
                styleActionButton(button);
            }
            if (backLink || button.getClientProperty("smallNavigation") != null) {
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

    public static <T> JComboBox<T> createComboBox() {
        JComboBox<T> comboBox = new JComboBox<>();
        styleComboBox(comboBox);
        return comboBox;
    }

    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> comboBox = new JComboBox<>(items);
        styleComboBox(comboBox);
        return comboBox;
    }

    public static <T> void styleComboBox(JComboBox<T> comboBox) {
        comboBox.setFont(REGULAR_FONT);
        comboBox.setBackground(WHITE);
        comboBox.setForeground(FOREGROUND);
        comboBox.setBorder(BorderFactory.createLineBorder(BORDER));
        comboBox.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton("▾");
                button.setFont(BOLD_FONT);
                button.setForeground(ACCENT);
                button.setBackground(WHITE);
                button.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                button.setFocusPainted(false);
                button.setContentAreaFilled(false);
                button.setCursor(new Cursor(Cursor.HAND_CURSOR));
                return button;
            }
        });
        comboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(REGULAR_FONT);
                label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                if (!isSelected) {
                    label.setBackground(WHITE);
                    label.setForeground(FOREGROUND);
                }
                return label;
            }
        });
    }

    public static char[] takePassword(JPasswordField field) {
        char[] password = field.getPassword();
        field.setText("");
        return password;
    }

    public static JTextField createSsnField() {
        return createSsnField("");
    }

    public static JTextField createSsnField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatSsnDigits);
    }

    public static JTextField createPhoneField() {
        return createPhoneField("");
    }

    public static JTextField createPhoneField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatPhoneDigits);
    }

    public static JTextField createZipField() {
        return createZipField("");
    }

    public static JTextField createZipField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatZipDigits);
    }

    private static JTextField createFormattedField(
            String initialValue,
            java.util.function.UnaryOperator<String> formatter) {
        JTextField field = new JTextField(22);
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(new DigitsDocumentFilter(formatter));
        }
        if (initialValue != null && !initialValue.isEmpty()) {
            field.setText(formatter.apply(initialValue));
        }
        return field;
    }

    public static void installSsnFormatter(JTextField field) {
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(new DigitsDocumentFilter(UiTheme::formatSsnDigits));
        }
    }

    public static void clearDocumentFilter(JTextField field) {
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(null);
        }
    }

    private static String formatSsnDigits(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.length() > 9) {
            digits = digits.substring(0, 9);
        }
        if (digits.length() <= 3) {
            return digits;
        }
        if (digits.length() <= 5) {
            return digits.substring(0, 3) + "-" + digits.substring(3);
        }
        return digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + digits.substring(5);
    }

    private static String formatPhoneDigits(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.length() > 10) {
            digits = digits.substring(0, 10);
        }
        if (digits.length() <= 3) {
            return digits;
        }
        if (digits.length() <= 6) {
            return digits.substring(0, 3) + "-" + digits.substring(3);
        }
        return digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
    }

    private static String formatZipDigits(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        return digits.length() > 5 ? digits.substring(0, 5) : digits;
    }

    private static final class DigitsDocumentFilter extends DocumentFilter {
        private final java.util.function.UnaryOperator<String> formatter;

        private DigitsDocumentFilter(java.util.function.UnaryOperator<String> formatter) {
            this.formatter = formatter;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, string, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String current = fb.getDocument().getText(0, fb.getDocument().getLength());
            String next = current.substring(0, offset)
                    + (text == null ? "" : text)
                    + current.substring(offset + length);
            String formatted = formatter.apply(next);
            fb.replace(0, fb.getDocument().getLength(), formatted, attrs);
        }

        @Override
        public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
            replace(fb, offset, length, "", null);
        }
    }

    private static class RoundedButton extends JButton {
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