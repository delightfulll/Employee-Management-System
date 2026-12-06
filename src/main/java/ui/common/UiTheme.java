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

/**
 * Central place for the application's look and feel.
 *
 * Holds the color palette and fonts, applies them to Swing globally, and offers
 * factory methods for styled buttons, combo boxes, form fields and layout panels.
 * Screens call these helpers instead of styling components themselves, which keeps
 * the design consistent and means a visual change is made in one file only.
 */
public final class UiTheme {
    // ----- Color palette -----
    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color FOREGROUND = new Color(35, 48, 68);
    public static final Color ACCENT = new Color(48, 72, 110);
    public static final Color WHITE = Color.WHITE;
    public static final Color BORDER = new Color(225, 230, 237);

    // ----- Fonts -----
    public static final Font REGULAR_FONT = new Font("Avenir Next", Font.PLAIN, 14);
    public static final Font BOLD_FONT = new Font("Avenir Next", Font.BOLD, 14);

    // Private constructor: static utility class
    private UiTheme() {
    }

    /**
     * Installs the theme into Swing's UIManager so every component created afterwards
     * (panels, labels, buttons, text fields, combo boxes and so on) uses the application colors and fonts.
     * Call once at startup before any window is created.
     */
    public static void applyTheme() {
        // Panels and dialogs
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("OptionPane.messageForeground", FOREGROUND);
        UIManager.put("OptionPane.messageFont", REGULAR_FONT);

        // Labels
        UIManager.put("Label.foreground", FOREGROUND);
        UIManager.put("Label.font", REGULAR_FONT);

        // Buttons
        UIManager.put("Button.font", BOLD_FONT);
        UIManager.put("Button.background", ACCENT);
        UIManager.put("Button.foreground", WHITE);
        UIManager.put("Button.focus", BACKGROUND);
        UIManager.put("Button.margin", new Insets(9, 16, 9, 16));

        // Text inputs
        UIManager.put("TextField.font", REGULAR_FONT);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", FOREGROUND);
        UIManager.put("TextField.caretForeground", ACCENT);

        // Password fields
        UIManager.put("PasswordField.font", REGULAR_FONT);
        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("PasswordField.foreground", FOREGROUND);

        // Combo boxes
        UIManager.put("ComboBox.font", REGULAR_FONT);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", FOREGROUND);

        // Text areas
        UIManager.put("TextArea.font", REGULAR_FONT);
        UIManager.put("TextArea.background", WHITE);
        UIManager.put("TextArea.foreground", FOREGROUND);

        // Scroll panes
        UIManager.put("ScrollPane.background", WHITE);
        UIManager.put("Viewport.background", WHITE);
    }

    /**
     * Creates a standard rounded accent-colored button.
     *
     * @param text the button label
     * @return the new button
     */
    public static JButton createButton(String text) {
        return new RoundedButton(text);
    }

    /**
     * Creates a large menu button with an icon and a one-line description.
     * The icon and description are chosen from the label, so every menu looks the same.
     *
     * @param label the button's main text (also used to pick the icon and description)
     * @param action code to run when the button is clicked
     * @return the configured button
     */
    public static JButton navigationButton(String label, Runnable action) {
        // Pick the icon that matches the label (default is a person)
        NavIcon.Kind kind = switch (label) {
            case "Reports" -> NavIcon.Kind.CHART;
            case "Add an employee", "Create account" -> NavIcon.Kind.PLUS;
            case "View employees" -> NavIcon.Kind.LIST;
            case "Search employees" -> NavIcon.Kind.SEARCH;
            case "Manage salary increases" -> NavIcon.Kind.MONEY;
            case "HR administrator" -> NavIcon.Kind.BRIEFCASE;
            default -> NavIcon.Kind.PERSON;
        };
        // Pick the small grey description line shown under the label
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

    /**
     * Creates a large menu button with an icon, title and description, and a small arrow on the right.
     *
     * @param label the title text
     * @param description smaller text shown below the title
     * @param kind which icon to show
     * @return the configured button
     */
    public static JButton menuButton(String label, String description, NavIcon.Kind kind) {
        // Anonymous subclass of RoundedButton that also draws a chevron (">") at the right edge
        JButton button = new RoundedButton(
                "<html><b>" + label + "</b><br><font size='-1' color='#D3D9E8'>"
                        + description + "</font></html>") {
            @Override
            protected void paintComponent(Graphics graphics) {
                // Draw the normal button first, then the chevron on top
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
        // Accessible name lets screen readers announce the title without the HTML markup
        button.getAccessibleContext().setAccessibleName(label);
        button.setFont(REGULAR_FONT.deriveFont(15f));
        button.setIcon(new NavIcon(kind));
        button.setIconTextGap(16);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 40));
        button.setPreferredSize(new Dimension(500, 66));
        return button;
    }

    /**
     * Creates a text-only "link" button without a filled background.
     *
     * @param text the button label
     * @return the link-style button
     */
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

    /**
     * Creates a secondary navigation button. A button labelled "Back" becomes a text link with an arrow;
     * any other label becomes a small standard button.
     * The client properties act as tags that navigationOptions() and actions() read to decide where to place the button.
     *
     * @param label the button label ("Back" gets special treatment)
     * @param icon unused icon parameter kept for API compatibility
     * @param action code to run when the button is clicked
     * @return the configured button
     */
    public static JButton smallNavigationButton(String label, String icon, Runnable action) {
        // "Back" is shown as a link and tagged so layouts put it in the bottom-right corner
        if (label.equals("Back")) {
            JButton back = linkButton("\u2190 Back");
            back.putClientProperty("backLink", true);
            back.addActionListener(event -> action.run());
            return back;
        }

        // Other labels are small buttons, also tagged for the bottom-right area
        JButton button = createButton(label);
        button.setPreferredSize(new Dimension(110, 40));
        button.putClientProperty("smallNavigation", true);
        button.addActionListener(event -> action.run());
        return button;
    }

    /**
     * Lays out a group of navigation buttons: large menu buttons are stacked in the
     * center and small/back buttons are placed in the bottom-right corner.
     *
     * @param buttons the buttons to arrange
     * @return a panel containing them
     */
    public static JPanel navigationOptions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

        // Vertical stack for the main menu buttons
        JPanel centeredButtons = new JPanel();
        centeredButtons.setLayout(new BoxLayout(centeredButtons, BoxLayout.Y_AXIS));
        centeredButtons.setBackground(WHITE);

        // Row on the right for Back/small buttons
        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            // Small and Back buttons were tagged in smallNavigation(); route them to the corner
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

    /**
     * Applies the primary action-button style (accent color, bold font, hand cursor).
     *
     * @param button the button to style
     */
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

    /**
     * Lays out a row of form action buttons: normal buttons are centered and Back/small
     * buttons go to the bottom-right corner.
     *
     * @param buttons the buttons to arrange
     * @return a panel containing them
     */
    public static JPanel actions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WHITE);

        // Centered row for the main actions
        JPanel centeredButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 5));
        centeredButtons.setBackground(WHITE);

        // Corner row for Back and small buttons
        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            // Back links keep their link style; every other button gets the action style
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

    /**
     * Adds a label and its input field to a form panel. The label is linked to the field for accessibility.
     *
     * @param panel the form panel
     * @param text the label text
     * @param field the input component
     */
    public static void addField(JPanel panel, String text, JComponent field) {
        addField(panel, new JLabel(text), field);
    }

    /**
     * Adds an existing label and its input field to a form panel.
     *
     * @param panel the form panel
     * @param label the label (it is linked to the field via setLabelFor)
     * @param field the input component
     */
    public static void addField(JPanel panel, JLabel label, JComponent field) {
        label.setLabelFor(field);
        panel.add(label);
        panel.add(field);
    }

    /**
     * Creates an empty, styled combo box (drop-down list).
     *
     * @param <T> the item type
     * @return the new combo box
     */
    public static <T> JComboBox<T> createComboBox() {
        JComboBox<T> comboBox = new JComboBox<>();
        styleComboBox(comboBox);
        return comboBox;
    }

    /**
     * Creates a styled combo box that contains the given items.
     *
     * @param items the choices to show
     * @param <T> the item type
     * @return the new combo box
     */
    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> comboBox = new JComboBox<>(items);
        styleComboBox(comboBox);
        return comboBox;
    }

    /**
     * Applies the theme to a combo box: colors, border, custom arrow button and list-item renderer.
     *
     * @param comboBox the combo box to style
     * @param <T> the item type
     */
    public static <T> void styleComboBox(JComboBox<T> comboBox) {
        comboBox.setFont(REGULAR_FONT);
        comboBox.setBackground(WHITE);
        comboBox.setForeground(FOREGROUND);
        comboBox.setBorder(BorderFactory.createLineBorder(BORDER));
        // Replace the default arrow button with a themed one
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
        // Style each row of the drop-down list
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

    /**
     * Reads the characters from a password field and then clears the field,
     * so the password does not stay on screen or in the component.
     *
     * @param field the password field
     * @return the password characters (callers should wipe the array after use)
     */
    public static char[] takePassword(JPasswordField field) {
        char[] password = field.getPassword();
        field.setText("");
        return password;
    }

    /**
     * Creates a text field that only accepts digits and shows them as an SSN (###-##-####).
     *
     * @return the new field
     */
    public static JTextField createSsnField() {
        return createSsnField("");
    }

    /**
     * Creates an SSN field with a starting value.
     *
     * @param initialValue the SSN to show (may be empty)
     * @return the new field
     */
    public static JTextField createSsnField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatSsnDigits);
    }

    /**
     * Creates a phone field that formats input as ###-###-####.
     *
     * @return the new field
     */
    public static JTextField createPhoneField() {
        return createPhoneField("");
    }

    /**
     * Creates a phone field with a starting value.
     *
     * @param initialValue the phone number to show (may be empty)
     * @return the new field
     */
    public static JTextField createPhoneField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatPhoneDigits);
    }

    /**
     * Creates a ZIP code field limited to five digits.
     *
     * @return the new field
     */
    public static JTextField createZipField() {
        return createZipField("");
    }

    /**
     * Creates a ZIP code field with a starting value.
     *
     * @param initialValue the ZIP to show (may be empty)
     * @return the new field
     */
    public static JTextField createZipField(String initialValue) {
        return createFormattedField(initialValue, UiTheme::formatZipDigits);
    }

    /**
     * Shared builder for the formatted fields above.
     *
     * @param initialValue starting text (formatted before display)
     * @param formatter converts raw typed text into its formatted form
     * @return the new field
     */
    private static JTextField createFormattedField(
            String initialValue,
            java.util.function.UnaryOperator<String> formatter) {
        JTextField field = new JTextField(22);
        // A document filter intercepts every edit so invalid characters never get into the field
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(new DigitsDocumentFilter(formatter));
        }
        if (initialValue != null && !initialValue.isEmpty()) {
            field.setText(formatter.apply(initialValue));
        }
        return field;
    }

    /**
     * Adds SSN formatting to an existing text field.
     *
     * @param field the field to format
     */
    public static void installSsnFormatter(JTextField field) {
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(new DigitsDocumentFilter(UiTheme::formatSsnDigits));
        }
    }

    /**
     * Removes any input filter from a field, so it accepts free text again.
     *
     * @param field the field to reset
     */
    public static void clearDocumentFilter(JTextField field) {
        if (field.getDocument() instanceof AbstractDocument doc) {
            doc.setDocumentFilter(null);
        }
    }

    /**
     * Keeps only digits (maximum nine) and inserts dashes to produce ###-##-#### as the user types.
     *
     * @param text the raw text
     * @return the formatted partial or complete SSN
     */
    private static String formatSsnDigits(String text) {
        // Remove everything that is not a digit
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

    /**
     * Keeps only digits (maximum ten) and inserts dashes to produce ###-###-#### as the user types.
     *
     * @param text the raw text
     * @return the formatted partial or complete phone number
     */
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

    /**
     * Keeps only digits (maximum five).
     *
     * @param text the raw text
     * @return the ZIP digits
     */
    private static String formatZipDigits(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        return digits.length() > 5 ? digits.substring(0, 5) : digits;
    }

    /**
     * Document filter that reformats the whole field after every insert, replace or delete.
     * The formatting rule is passed in, so one filter class serves SSN, phone and ZIP fields.
     */
    private static final class DigitsDocumentFilter extends DocumentFilter {
        // The rule that converts raw text into the correct display format
        private final java.util.function.UnaryOperator<String> formatter;

        private DigitsDocumentFilter(java.util.function.UnaryOperator<String> formatter) {
            this.formatter = formatter;
        }

        /**
         * Handles typed or pasted text by treating it as a replacement.
         */
        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, string, attr);
        }

        @Override
        /**
         * Builds the text that the field would contain after the edit, formats it, and writes the formatted result back.
         *
         * @param fb gives access to the document
         * @param offset where the edit starts
         * @param length how many characters are replaced
         * @param text the new text (may be null)
         * @param attrs text attributes
         */
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            // Current text, then the text as it would look after this edit
            String current = fb.getDocument().getText(0, fb.getDocument().getLength());
            String next = current.substring(0, offset)
                    + (text == null ? "" : text)
                    + current.substring(offset + length);
            // Format it (remove bad characters, add dashes) and replace the whole content
            String formatted = formatter.apply(next);
            fb.replace(0, fb.getDocument().getLength(), formatted, attrs);
        }

        /**
         * Handles deletions as a replacement with empty text.
         */
        @Override
        public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
            replace(fb, offset, length, "", null);
        }
    }

    /**
     * Base class for all rounded buttons: draws a filled rounded rectangle behind the label.
     */
    private static class RoundedButton extends JButton {
        // Corner radius in pixels
        private static final int ARC = 18;

        private RoundedButton(String text) {
            super(text);
            // The default Swing look is switched off because the rounded background is painted manually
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

        /**
         * Paints the rounded background, then lets Swing paint the text and icon on top.
         *
         * @param graphics the graphics context supplied by Swing
         */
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

    /**
     * Icon of an eye used on show/hide password buttons. When "hidden" is true a diagonal
     * line is drawn through the eye.
     */
    public static final class EyeIcon implements Icon {
        // Whether to draw the slash (password currently hidden)
        private final boolean hidden;

        /**
         * Creates the icon.
         *
         * @param hidden true to draw the eye crossed out
         */
        public EyeIcon(boolean hidden) {
            this.hidden = hidden;
        }

        @Override
        /**
         * Returns the icon width.
         *
         * @return 22 pixels
         */
        public int getIconWidth() {
            return 22;
        }

        @Override
        /**
         * Returns the icon height.
         *
         * @return 22 pixels
         */
        public int getIconHeight() {
            return 22;
        }

        @Override
        /**
         * Draws the eye outline, the pupil and, if hidden, the slash.
         *
         * @param component the component the icon is painted on
         * @param graphics the graphics context
         * @param x left edge of the icon
         * @param y top edge of the icon
         */
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ACCENT);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            // Eye outline built from two curves
            Path2D eye = new Path2D.Double();
            eye.moveTo(x + 2, y + 11);
            eye.curveTo(x + 6, y + 4, x + 16, y + 4, x + 20, y + 11);
            eye.curveTo(x + 16, y + 18, x + 6, y + 18, x + 2, y + 11);
            eye.closePath();
            g2.draw(eye);
            // Pupil
            g2.fill(new Ellipse2D.Double(x + 8.5, y + 8.5, 5, 5));

            // Slash for the "hidden" state
            if (hidden) {
                g2.draw(new Line2D.Double(x + 3, y + 18, x + 19, y + 4));
            }
            g2.dispose();
        }
    }
}