package pharmacy.gui;

import pharmacy.dao.CustomerDAO;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.dao.SupplierDAO;
import pharmacy.model.Medicine;

import javax.swing.*;
import java.awt.*;
import java.util.List;


public class DashboardPanel extends JPanel implements Refreshable {

    
    private static final int LOW_STOCK_LIMIT = 10;

    private final JLabel medicinesValue    = new JLabel("-");
    private final JLabel lowStockValue     = new JLabel("-");
    private final JLabel expiredValue      = new JLabel("-");
    private final JLabel suppliersValue    = new JLabel("-");
    private final JLabel customersValue    = new JLabel("-");
    private final JLabel prescriptionsValue = new JLabel("-");

    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();

    public DashboardPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(GuiUtil.createTitle("Dashboard"), BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 3, 16, 16));
        cards.setOpaque(false);
        cards.add(createCard("Total Medicines", medicinesValue, GuiUtil.PRIMARY));
        cards.add(createCard("Low Stock (<= " + LOW_STOCK_LIMIT + ")", lowStockValue, GuiUtil.WARNING));
        cards.add(createCard("Expired Medicines", expiredValue, GuiUtil.DANGER));
        cards.add(createCard("Suppliers", suppliersValue, GuiUtil.PRIMARY_DK));
        cards.add(createCard("Customers", customersValue, GuiUtil.PRIMARY_DK));
        cards.add(createCard("Prescriptions", prescriptionsValue, GuiUtil.PRIMARY_DK));
        add(cards, BorderLayout.CENTER);

        JButton refreshButton = GuiUtil.createButton("Refresh");
        refreshButton.addActionListener(e -> refresh());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(refreshButton);
        add(south, BorderLayout.SOUTH);
    }

    private JPanel createCard(String caption, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, accent),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));

        JLabel captionLabel = new JLabel(caption);
        captionLabel.setFont(GuiUtil.BOLD_FONT);
        captionLabel.setForeground(Color.GRAY);

        valueLabel.setFont(new Font(GuiUtil.FONT_NAME, Font.BOLD, 44));
        valueLabel.setForeground(accent);

        card.add(captionLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        try {
            List<Medicine> medicines = medicineDAO.findAll();
            int low = 0;
            int expired = 0;
            for (Medicine m : medicines) {
                if (m.isExpired()) {
                    expired++;
                }
                if (m.getQuantity() <= LOW_STOCK_LIMIT) {
                    low++;
                }
            }
            medicinesValue.setText(String.valueOf(medicines.size()));
            lowStockValue.setText(String.valueOf(low));
            expiredValue.setText(String.valueOf(expired));
            suppliersValue.setText(String.valueOf(supplierDAO.findAll().size()));
            customersValue.setText(String.valueOf(customerDAO.findAll().size()));
            prescriptionsValue.setText(String.valueOf(prescriptionDAO.findAll().size()));
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not load dashboard data: " + ex.getMessage());
        }
    }
}
