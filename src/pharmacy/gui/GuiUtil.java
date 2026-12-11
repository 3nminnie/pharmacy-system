package pharmacy.gui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;

public final class GuiUtil {

    public static final Color PRIMARY    = new Color(0x1B, 0x7F, 0x79); // teal
    public static final Color PRIMARY_DK = new Color(0x14, 0x5F, 0x5A);
    public static final Color BACKGROUND = new Color(0xF4, 0xF7, 0xF7);
    public static final Color DANGER     = new Color(0xC0, 0x39, 0x2B);
    public static final Color WARNING    = new Color(0xE6, 0x7E, 0x22);
    public static final Color CAUTION    = new Color(0x8E, 0x44, 0xAD); // purple: expiring soon
    public static final Color TEXT_DARK  = new Color(0x2C, 0x3E, 0x50);

    // Clean, easy-to-read font. Segoe UI is the standard Windows font and is
    // used by most hospital and pharmacy software. If it is missing we try the next one.
    public static final String FONT_NAME = pickFont("Segoe UI", "Calibri", "Arial", "SansSerif");

    public static final Font TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 28);
    public static final Font LABEL_FONT = new Font(FONT_NAME, Font.PLAIN, 16);
    public static final Font BOLD_FONT  = new Font(FONT_NAME, Font.BOLD, 16);

    private static String pickFont(String... names) {
        java.util.Set<String> available = new java.util.HashSet<String>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : names) {
            if (available.contains(name)) {
                return name;
            }
        }
        return "SansSerif";
    }

    private GuiUtil() { }


    public static void applySystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {

        }
        applyDefaultFonts();
    }

    // Makes every standard component (text boxes, drop-downs, pop-ups...) use our bigger font
    private static void applyDefaultFonts() {
        String[] keys = {"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "TextArea.font", "ComboBox.font", "Table.font", "List.font", "TabbedPane.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "TitledBorder.font",
                "CheckBox.font", "ToolTip.font", "FormattedTextField.font"};
        for (String key : keys) {
            UIManager.put(key, LABEL_FONT);
        }
    }

    // ---- Dialogs ----

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    /** @return true if the user clicked Yes. */
    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ---- Component factories ----

    public static JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE_FONT);
        label.setForeground(PRIMARY_DK);
        return label;
    }

    public static JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_DARK);
        return label;
    }

    public static JButton createButton(String text) {
        return createButton(text, PRIMARY);
    }

    public static JButton createButton(String text, Color background) {
        JButton button = new JButton(text);
        button.setFont(BOLD_FONT);
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        return button;
    }

    // ---- Tables ----

    public static DefaultTableModel createReadOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setFont(LABEL_FONT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xB2, 0xDF, 0xDB));
        table.setSelectionForeground(TEXT_DARK);
        table.setGridColor(new Color(0xDD, 0xE3, 0xE3));
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(BOLD_FONT);
        header.setBackground(PRIMARY);
        header.setForeground(Color.WHITE);
        header.setReorderingAllowed(false);

        // Our own header renderer, so the column titles are always visible
        // (the Windows look and feel ignores the header colours otherwise)
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            {
                setHorizontalAlignment(SwingConstants.CENTER);
                setOpaque(true);
            }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setBackground(PRIMARY);
                setForeground(Color.WHITE);
                setFont(BOLD_FONT);
                setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, PRIMARY_DK));
                return this;
            }
        });
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));

        
        if (table.getColumnCount() > 0) {
            DefaultTableCellRenderer centre = new DefaultTableCellRenderer();
            centre.setHorizontalAlignment(SwingConstants.CENTER);
            table.getColumnModel().getColumn(0).setCellRenderer(centre);
            table.getColumnModel().getColumn(0).setMaxWidth(70);
        }
    }

    
    public static void onTextChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { action.run(); }
            @Override public void removeUpdate(DocumentEvent e)  { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    // ---- Forms ----

   
    public static void addFormRow(JPanel form, int row, String labelText, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        form.add(createLabel(labelText), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    
    public static JPanel titledPanel(String title, LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(PRIMARY), title,
                        javax.swing.border.TitledBorder.LEFT,
                        javax.swing.border.TitledBorder.TOP, BOLD_FONT, PRIMARY_DK),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        return panel;
    }
}
