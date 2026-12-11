package pharmacy.gui;

import pharmacy.dao.SupplierDAO;
import pharmacy.model.Medicine;
import pharmacy.model.StockMovement;
import pharmacy.model.Supplier;
import pharmacy.service.BusinessException;
import pharmacy.service.InventoryService;
import pharmacy.service.Validator;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Stock In screen: receive deliveries from suppliers and write off stock that
 * cannot be sold. Every change is listed in the stock history table.
 */
public class StockInPanel extends JPanel implements Refreshable {

    private static final String[] REASONS = {"Expired", "Damaged", "Lost / missing", "Recalled by supplier", "Other"};

    private final InventoryService inventoryService = new InventoryService();
    private final SupplierDAO supplierDAO = new SupplierDAO();

    private List<Medicine> medicines = new ArrayList<Medicine>();
    private List<Supplier> suppliers = new ArrayList<Supplier>();

    // Receive delivery
    private final JComboBox<String> inMedicineBox = new JComboBox<String>();
    private final JComboBox<String> inSupplierBox = new JComboBox<String>();
    private final JTextField inQuantityField = new JTextField(10);
    private final JTextField invoiceField = new JTextField(14);

    // Write off
    private final JComboBox<String> outMedicineBox = new JComboBox<String>();
    private final JTextField outQuantityField = new JTextField(10);
    private final JComboBox<String> reasonBox = new JComboBox<String>(REASONS);
    private final JTextField noteField = new JTextField(14);

    private final DefaultTableModel historyModel = GuiUtil.createReadOnlyModel(
            "No", "Date", "Medicine", "Movement", "Qty", "Supplier", "Reference / reason", "User");
    private final JTable historyTable = new JTable(historyModel);

    public StockInPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(GuiUtil.createTitle("Stock In & Write-off"), BorderLayout.NORTH);
        JLabel hint = new JLabel("Stock changes only here and at checkout, so the history below always explains the stock.");
        hint.setForeground(Color.GRAY);
        top.add(hint, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(buildHistory(), BorderLayout.CENTER);
        add(buildForms(), BorderLayout.EAST);
    }

    private JComponent buildHistory() {
        GuiUtil.styleTable(historyTable);
        int[] widths = {50, 140, 170, 110, 60, 160, 180, 80};
        for (int i = 0; i < widths.length; i++) {
            historyTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        // Green for stock in, red for stock out
        DefaultTableCellRenderer qtyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (!isSelected) {
                    c.setForeground(String.valueOf(value).startsWith("-") ? GuiUtil.DANGER : GuiUtil.PRIMARY_DK);
                }
                return c;
            }
        };
        historyTable.getColumnModel().getColumn(4).setCellRenderer(qtyRenderer);

        JPanel panel = GuiUtil.titledPanel("Stock history (latest 300)", new BorderLayout());
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildForms() {
        JPanel column = new JPanel(new GridLayout(2, 1, 0, 12));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(450, 0));

        // Receive a delivery
        JPanel receive = GuiUtil.titledPanel("Receive delivery from supplier", new BorderLayout(0, 8));
        JPanel inFields = new JPanel(new GridBagLayout());
        inFields.setOpaque(false);
        GuiUtil.addFormRow(inFields, 0, "Medicine *", inMedicineBox);
        GuiUtil.addFormRow(inFields, 1, "Supplier *", inSupplierBox);
        GuiUtil.addFormRow(inFields, 2, "Quantity *", inQuantityField);
        GuiUtil.addFormRow(inFields, 3, "Invoice / DO no *", invoiceField);
        receive.add(inFields, BorderLayout.NORTH);
        JButton receiveBtn = GuiUtil.createButton("Receive stock");
        receiveBtn.addActionListener(e -> receive());
        JPanel inButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        inButtons.setOpaque(false);
        inButtons.add(receiveBtn);
        receive.add(inButtons, BorderLayout.SOUTH);

        // Write off
        JPanel writeOff = GuiUtil.titledPanel("Write off (expired, damaged, lost)", new BorderLayout(0, 8));
        JPanel outFields = new JPanel(new GridBagLayout());
        outFields.setOpaque(false);
        GuiUtil.addFormRow(outFields, 0, "Medicine *", outMedicineBox);
        GuiUtil.addFormRow(outFields, 1, "Quantity *", outQuantityField);
        GuiUtil.addFormRow(outFields, 2, "Reason *", reasonBox);
        GuiUtil.addFormRow(outFields, 3, "Note", noteField);
        writeOff.add(outFields, BorderLayout.NORTH);
        JButton writeOffBtn = GuiUtil.createButton("Write off", GuiUtil.DANGER);
        writeOffBtn.addActionListener(e -> writeOff());
        JPanel outButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        outButtons.setOpaque(false);
        outButtons.add(writeOffBtn);
        writeOff.add(outButtons, BorderLayout.SOUTH);

        // Choosing an expired medicine fills in its whole stock and the reason "Expired"
        outMedicineBox.addActionListener(e -> suggestWriteOff());

        column.add(receive);
        column.add(writeOff);
        return column;
    }

    @Override
    public void refresh() {
        inMedicineBox.removeAllItems();
        outMedicineBox.removeAllItems();
        inSupplierBox.removeAllItems();
        historyModel.setRowCount(0);
        try {
            medicines = inventoryService.getAllMedicines();
            for (Medicine m : medicines) {
                String text = m.getName() + " (" + m.getQuantity() + " in stock, " + InventoryService.statusOf(m) + ")";
                inMedicineBox.addItem(text);
                outMedicineBox.addItem(text);
            }
            suppliers = supplierDAO.findAll();
            for (Supplier s : suppliers) {
                inSupplierBox.addItem(s.getName());
            }

            DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            for (StockMovement m : inventoryService.getRecentMovements(300)) {
                String qty = (m.getQuantityChange() > 0 ? "+" : "") + m.getQuantityChange();
                historyModel.addRow(new Object[] {m.getId(), m.getCreatedAt().format(format), m.getMedicineName(),
                        m.getTypeName(), qty, m.getSupplierName() == null ? "-" : m.getSupplierName(),
                        m.getReference(), m.getUsername()});
            }
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
        inQuantityField.setText("");
        invoiceField.setText("");
        outQuantityField.setText("");
        noteField.setText("");
    }

    private Medicine chosen(JComboBox<String> box) {
        int index = box.getSelectedIndex();
        return index < 0 || index >= medicines.size() ? null : medicines.get(index);
    }

    private void receive() {
        try {
            Medicine medicine = chosen(inMedicineBox);
            int index = inSupplierBox.getSelectedIndex();
            int supplierId = index < 0 ? 0 : suppliers.get(index).getId();
            int quantity = Validator.toInt(inQuantityField.getText(), "Quantity");
            String invoice = invoiceField.getText().trim();
            if (!invoice.matches("[A-Za-z0-9/\\-]{0,40}")) {
                throw new BusinessException("Invoice number can only have letters, digits, / and -.");
            }
            inventoryService.receiveStock(medicine, supplierId, quantity, invoice);
            GuiUtil.showInfo(this, "Received " + quantity + " x " + medicine.getName() + ".");
            refresh();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    private void writeOff() {
        try {
            Medicine medicine = chosen(outMedicineBox);
            if (medicine == null) {
                throw new BusinessException("Please choose a medicine.");
            }
            int quantity = Validator.toInt(outQuantityField.getText(), "Quantity");
            String reason = (String) reasonBox.getSelectedItem();
            String note = noteField.getText().trim();
            if (note.length() > 60) {
                throw new BusinessException("Note must be 60 characters or less.");
            }
            if (!note.isEmpty()) {
                reason = reason + ": " + note;
            }
            if (!GuiUtil.confirm(this, "Write off " + quantity + " x " + medicine.getName()
                    + " (" + reason + ")?\nThis stock will be removed and cannot be sold.")) {
                return;
            }
            inventoryService.writeOff(medicine, quantity, reason);
            GuiUtil.showInfo(this, "Wrote off " + quantity + " x " + medicine.getName() + ".");
            refresh();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }

    private void suggestWriteOff() {
        Medicine medicine = chosen(outMedicineBox);
        if (medicine != null && medicine.isExpired() && medicine.getQuantity() > 0) {
            outQuantityField.setText(String.valueOf(medicine.getQuantity()));
            reasonBox.setSelectedItem("Expired");
        }
    }
}
