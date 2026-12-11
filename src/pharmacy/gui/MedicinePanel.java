package pharmacy.gui;

import pharmacy.model.Injection;
import pharmacy.model.Medicine;
import pharmacy.model.Syrup;
import pharmacy.model.Tablet;
import pharmacy.service.BusinessException;
import pharmacy.service.InventoryService;
import pharmacy.service.AuthService;
import pharmacy.service.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Medicine management screen: add, view, update and delete medicines.
 * Rows in red are expired, rows in orange are low on stock.
 */
public class MedicinePanel extends JPanel implements Refreshable {

    private final InventoryService inventoryService = new InventoryService();

    private final DefaultTableModel tableModel = GuiUtil.createReadOnlyModel(
            "ID", "Name", "Type", "Detail", "Price", "Sell (RM)", "Qty", "Expiry (days left)", "Status", "Supplier(s)");
    private final JTable table = new JTable(tableModel);

    private final JTextField searchField = new JTextField(20);
    private final JTextField nameField = new JTextField(20);
    private final JComboBox<String> typeBox = new JComboBox<String>(new String[]{"TABLET", "SYRUP", "INJECTION"});
    private final JLabel extraLabel = GuiUtil.createLabel("Tablets per strip *");
    private final JTextField extraField = new JTextField(20);
    private final JTextField priceField = new JTextField(20);
    private final JTextField quantityField = new JTextField(20);
    private final JTextField expiryField = new JTextField(20);
    private final JTextArea storageArea = new JTextArea(3, 20);

    // id of the medicine selected in the table (0 = nothing selected)
    private int selectedId = 0;

    public MedicinePanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(buildTop(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.EAST);
    }

    // ---------- UI building ----------

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(GuiUtil.createTitle("Medicine Management"), BorderLayout.WEST);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        search.setOpaque(false);
        search.add(GuiUtil.createLabel("Search:"));
        search.add(searchField);
        top.add(search, BorderLayout.EAST);

        GuiUtil.onTextChange(searchField, this::applyFilter);
        return top;
    }

    private JScrollPane buildTable() {
        GuiUtil.styleTable(table);

        // Colour the rows: red = expired, orange = low stock
        DefaultTableCellRenderer colourRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    int modelRow = t.convertRowIndexToModel(row);
                    String status = String.valueOf(tableModel.getValueAt(modelRow, 8));
                    if (status.equals("Expired")) {
                        c.setForeground(GuiUtil.DANGER);
                    } else if (status.equals("Expiring soon")) {
                        c.setForeground(GuiUtil.CAUTION);
                    } else if (status.equals("Low stock")) {
                        c.setForeground(GuiUtil.WARNING);
                    } else {
                        c.setForeground(GuiUtil.TEXT_DARK);
                    }
                }
                return c;
            }
        };
        for (int i = 1; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(colourRenderer);
        }

        // Column widths so the names and details are not cut off
        int[] widths = {35, 150, 80, 160, 55, 70, 40, 140, 80, 160};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(0).setMaxWidth(70);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedRowIntoForm();
            }
        });
        return new JScrollPane(table);
    }

    private JPanel buildForm() {
        JPanel form = GuiUtil.titledPanel("Medicine details", new BorderLayout(0, 10));
        form.setPreferredSize(new Dimension(380, 0));

        storageArea.setEditable(false);
        storageArea.setLineWrap(true);
        storageArea.setWrapStyleWord(true);
        storageArea.setFont(GuiUtil.LABEL_FONT);
        storageArea.setBackground(new Color(0xF4, 0xF7, 0xF7));

        // When the type changes, the label of the extra field changes too
        typeBox.addActionListener(e -> updateTypeHints());

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GuiUtil.addFormRow(fields, 0, "Name *", nameField);
        GuiUtil.addFormRow(fields, 1, "Type *", typeBox);

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 2;
        fields.add(extraLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        fields.add(extraField, c);

        GuiUtil.addFormRow(fields, 3, "Price (RM) *", priceField);
        GuiUtil.addFormRow(fields, 4, "Quantity *", quantityField);
        GuiUtil.addFormRow(fields, 5, "Expiry (yyyy-mm-dd) *", expiryField);
        GuiUtil.addFormRow(fields, 6, "Storage", new JScrollPane(storageArea));
        form.add(fields, BorderLayout.NORTH);

        JButton addBtn = GuiUtil.createButton("Add");
        JButton updateBtn = GuiUtil.createButton("Update");
        JButton deleteBtn = GuiUtil.createButton("Delete", GuiUtil.DANGER);
        JButton clearBtn = GuiUtil.createButton("Clear", Color.GRAY);

        addBtn.addActionListener(e -> addMedicine());
        updateBtn.addActionListener(e -> updateMedicine());
        deleteBtn.addActionListener(e -> deleteMedicine());
        clearBtn.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);
        form.add(buttons, BorderLayout.CENTER);

        updateTypeHints();
        return form;
    }

    // ---------- Refreshable ----------

    @Override
    public void refresh() {
        try {
            List<Medicine> medicines = inventoryService.getAllMedicines();
            java.util.Map<Integer, String> suppliers = new pharmacy.dao.SupplierDAO().findSupplierNamesByMedicine();
            tableModel.setRowCount(0);
            for (Medicine m : medicines) {
                String status = InventoryService.statusOf(m);
                tableModel.addRow(new Object[]{
                        m.getId(),
                        m.getName(),
                        m.getType(),
                        m.getExtraLabel() + ": " + formatNumber(m.getExtraValue()),
                        String.format("%.2f", m.getPrice()),
                        String.format("%.2f", m.calculatePrice()),
                        m.getQuantity(),
                        m.getExpiryDate().toString() + " (" + m.daysToExpiry() + "d)",
                        status,
                        suppliers.get(m.getId()) == null ? "-" : suppliers.get(m.getId())});
            }
            clearForm();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        } catch (java.sql.SQLException ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    // ---------- Actions ----------

    private void addMedicine() {
        try {
            Medicine medicine = readForm(0);
            inventoryService.addMedicine(medicine);
            GuiUtil.showInfo(this, "Medicine added.");
            AuthService.log("ADD MEDICINE", nameField.getText().trim());
            refresh();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    private void updateMedicine() {
        if (selectedId == 0) {
            GuiUtil.showError(this, "Please select a medicine in the table first.");
            return;
        }
        try {
            Medicine medicine = readForm(selectedId);
            inventoryService.updateMedicine(medicine);
            GuiUtil.showInfo(this, "Medicine updated.");
            AuthService.log("UPDATE MEDICINE", nameField.getText().trim());
            refresh();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    private void deleteMedicine() {
        if (selectedId == 0) {
            GuiUtil.showError(this, "Please select a medicine in the table first.");
            return;
        }
        if (!GuiUtil.confirm(this, "Delete medicine \"" + nameField.getText().trim() + "\"?\n"
                + "It will be hidden from stock and sales. Old bills that include it are kept.")) {
            return;
        }
        try {
            inventoryService.deleteMedicine(selectedId);
            AuthService.log("DELETE MEDICINE", nameField.getText().trim());
            GuiUtil.showInfo(this, "Medicine deleted.");
            refresh();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    // ---------- Helpers ----------

    // Reads the form and builds the right kind of Medicine (polymorphism)
    private Medicine readForm(int id) throws BusinessException {
        String name = nameField.getText().trim();
        Validator.checkItemName(name, "Name");

        double price = Validator.toDouble(priceField.getText(), "Price");
        int quantity = Validator.toInt(quantityField.getText(), "Quantity");
        double extra = Validator.toDouble(extraField.getText(), extraLabel.getText().replace(" *", ""));
        Validator.checkPositive(extra, extraLabel.getText().replace(" *", ""));

        LocalDate expiry = Validator.toDate(expiryField.getText(), "Expiry date");

        String type = (String) typeBox.getSelectedItem();
        if (type.equals("SYRUP")) {
            return new Syrup(id, name, price, quantity, expiry, extra);
        } else if (type.equals("INJECTION")) {
            return new Injection(id, name, price, quantity, expiry, extra);
        }
        return new Tablet(id, name, price, quantity, expiry, extra);
    }

    private void updateTypeHints() {
        String type = (String) typeBox.getSelectedItem();
        Medicine example;
        if ("SYRUP".equals(type)) {
            example = new Syrup(0, "", 0, 0, LocalDate.now(), 0);
        } else if ("INJECTION".equals(type)) {
            example = new Injection(0, "", 0, 0, LocalDate.now(), 0);
        } else {
            example = new Tablet(0, "", 0, 0, LocalDate.now(), 0);
        }
        extraLabel.setText(example.getExtraLabel() + " *");
        storageArea.setText(example.getStorageInstruction());
    }

    private void loadSelectedRowIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        selectedId = (Integer) tableModel.getValueAt(row, 0);
        nameField.setText(valueAt(row, 1));
        typeBox.setSelectedItem(valueAt(row, 2));

        // Detail looks like "Volume (ml): 100", so the number is after ": "
        String detail = valueAt(row, 3);
        extraField.setText(detail.substring(detail.indexOf(": ") + 2));
        priceField.setText(valueAt(row, 4));
        quantityField.setText(valueAt(row, 6));
        // Stock of an existing medicine is changed on the Stock In tab, so every change is recorded
        quantityField.setEnabled(false);
        quantityField.setToolTipText("Use the Stock In tab to receive or write off stock.");
        // The cell looks like "2027-12-31 (385d)": keep only the date
        String expiry = valueAt(row, 7);
        expiryField.setText(expiry.contains(" (") ? expiry.substring(0, expiry.indexOf(" (")) : expiry);
    }

    private String valueAt(int row, int col) {
        Object v = tableModel.getValueAt(row, col);
        return v == null ? "" : v.toString();
    }

    private String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private void clearForm() {
        selectedId = 0;
        nameField.setText("");
        typeBox.setSelectedIndex(0);
        extraField.setText("");
        priceField.setText("");
        quantityField.setText("");
        quantityField.setEnabled(true);
        quantityField.setToolTipText("Starting quantity of a new medicine.");
        expiryField.setText("");
        table.clearSelection();
        updateTypeHints();
    }

    private void applyFilter() {
        TableRowSorter<?> sorter = (TableRowSorter<?>) table.getRowSorter();
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
        }
    }
}
