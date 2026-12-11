package pharmacy.gui;

import pharmacy.model.Bill;
import pharmacy.model.Payment;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.service.BillingService;
import pharmacy.service.BusinessException;
import pharmacy.service.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * The bill page shown after the pharmacist clicks Checkout:
 * items, discount, tax, payment method, then Pay and receipt.
 */
public class BillDialog extends JDialog {

    private static final String[] DISCOUNTS = {"No discount", "Percent (%)", "Amount (RM)"};
    private static final String[] TAXES = {"No tax (0%)", "SST 6%", "Custom %"};

    private Prescription prescription;
    private BillingService billingService = new BillingService();
    private boolean paid = false;
    private Bill paidBill;

    private JComboBox<String> cboDiscount = new JComboBox<String>(DISCOUNTS);
    private JTextField txtDiscount = new JTextField("0", 8);
    private JComboBox<String> cboTax = new JComboBox<String>(TAXES);
    private JTextField txtTax = new JTextField("0", 8);
    private JComboBox<String> cboPayment = new JComboBox<String>(Payment.methodNames());
    private JLabel lblPayField = GuiUtil.createLabel("Cash given (RM):");
    private JTextField txtPayField = new JTextField(14);
    private JLabel lblSubtotal = new JLabel();
    private JLabel lblDiscount = new JLabel();
    private JLabel lblTax = new JLabel();
    private JLabel lblTotal = new JLabel();
    private JLabel lblChange = new JLabel(" ");

    public BillDialog(Component parent, Prescription prescription) {
        super(SwingUtilities.getWindowAncestor(parent), "Bill", Dialog.ModalityType.APPLICATION_MODAL);
        this.prescription = prescription;

        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // Header: customer and cashier
        JLabel header = new JLabel("Customer: " + prescription.getCustomer().getName()
                + "     Cashier: " + prescription.getPharmacist().getName());
        header.setFont(GuiUtil.BOLD_FONT);
        add(header, BorderLayout.NORTH);

        // Items
        DefaultTableModel model = GuiUtil.createReadOnlyModel("No", "Medicine", "Qty", "Unit price (RM)", "Amount (RM)");
        int no = 1;
        for (PrescriptionItem item : prescription.getItems()) {
            Object[] row = {no, item.getMedicine().getName(), item.getQuantity(),
                    String.format("%.2f", item.getUnitPrice()), String.format("%.2f", item.getSubtotal())};
            model.addRow(row);
            no++;
        }
        JTable table = new JTable(model);
        GuiUtil.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(620, 180));

        // Options and totals
        JPanel form = new JPanel(new GridBagLayout());
        GuiUtil.addFormRow(form, 0, "Discount:", rowOf(cboDiscount, txtDiscount));
        GuiUtil.addFormRow(form, 1, "Tax:", rowOf(cboTax, txtTax));
        GuiUtil.addFormRow(form, 2, "Payment:", cboPayment);
        GuiUtil.addFormRow(form, 3, "", rowOf(lblPayField, txtPayField));

        JPanel totals = new JPanel(new GridLayout(0, 1, 0, 4));
        totals.setBorder(BorderFactory.createTitledBorder("Summary"));
        totals.add(lblSubtotal);
        totals.add(lblDiscount);
        totals.add(lblTax);
        lblTotal.setFont(new Font(GuiUtil.FONT_NAME, Font.BOLD, 22));
        lblTotal.setForeground(GuiUtil.PRIMARY_DK);
        totals.add(lblTotal);
        totals.add(lblChange);

        JPanel middle = new JPanel(new BorderLayout(10, 10));
        middle.add(scroll, BorderLayout.NORTH);
        middle.add(form, BorderLayout.CENTER);
        middle.add(totals, BorderLayout.EAST);
        add(middle, BorderLayout.CENTER);

        JButton btnPay = GuiUtil.createButton("Pay & Print Receipt");
        JButton btnCancel = GuiUtil.createButton("Cancel", Color.GRAY);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(btnCancel);
        buttons.add(btnPay);
        add(buttons, BorderLayout.SOUTH);

        cboDiscount.addActionListener(e -> update());
        cboTax.addActionListener(e -> {
            if (cboTax.getSelectedIndex() == 0) {
                txtTax.setText("0");
            } else if (cboTax.getSelectedIndex() == 1) {
                txtTax.setText("6");
            }
            update();
        });
        cboPayment.addActionListener(e -> update());
        GuiUtil.onTextChange(txtDiscount, () -> update());
        GuiUtil.onTextChange(txtTax, () -> update());
        GuiUtil.onTextChange(txtPayField, () -> update());
        btnCancel.addActionListener(e -> dispose());
        btnPay.addActionListener(e -> pay());

        update();
        pack();
        setLocationRelativeTo(parent);
    }

    private JPanel rowOf(JComponent a, JComponent b) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.add(a);
        p.add(b);
        return p;
    }

    public boolean isPaid() {
        return paid;
    }

    public Bill getPaidBill() {
        return paidBill;
    }

    private String discountType() {
        int i = cboDiscount.getSelectedIndex();
        if (i == 1) {
            return Bill.DISCOUNT_PERCENT;
        }
        if (i == 2) {
            return Bill.DISCOUNT_AMOUNT;
        }
        return Bill.DISCOUNT_NONE;
    }

    private String paymentCode() {
        int i = cboPayment.getSelectedIndex();
        if (i == 0) {
            return Payment.CASH;
        }
        if (i == 1) {
            return Payment.CARD;
        }
        if (i == 2) {
            return Payment.BANK;
        }
        return Payment.EWALLET;
    }

    /** Reads the fields and builds the bill. */
    private Bill readBill() throws BusinessException {
        double discount = 0;
        if (cboDiscount.getSelectedIndex() != 0) {
            discount = Validator.toDouble(txtDiscount.getText(), "Discount");
        }
        txtDiscount.setEnabled(cboDiscount.getSelectedIndex() != 0);
        double tax = Validator.toDouble(txtTax.getText(), "Tax");
        return billingService.prepareBill(prescription, discountType(), discount, tax);
    }

    /** Refreshes the labels each time the cashier changes something. */
    private void update() {
        txtTax.setEnabled(cboTax.getSelectedIndex() == 2);
        txtDiscount.setEnabled(cboDiscount.getSelectedIndex() != 0);
        boolean cash = paymentCode().equals(Payment.CASH);
        lblPayField.setText(cash ? "Cash given (RM):" : "Reference no.:");
        txtPayField.setEnabled(true);

        try {
            Bill bill = readBill();
            lblSubtotal.setText(String.format("Subtotal:   RM %.2f", bill.getSubtotal()));
            lblDiscount.setText(String.format("Discount:  - RM %.2f", bill.getDiscountAmount()));
            lblTax.setText(String.format("Tax (%s%%):   RM %.2f", trim(bill.getTaxRate()), bill.getTaxAmount()));
            lblTotal.setText(String.format("TOTAL: RM %.2f", bill.getTotal()));
            lblChange.setText(" ");
            if (cash) {
                try {
                    double given = Double.parseDouble(txtPayField.getText().trim());
                    if (given >= bill.getTotal()) {
                        lblChange.setText(String.format("Change: RM %.2f", given - bill.getTotal()));
                    }
                } catch (NumberFormatException e) {
                    // not typed yet
                }
            }
        } catch (BusinessException e) {
            lblTotal.setText("TOTAL: -");
            lblChange.setText(e.getMessage());
        }
    }

    private String trim(double v) {
        if (v == Math.floor(v)) {
            return String.valueOf((int) v);
        }
        return String.valueOf(v);
    }

    private void pay() {
        try {
            Bill bill = readBill();
            Payment payment;
            if (paymentCode().equals(Payment.CASH)) {
                double given = Validator.toDouble(txtPayField.getText(), "Cash given");
                payment = Payment.create(Payment.CASH, given, "");
            } else {
                payment = Payment.create(paymentCode(), bill.getTotal(), txtPayField.getText().trim());
            }
            billingService.checkoutAndPay(bill, payment);
            paid = true;
            paidBill = bill;
            dispose();
        } catch (BusinessException e) {
            GuiUtil.showError(this, e.getMessage());
        }
    }
}
