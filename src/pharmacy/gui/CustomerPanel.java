package pharmacy.gui;

import pharmacy.dao.CustomerDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.model.Customer;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.service.BusinessException;
import pharmacy.service.AuthService;
import pharmacy.service.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CustomerPanel extends JPanel implements Refreshable, ActionListener {

    private CustomerDAO customerDAO;
    private PrescriptionDAO prescriptionDAO;

    // prescription history of the selected customer
    private DefaultTableModel historyModel;
    private JTable historyTable;

    private DefaultTableModel tableModel;
    private JTable table;
    private JTextField txtName;
    private JTextField txtPhone;
    private JTextField txtAllergies;
    private JButton btnAdd;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;

    public CustomerPanel() {
        customerDAO = new CustomerDAO();
        prescriptionDAO = new PrescriptionDAO();

        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(GuiUtil.createTitle("Customer Management"), BorderLayout.NORTH);

        tableModel = GuiUtil.createReadOnlyModel("ID", "Name", "Phone", "Allergies");
        table = new JTable(tableModel);
        GuiUtil.styleTable(table);

        historyModel = GuiUtil.createReadOnlyModel("No", "Date", "Medicines", "Total (RM)", "Pharmacist", "Doctor");
        historyTable = new JTable(historyModel);
        GuiUtil.styleTable(historyTable);
        int[] widths = {60, 160, 320, 100, 120, 150};
        for (int i = 0; i < widths.length; i++) {
            historyTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        historyTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showReceipt();
                }
            }
        });
        JPanel history = GuiUtil.titledPanel("Prescription history of the selected customer (double-click a row to see the receipt)", new BorderLayout());
        history.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        // top half = customers, bottom half = history of the selected customer
        JPanel centre = new JPanel(new GridLayout(2, 1, 0, 10));
        centre.setOpaque(false);
        centre.add(new JScrollPane(table));
        centre.add(history);
        add(centre, BorderLayout.CENTER);

        JPanel form = GuiUtil.titledPanel("Customer details", new BorderLayout(0, 10));
        form.setPreferredSize(new Dimension(430, 0));

        txtName = new JTextField(20);
        txtPhone = new JTextField(20);
        txtAllergies = new JTextField(20);
        txtAllergies.setToolTipText("Separate with commas, e.g. Amoxicillin, Aspirin. Leave empty if none.");
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GuiUtil.addFormRow(fields, 0, "Name *", txtName);
        GuiUtil.addFormRow(fields, 1, "Phone *", txtPhone);
        GuiUtil.addFormRow(fields, 2, "Allergies", txtAllergies);
        form.add(fields, BorderLayout.NORTH);

        btnAdd = GuiUtil.createButton("Add");
        btnUpdate = GuiUtil.createButton("Update");
        btnDelete = GuiUtil.createButton("Delete", GuiUtil.DANGER);
        btnClear = GuiUtil.createButton("Clear", Color.GRAY);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(btnAdd);
        buttons.add(btnUpdate);
        buttons.add(btnDelete);
        buttons.add(btnClear);
        form.add(buttons, BorderLayout.CENTER);
        add(form, BorderLayout.EAST);

        btnAdd.addActionListener(this);
        btnUpdate.addActionListener(this);
        btnDelete.addActionListener(this);
        btnClear.addActionListener(this);

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (row != -1) {
                    txtName.setText(table.getValueAt(row, 1).toString());
                    txtPhone.setText(table.getValueAt(row, 2).toString());
                    txtAllergies.setText(table.getValueAt(row, 3).toString());
                    loadHistory(Integer.parseInt(table.getValueAt(row, 0).toString()));
                }
            }
        });
    }

    public void refresh() {
        tableModel.setRowCount(0);
        historyModel.setRowCount(0);
        try {
            List<Customer> customers = customerDAO.findAll();
            for (Customer c : customers) {
                Object[] row = {c.getId(), c.getName(), c.getPhone(), c.getAllergies()};
                tableModel.addRow(row);
            }
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not load customers: " + e.getMessage());
        }
    }

    public void actionPerformed(ActionEvent e) {
        try {
            if (e.getSource() == btnAdd) {
                addCustomer();
            } else if (e.getSource() == btnUpdate) {
                updateCustomer();
            } else if (e.getSource() == btnDelete) {
                deleteCustomer();
            } else if (e.getSource() == btnClear) {
                clearForm();
            }
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        } catch (Exception ex) {
            GuiUtil.showError(this, "Database error: " + ex.getMessage());
        }
    }

    private void addCustomer() throws Exception {
        String name = txtName.getText().trim();
        String phone = txtPhone.getText().trim();
        Validator.checkPersonName(name, "Name");
        Validator.checkPhone(phone);
        String allergies = txtAllergies.getText().trim();
        Validator.checkAllergies(allergies);

        Customer customer = new Customer(0, name, phone, allergies);   // id 0: the database creates the real id
        customerDAO.insert(customer);

        GuiUtil.showInfo(this, "Customer added.");
        AuthService.log("ADD CUSTOMER", name);
        clearForm();
        refresh();
    }

    private void updateCustomer() throws Exception {
        int id = getSelectedId();
        String name = txtName.getText().trim();
        String phone = txtPhone.getText().trim();
        Validator.checkPersonName(name, "Name");
        Validator.checkPhone(phone);
        String allergies = txtAllergies.getText().trim();
        Validator.checkAllergies(allergies);

        Customer customer = new Customer(id, name, phone, allergies);
        customerDAO.update(customer);

        GuiUtil.showInfo(this, "Customer updated.");
        AuthService.log("UPDATE CUSTOMER", name);
        clearForm();
        refresh();
    }

    private void deleteCustomer() throws Exception {
        int id = getSelectedId();
        if (GuiUtil.confirm(this, "Delete this customer?\nTheir past prescriptions and receipts are kept.")) {
            customerDAO.delete(id);
            AuthService.log("DELETE CUSTOMER", String.valueOf(id));
            GuiUtil.showInfo(this, "Customer deleted.");
            clearForm();
            refresh();
        }
    }

    private int getSelectedId() throws BusinessException {
        int row = table.getSelectedRow();
        if (row == -1) {
            throw new BusinessException("Please click a customer in the table first.");
        }
        return Integer.parseInt(table.getValueAt(row, 0).toString());
    }

    private void showReceipt() {
        int row = historyTable.getSelectedRow();
        if (row == -1) {
            return;
        }
        try {
            int prescriptionId = Integer.parseInt(historyTable.getValueAt(row, 0).toString());
            pharmacy.model.Bill bill = new pharmacy.dao.BillDAO().findByPrescriptionId(prescriptionId);
            if (bill == null) {
                GuiUtil.showInfo(this, "This old prescription has no bill.");
                return;
            }
            new ReceiptDialog(this, bill).setVisible(true);
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not open the receipt: " + pharmacy.dao.DBConnection.friendlyMessage(e));
        }
    }

    private void loadHistory(int customerId) {
        historyModel.setRowCount(0);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        try {
            List<Prescription> list = prescriptionDAO.findByCustomerId(customerId);
            for (Prescription p : list) {
                StringBuilder items = new StringBuilder();
                for (PrescriptionItem item : p.getItems()) {
                    if (items.length() > 0) {
                        items.append(", ");
                    }
                    items.append(item.getMedicine().getName()).append(" x").append(item.getQuantity());
                }
                Object[] row = {p.getId(), p.getDateIssued().format(format), items.toString(),
                        String.format("%.2f", p.getTotal()), p.getPharmacist().getName(),
                        p.hasDoctor() ? p.getDoctorName() : "-"};
                historyModel.addRow(row);
            }
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not load prescription history: " + e.getMessage());
        }
    }

    private void clearForm() {
        txtName.setText("");
        txtPhone.setText("");
        txtAllergies.setText("");
        table.clearSelection();
        historyModel.setRowCount(0);
    }
}
