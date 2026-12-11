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

    private JComboBox<String> cboCustomer;
    private JComboBox<String> cboMedicine;
    private JTextField txtQuantity;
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

        // Top: title, then choose customer and medicine
        JPanel topPanel = new JPanel(new BorderLayout(0, 10));
        topPanel.setOpaque(false);
        topPanel.add(GuiUtil.createTitle("Prescription & Dispensing"), BorderLayout.NORTH);

        JPanel choosePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        choosePanel.setOpaque(false);
        cboCustomer = new JComboBox<String>();
        cboMedicine = new JComboBox<String>();
        txtQuantity = new JTextField(5);
        btnAddItem = GuiUtil.createButton("Add to list");
        btnRemoveItem = GuiUtil.createButton("Remove", GuiUtil.DANGER);

        choosePanel.add(GuiUtil.createLabel("Customer:"));
        choosePanel.add(cboCustomer);
        choosePanel.add(GuiUtil.createLabel("Medicine:"));
        choosePanel.add(cboMedicine);
        choosePanel.add(GuiUtil.createLabel("Qty:"));
        choosePanel.add(txtQuantity);
        choosePanel.add(btnAddItem);
        choosePanel.add(btnRemoveItem);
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
        lblTotal = new JLabel("Total: RM 0.00");
        lblTotal.setFont(GuiUtil.BOLD_FONT);
        btnClear = GuiUtil.createButton("Clear", Color.GRAY);
        btnDispense = GuiUtil.createButton("Checkout / Pay");
        bottomPanel.add(lblTotal);
        bottomPanel.add(btnClear);
        bottomPanel.add(btnDispense);
        add(bottomPanel, BorderLayout.SOUTH);

        btnAddItem.addActionListener(this);
        btnRemoveItem.addActionListener(this);
        btnClear.addActionListener(this);
        btnDispense.addActionListener(this);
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
                cboMedicine.addItem(m.getName() + " - " + m.getQuantity() + " left");
            }
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not load data: " + e.getMessage());
        }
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

        items.add(new PrescriptionItem(medicine, quantity));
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
        int index = cboCustomer.getSelectedIndex();
        if (index == -1) {
            throw new BusinessException("Please choose a customer.");
        }

        // The pharmacist who logged in (saved by AuthService at login)
        Prescription prescription = new Prescription(customers.get(index), AuthService.getCurrentUser());
        for (PrescriptionItem item : items) {
            prescription.addItem(item);
        }

        // Check stock first, then open the bill page (discount, tax, payment)
        dispensingService.checkPrescription(prescription);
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
            double unitPrice = m.calculatePrice();
            double subtotal = unitPrice * item.getQuantity();
            total = total + subtotal;

            Object[] row = {
                number,
                m.getName(),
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
        showItems();
    }
}
