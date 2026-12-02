package pharmacy.gui;

import pharmacy.dao.SupplierDAO;
import pharmacy.model.Supplier;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;


public class SupplierPanel extends JPanel implements Refreshable {

    private final SupplierDAO supplierDAO = new SupplierDAO();

    private final DefaultTableModel tableModel = GuiUtil.createReadOnlyModel("ID", "Name", "Phone", "Email", "Address");
    private final JTable table = new JTable(tableModel);

    private final JTextField searchField = new JTextField(20);
    private final JTextField nameField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField addressField = new JTextField(20);

    
    private int selectedId = 0;

    public SupplierPanel() {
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
        top.add(GuiUtil.createTitle("Supplier Management"), BorderLayout.WEST);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        search.setOpaque(false);
        search.add(GuiUtil.createLabel("Search:"));
        search.add(searchField);
        top.add(search, BorderLayout.EAST);

        // Live search: filter the table while typing
        GuiUtil.onTextChange(searchField, this::applyFilter);
        return top;
    }

    private JScrollPane buildTable() {
        GuiUtil.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedRowIntoForm();
            }
        });
        return new JScrollPane(table);
    }

    private JPanel buildForm() {
        JPanel form = GuiUtil.titledPanel("Supplier details", new BorderLayout(0, 10));
        form.setPreferredSize(new Dimension(340, 0));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GuiUtil.addFormRow(fields, 0, "Name *", nameField);
        GuiUtil.addFormRow(fields, 1, "Phone *", phoneField);
        GuiUtil.addFormRow(fields, 2, "Email", emailField);
        GuiUtil.addFormRow(fields, 3, "Address", addressField);
        form.add(fields, BorderLayout.NORTH);

        JButton addBtn = GuiUtil.createButton("Add");
        JButton updateBtn = GuiUtil.createButton("Update");
        JButton deleteBtn = GuiUtil.createButton("Delete", GuiUtil.DANGER);
        JButton clearBtn = GuiUtil.createButton("Clear", Color.GRAY);

        addBtn.addActionListener(e -> addSupplier());
        updateBtn.addActionListener(e -> updateSupplier());
        deleteBtn.addActionListener(e -> deleteSupplier());
        clearBtn.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);
        form.add(buttons, BorderLayout.CENTER);
        return form;
    }

    // ---------- Refreshable ----------

    @Override
    public void refresh() {
        try {
            List<Supplier> suppliers = supplierDAO.findAll();
            tableModel.setRowCount(0);
            for (Supplier s : suppliers) {
                tableModel.addRow(new Object[]{
                        s.getId(), s.getName(), s.getPhone(), s.getEmail(), s.getAddress()});
            }
            clearForm();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not load suppliers: " + ex.getMessage());
        }
    }

    // ---------- Actions ----------

    private void addSupplier() {
        if (!validateForm()) {
            return;
        }
        try {
            supplierDAO.insert(readForm(0));
            GuiUtil.showInfo(this, "Supplier added.");
            refresh();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not add supplier: " + ex.getMessage());
        }
    }

    private void updateSupplier() {
        if (selectedId == 0) {
            GuiUtil.showError(this, "Please select a supplier in the table first.");
            return;
        }
        if (!validateForm()) {
            return;
        }
        try {
            supplierDAO.update(readForm(selectedId));
            GuiUtil.showInfo(this, "Supplier updated.");
            refresh();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not update supplier: " + ex.getMessage());
        }
    }

    private void deleteSupplier() {
        if (selectedId == 0) {
            GuiUtil.showError(this, "Please select a supplier in the table first.");
            return;
        }
        if (!GuiUtil.confirm(this, "Delete supplier \"" + nameField.getText().trim() + "\"?")) {
            return;
        }
        try {
            supplierDAO.delete(selectedId);
            refresh();
        } catch (Exception ex) {
            // Often happens when the supplier is still linked to medicines
            GuiUtil.showError(this, "Could not delete supplier: " + ex.getMessage());
        }
    }

    // ---------- Helpers ----------

    private Supplier readForm(int id) {
        return new Supplier(id,
                nameField.getText().trim(),
                phoneField.getText().trim(),
                emailField.getText().trim(),
                addressField.getText().trim());
    }

    private boolean validateForm() {
        if (nameField.getText().trim().isEmpty()) {
            GuiUtil.showError(this, "Supplier name is required.");
            return false;
        }
        String phone = phoneField.getText().trim();
        if (!phone.matches("[0-9+\\- ]{7,15}")) {
            GuiUtil.showError(this, "Please enter a valid phone number (7-15 digits).");
            return false;
        }
        String email = emailField.getText().trim();
        if (!email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            GuiUtil.showError(this, "Please enter a valid email address.");
            return false;
        }
        return true;
    }

    private void loadSelectedRowIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        selectedId = (Integer) tableModel.getValueAt(row, 0);
        nameField.setText(valueAt(row, 1));
        phoneField.setText(valueAt(row, 2));
        emailField.setText(valueAt(row, 3));
        addressField.setText(valueAt(row, 4));
    }

    private String valueAt(int row, int col) {
        Object v = tableModel.getValueAt(row, col);
        return v == null ? "" : v.toString();
    }

    private void clearForm() {
        selectedId = 0;
        nameField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressField.setText("");
        table.clearSelection();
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
