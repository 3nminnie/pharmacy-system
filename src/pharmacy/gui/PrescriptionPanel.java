package pharmacy.gui;

import pharmacy.dao.CustomerDAO;
import pharmacy.dao.MedicineDAO;
import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.service.AuthService;
import pharmacy.service.BusinessException;
import pharmacy.service.DispensingService;
import pharmacy.service.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionPanel extends JPanel implements Refreshable, ActionListener {

    private CustomerDAO customerDAO;
    private MedicineDAO medicineDAO;
    private DispensingService dispensingService;

    private List<Customer> customers;
    private List<Medicine> medicines;
    private List<PrescriptionItem> items;
    // "customerId:medicineId" pairs the pharmacist already accepted despite an allergy warning
    private java.util.Set<String> acceptedWarnings = new java.util.HashSet<String>();

    private JComboBox<String> cboCustomer;
    private JComboBox<String> cboMedicine;
    private JTextField txtQuantity;
    private JTextField txtDoctor;
    private JLabel lblAllergies;
    private JButton btnAddItem;
    private JButton btnRemoveItem;
    private JButton btnDispense;
    private JButton btnClear;
    private DefaultTableModel tableModel;
    private JTable table;
    private JLabel lblTotal;

    public PrescriptionPanel() {
        customerDAO = new CustomerDAO();
        medicineDAO = new MedicineDAO();
        dispensingService = new DispensingService();
        customers = new ArrayList<Customer>();
        medicines = new ArrayList<Medicine>();
        items = new ArrayList<PrescriptionItem>();

        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Top: title, then customer + doctor, then medicine + quantity
        JPanel topPanel = new JPanel(new BorderLayout(0, 10));
        topPanel.setOpaque(false);
        topPanel.add(GuiUtil.createTitle("Prescription & Dispensing"), BorderLayout.NORTH);

        cboCustomer = new JComboBox<String>();
        cboMedicine = new JComboBox<String>();
        txtQuantity = new JTextField(5);
        txtDoctor = new JTextField(18);
        txtDoctor.setToolTipText("Leave empty for an over-the-counter sale. Needed for medicines marked [Rx].");
        lblAllergies = new JLabel(" ");
        lblAllergies.setFont(GuiUtil.BOLD_FONT);
        btnAddItem = GuiUtil.createButton("Add to list");
        btnRemoveItem = GuiUtil.createButton("Remove", GuiUtil.DANGER);

        JPanel customerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        customerRow.setOpaque(false);
        customerRow.add(GuiUtil.createLabel("Customer:"));
        customerRow.add(cboCustomer);
        customerRow.add(GuiUtil.createLabel("  Doctor (if prescribed):"));
        customerRow.add(txtDoctor);
        customerRow.add(lblAllergies);

        JPanel medicineRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        medicineRow.setOpaque(false);
        medicineRow.add(GuiUtil.createLabel("Medicine:"));
        medicineRow.add(cboMedicine);
        medicineRow.add(GuiUtil.createLabel("Qty:"));
        medicineRow.add(txtQuantity);
        medicineRow.add(btnAddItem);
        medicineRow.add(btnRemoveItem);

        JPanel choosePanel = new JPanel(new GridLayout(2, 1, 0, 8));
        choosePanel.setOpaque(false);
        choosePanel.add(customerRow);
        choosePanel.add(medicineRow);
        topPanel.add(choosePanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        tableModel = GuiUtil.createReadOnlyModel(
                "No", "Medicine", "Type", "Qty", "Unit price (RM)", "Subtotal (RM)", "Storage");
        table = new JTable(tableModel);
        GuiUtil.styleTable(table);
        table.setAutoCreateRowSorter(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomPanel.setOpaque(false);
        JLabel legend = new JLabel("[Rx] = needs a doctor's prescription     ");
        legend.setForeground(Color.GRAY);
        lblTotal = new JLabel("Total: RM 0.00");
        lblTotal.setFont(GuiUtil.BOLD_FONT);
        btnClear = GuiUtil.createButton("Clear", Color.GRAY);
        btnDispense = GuiUtil.createButton("Checkout / Pay");
        bottomPanel.add(legend);
        bottomPanel.add(lblTotal);
        bottomPanel.add(btnClear);
        bottomPanel.add(btnDispense);
        add(bottomPanel, BorderLayout.SOUTH);

        btnAddItem.addActionListener(this);
        btnRemoveItem.addActionListener(this);
        btnClear.addActionListener(this);
        btnDispense.addActionListener(this);
        cboCustomer.addActionListener(e -> showAllergies());
        // MainFrame calls refresh() when this tab is opened
    }

    public void refresh() {
        cboCustomer.removeAllItems();
        cboMedicine.removeAllItems();
        try {
            customers = customerDAO.findAll();
            for (Customer c : customers) {
                cboCustomer.addItem(c.getName() + " (" + c.getPhone() + ")");
            }
            medicines = medicineDAO.findAll();
            for (Medicine m : medicines) {
                String rx = m.requiresPrescription() ? " [Rx]" : "";
                cboMedicine.addItem(m.getName() + rx + " - " + m.getQuantity() + " left");
            }
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not load data: " + pharmacy.dao.DBConnection.friendlyMessage(e));
        }
        showAllergies();
    }

    public void actionPerformed(ActionEvent e) {
        try {
            if (e.getSource() == btnAddItem) {
                addItem();
            } else if (e.getSource() == btnRemoveItem) {
                removeItem();
            } else if (e.getSource() == btnClear) {
                clearPrescription();
            } else if (e.getSource() == btnDispense) {
                dispense();
            }
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    private Customer selectedCustomer() {
        int index = cboCustomer.getSelectedIndex();
        return index == -1 || index >= customers.size() ? null : customers.get(index);
    }

    // Shows the allergies of the chosen customer in red so the pharmacist always sees them
    private void showAllergies() {
        Customer customer = selectedCustomer();
        if (customer != null && customer.hasAllergies()) {
            lblAllergies.setText("  Allergies: " + customer.getAllergies());
            lblAllergies.setForeground(GuiUtil.DANGER);
        } else {
            lblAllergies.setText(customer == null ? " " : "  No known allergies");
            lblAllergies.setForeground(Color.GRAY);
        }
    }

    /** Asks the pharmacist to confirm if the customer is allergic to this medicine. */
    private boolean allergyOk(Customer customer, Medicine medicine) {
        List<String> conflicts = DispensingService.findAllergyConflicts(customer, medicine);
        String key = customer.getId() + ":" + medicine.getId();
        if (conflicts.isEmpty() || acceptedWarnings.contains(key)) {
            return true;
        }
        boolean ok = GuiUtil.confirm(this, "WARNING: " + customer.getName() + " is allergic to "
                + String.join(", ", conflicts) + ".\n" + medicine.getName()
                + " may not be safe for this customer.\n\nContinue anyway?");
        if (ok) {
            acceptedWarnings.add(key);
            AuthService.log("ALLERGY OVERRIDE", customer.getName() + " / " + medicine.getName());
        }
        return ok;
    }

    private void addItem() throws BusinessException {
        int index = cboMedicine.getSelectedIndex();
        if (index == -1) {
            throw new BusinessException("Please choose a medicine.");
        }
        int quantity = Validator.toInt(txtQuantity.getText(), "Quantity");
        Validator.checkPositive(quantity, "Quantity");

        Medicine medicine = medicines.get(index);
        if (medicine.isExpired()) {
            throw new BusinessException(medicine.getName() + " is expired.");
        }

        // The same medicine twice becomes one line with the quantities added up
        PrescriptionItem existing = null;
        for (PrescriptionItem item : items) {
            if (item.getMedicine().getId() == medicine.getId()) {
                existing = item;
            }
        }
        int newTotal = quantity + (existing == null ? 0 : existing.getQuantity());
        if (newTotal > medicine.getQuantity()) {
            throw new BusinessException("Not enough " + medicine.getName() + ". Only "
                    + medicine.getQuantity() + " left" + (existing == null ? "." : ", and "
                    + existing.getQuantity() + " are already on the list."));
        }
        if (existing == null && !allergyOk(selectedCustomer(), medicine)) {
            return;
        }

        if (existing != null) {
            existing.setQuantity(newTotal);
        } else {
            items.add(new PrescriptionItem(medicine, quantity));
        }
        txtQuantity.setText("");
        showItems();
    }

    private void removeItem() throws BusinessException {
        int row = table.getSelectedRow();
        if (row == -1) {
            throw new BusinessException("Please click a medicine in the list first.");
        }
        items.remove(row);
        showItems();
    }

    private void dispense() throws BusinessException {
        Customer customer = selectedCustomer();
        if (customer == null) {
            throw new BusinessException("Please choose a customer.");
        }
        String doctor = txtDoctor.getText().trim();
        Validator.checkDoctorName(doctor);

        // The pharmacist who logged in (saved by AuthService at login)
        Prescription prescription = new Prescription(customer, AuthService.getCurrentUser());
        prescription.setDoctorName(doctor);
        for (PrescriptionItem item : items) {
            prescription.addItem(item);
        }

        // Check stock and rules first, then the allergies again (the customer may have changed)
        dispensingService.checkPrescription(prescription);
        for (PrescriptionItem item : items) {
            if (!allergyOk(customer, item.getMedicine())) {
                return;
            }
        }

        // Open the bill page (discount, tax, payment)
        BillDialog dialog = new BillDialog(this, prescription);
        dialog.setVisible(true);
        if (!dialog.isPaid()) {
            return;
        }
        new ReceiptDialog(this, dialog.getPaidBill()).setVisible(true);
        clearPrescription();
        refresh();
    }

    private void showItems() {
        tableModel.setRowCount(0);
        double total = 0;
        int number = 1;
        for (PrescriptionItem item : items) {
            Medicine m = item.getMedicine();
            double unitPrice = item.getUnitPrice();
            double subtotal = item.getSubtotal();
            total = total + subtotal;

            Object[] row = {
                number,
                m.getName() + (m.requiresPrescription() ? " [Rx]" : ""),
                m.getClass().getSimpleName(),
                item.getQuantity(),
                String.format("%.2f", unitPrice),
                String.format("%.2f", subtotal),
                m.getStorageInstruction()
            };
            tableModel.addRow(row);
            number++;
        }
        lblTotal.setText("Total: RM " + String.format("%.2f", total));
    }

    private void clearPrescription() {
        items.clear();
        txtQuantity.setText("");
        txtDoctor.setText("");
        acceptedWarnings.clear();
        showItems();
    }
}
