package pharmacy.gui;

import pharmacy.dao.MedicineDAO;
import pharmacy.dao.SupplierDAO;
import pharmacy.model.Medicine;
import pharmacy.model.Supplier;

import pharmacy.service.AuthService;
import pharmacy.service.Validator;
import pharmacy.service.BusinessException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;


public class SupplierPanel extends JPanel implements Refreshable {

    private final SupplierDAO supplierDAO = new SupplierDAO();

    private final DefaultTableModel tableModel = GuiUtil.createReadOnlyModel("ID", "Name", "Phone", "Email", "Address", "Medicines");
    private final JTable table = new JTable(tableModel);

    // medicines supplied by the selected supplier
    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final DefaultTableModel suppliedModel = GuiUtil.createReadOnlyModel("ID", "Medicine", "Type", "Qty in stock");
    private final JTable suppliedTable = new JTable(suppliedModel);
    private final JComboBox<Medicine> medicineBox = new JComboBox<Medicine>();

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

        // top half = suppliers, bottom half = medicines of the selected supplier
        JPanel centre = new JPanel(new GridLayout(2, 1, 0, 10));
        centre.setOpaque(false);
        centre.add(buildTable());
        centre.add(buildSuppliedPanel());
        add(centre, BorderLayout.CENTER);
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

    private JPanel buildSuppliedPanel() {
        JPanel panel = GuiUtil.titledPanel("Medicines supplied by the selected supplier (click a supplier in the table above)", new BorderLayout(0, 8));
        GuiUtil.styleTable(suppliedTable);
        panel.add(new JScrollPane(suppliedTable), BorderLayout.CENTER);

        JButton linkBtn = GuiUtil.createButton("Add to supplier");
        JButton unlinkBtn = GuiUtil.createButton("Remove", GuiUtil.DANGER);
        linkBtn.addActionListener(e -> linkMedicine());
        unlinkBtn.addActionListener(e -> unlinkMedicine());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(GuiUtil.createLabel("Medicine:"));
        bar.add(medicineBox);
        bar.add(linkBtn);
        bar.add(unlinkBtn);
        panel.add(bar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildForm() {
        JPanel form = GuiUtil.titledPanel("Supplier details", new BorderLayout(0, 10));
        form.setPreferredSize(new Dimension(430, 0));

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
            java.util.Map<Integer, Integer> counts = supplierDAO.countMedicinesBySupplier();
            for (Supplier s : suppliers) {
                Integer count = counts.get(s.getId());
                tableModel.addRow(new Object[]{
                        s.getId(), s.getName(), s.getPhone(), s.getEmail(), s.getAddress(),
                        count == null ? 0 : count});
            }

            // fill the drop-down with every medicine
            medicineBox.removeAllItems();
            for (Medicine m : medicineDAO.findAll()) {
                medicineBox.addItem(m);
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
            AuthService.log("ADD SUPPLIER", nameField.getText().trim());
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
            AuthService.log("UPDATE SUPPLIER", nameField.getText().trim());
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
        if (!GuiUtil.confirm(this, "Delete supplier \"" + nameField.getText().trim() + "\"?\n"
                + "It will be hidden from lists. Past deliveries from this supplier are kept.")) {
            return;
        }
        try {
            supplierDAO.delete(selectedId);
            AuthService.log("DELETE SUPPLIER", nameField.getText().trim());
            GuiUtil.showInfo(this, "Supplier deleted.");
            refresh();
        } catch (Exception ex) {
            // Often happens when the supplier is still linked to medicines
            GuiUtil.showError(this, "Could not delete supplier: " + ex.getMessage());
        }
    }

    // Say that the selected supplier provides the chosen medicine
    private void linkMedicine() {
        if (selectedId == 0) {
            GuiUtil.showError(this, "Please select a supplier in the table first.");
            return;
        }
        Medicine medicine = (Medicine) medicineBox.getSelectedItem();
        if (medicine == null) {
            GuiUtil.showError(this, "Please choose a medicine.");
            return;
        }
        try {
            supplierDAO.addMedicine(selectedId, medicine.getId());
            loadSupplied();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not add the medicine: " + ex.getMessage());
        }
    }

    private void unlinkMedicine() {
        int row = suppliedTable.getSelectedRow();
        if (selectedId == 0 || row < 0) {
            GuiUtil.showError(this, "Please select a medicine in the lower table first.");
            return;
        }
        int medicineId = (Integer) suppliedTable.getValueAt(row, 0);
        if (!GuiUtil.confirm(this, "This supplier will no longer supply the selected medicine. Continue?")) {
            return;
        }
        try {
            supplierDAO.removeMedicine(selectedId, medicineId);
            loadSupplied();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not remove the medicine: " + ex.getMessage());
        }
    }

    private void loadSupplied() {
        suppliedModel.setRowCount(0);
        if (selectedId == 0) {
            return;
        }
        try {
            for (Medicine m : supplierDAO.findMedicines(selectedId)) {
                suppliedModel.addRow(new Object[]{m.getId(), m.getName(), m.getType(), m.getQuantity()});
            }
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not load the supplier's medicines: " + ex.getMessage());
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
        try {
            Validator.checkItemName(nameField.getText(), "Supplier name");
            Validator.checkPhone(phoneField.getText());
            Validator.checkEmail(emailField.getText());
            if (addressField.getText().trim().length() > 150) {
                throw new BusinessException("Address must be 150 characters or less.");
            }
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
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
        loadSupplied();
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
        suppliedModel.setRowCount(0);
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
