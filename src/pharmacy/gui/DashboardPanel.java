package pharmacy.gui;

import pharmacy.dao.ActivityLogDAO;
import pharmacy.dao.BillDAO;
import pharmacy.dao.CustomerDAO;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.dao.SupplierDAO;
import pharmacy.model.Bill;
import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.Supplier;
import pharmacy.service.InventoryService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The first page. Every card can be clicked to open a window with a chart and a table.
 */
public class DashboardPanel extends JPanel implements Refreshable {

    private static final int LOW_STOCK_LIMIT = InventoryService.LOW_STOCK_LIMIT;
    private static final int SOON_DAYS = InventoryService.NEAR_EXPIRY_DAYS;

    private final JLabel medicinesValue     = new JLabel("-");
    private final JLabel lowStockValue      = new JLabel("-");
    private final JLabel expiredValue       = new JLabel("-");
    private final JLabel expiringValue      = new JLabel("-");
    private final JLabel suppliersValue     = new JLabel("-");
    private final JLabel customersValue     = new JLabel("-");
    private final JLabel prescriptionsValue = new JLabel("-");
    private final JLabel salesValue         = new JLabel("-");
    private final JLabel activityValue      = new JLabel("-");

    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
    private final BillDAO billDAO = new BillDAO();
    private final ActivityLogDAO activityLogDAO = new ActivityLogDAO();

    public DashboardPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(GuiUtil.createTitle("Dashboard"), BorderLayout.NORTH);
        JLabel hint = new JLabel("Click any card to see its chart and table.");
        hint.setForeground(Color.GRAY);
        top.add(hint, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(3, 3, 16, 16));
        cards.setOpaque(false);
        cards.add(createCard("Total Medicines", medicinesValue, GuiUtil.PRIMARY, () -> showMedicines()));
        cards.add(createCard("Low Stock (<= " + LOW_STOCK_LIMIT + ")", lowStockValue, GuiUtil.WARNING, () -> showLowStock()));
        cards.add(createCard("Expired Medicines", expiredValue, GuiUtil.DANGER, () -> showExpiry()));
        cards.add(createCard("Expiring in " + SOON_DAYS + " days", expiringValue, GuiUtil.CAUTION, () -> showExpiry()));
        cards.add(createCard("Suppliers", suppliersValue, GuiUtil.PRIMARY_DK, () -> showSuppliers()));
        cards.add(createCard("Customers", customersValue, GuiUtil.PRIMARY_DK, () -> showCustomers()));
        cards.add(createCard("Prescriptions", prescriptionsValue, GuiUtil.PRIMARY_DK, () -> showPrescriptions()));
        cards.add(createCard("Sales (RM)", salesValue, GuiUtil.PRIMARY, () -> showSales()));
        cards.add(createCard("Recent Activity", activityValue, GuiUtil.TEXT_DARK, () -> showActivity()));
        add(cards, BorderLayout.CENTER);

        JButton refreshButton = GuiUtil.createButton("Refresh");
        refreshButton.addActionListener(e -> refresh());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(refreshButton);
        add(south, BorderLayout.SOUTH);
    }

    private JPanel createCard(String caption, JLabel valueLabel, Color accent, Runnable onClick) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, accent),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel captionLabel = new JLabel(caption);
        captionLabel.setFont(GuiUtil.BOLD_FONT);
        captionLabel.setForeground(Color.GRAY);

        valueLabel.setFont(new Font(GuiUtil.FONT_NAME, Font.BOLD, 38));
        valueLabel.setForeground(accent);

        JLabel more = new JLabel("Click for details >");
        more.setFont(new Font(GuiUtil.FONT_NAME, Font.PLAIN, 12));
        more.setForeground(accent);

        card.add(captionLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(more, BorderLayout.SOUTH);

        card.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                try {
                    onClick.run();
                } catch (RuntimeException ex) {
                    GuiUtil.showError(DashboardPanel.this, "Could not open details: " + ex.getMessage());
                }
            }
            public void mouseEntered(MouseEvent e) {
                card.setBackground(new Color(0xEAF5F4));
            }
            public void mouseExited(MouseEvent e) {
                card.setBackground(Color.WHITE);
            }
        });
        // labels inside the card also pass the click
        for (Component c : card.getComponents()) {
            c.addMouseListener(card.getMouseListeners()[card.getMouseListeners().length - 1]);
        }
        return card;
    }

    @Override
    public void refresh() {
        try {
            List<Medicine> medicines = medicineDAO.findAll();
            int low = 0;
            int expired = 0;
            int expiring = 0;
            for (Medicine m : medicines) {
                if (m.isExpired()) {
                    expired++;
                } else if (m.isExpiringWithin(SOON_DAYS)) {
                    expiring++;
                }
                if (InventoryService.isLowStock(m)) {
                    low++;
                }
            }
            medicinesValue.setText(String.valueOf(medicines.size()));
            lowStockValue.setText(String.valueOf(low));
            expiredValue.setText(String.valueOf(expired));
            expiringValue.setText(String.valueOf(expiring));
            suppliersValue.setText(String.valueOf(supplierDAO.findAll().size()));
            customersValue.setText(String.valueOf(customerDAO.findAll().size()));
            prescriptionsValue.setText(String.valueOf(prescriptionDAO.findAll().size()));

            double sales = 0;
            for (Bill b : billDAO.findAll()) {
                sales = sales + b.getTotal();
            }
            salesValue.setText(String.format("%.2f", sales));
            activityValue.setText(String.valueOf(activityLogDAO.findRecent(500).size()));
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not load dashboard data: "
                    + pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    // ---------- Detail windows ----------

    private void open(String title, List<JComponent> charts, String[] columns, List<Object[]> rows) {
        new DetailDialog(this, title, charts, columns, rows).setVisible(true);
    }

    private String status(Medicine m) {
        return InventoryService.statusOf(m);
    }

    private void showMedicines() {
        try {
            List<Medicine> medicines = medicineDAO.findAll();
            Map<String, Double> byType = new LinkedHashMap<String, Double>();
            Map<String, Double> stock = new LinkedHashMap<String, Double>();
            List<Object[]> rows = new ArrayList<Object[]>();
            for (Medicine m : medicines) {
                Double old = byType.get(m.getType());
                byType.put(m.getType(), old == null ? 1.0 : old + 1);
                stock.put(m.getName(), (double) m.getQuantity());
                rows.add(new Object[] {m.getName(), m.getType(), m.getQuantity(),
                        String.format("%.2f", m.calculatePrice()), m.getExpiryDate().toString(), status(m)});
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new PieChartPanel("Medicines by type", byType));
            charts.add(new BarChartPanel("Stock per medicine (qty)", stock, false));
            open("Total Medicines", charts,
                    new String[] {"Medicine", "Type", "Qty", "Sell price (RM)", "Expiry", "Status"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showLowStock() {
        try {
            Map<String, Double> stock = new LinkedHashMap<String, Double>();
            List<Object[]> rows = new ArrayList<Object[]>();
            for (Medicine m : medicineDAO.findAll()) {
                if (m.getQuantity() <= LOW_STOCK_LIMIT) {
                    stock.put(m.getName(), (double) m.getQuantity());
                    rows.add(new Object[] {m.getName(), m.getType(), m.getQuantity(), status(m)});
                }
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new BarChartPanel("Low stock medicines (qty left)", stock, false));
            open("Low Stock (<= " + LOW_STOCK_LIMIT + ")", charts,
                    new String[] {"Medicine", "Type", "Qty left", "Status"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showExpiry() {
        try {
            int expired = 0;
            int soon = 0;
            int good = 0;
            List<Object[]> rows = new ArrayList<Object[]>();
            for (Medicine m : medicineDAO.findAll()) {
                if (m.isExpired()) {
                    expired++;
                } else if (m.daysToExpiry() <= SOON_DAYS) {
                    soon++;
                } else {
                    good++;
                }
                if (m.isExpired() || m.daysToExpiry() <= SOON_DAYS) {
                    rows.add(new Object[] {m.getName(), m.getExpiryDate().toString(),
                            m.daysToExpiry(), m.getQuantity(), m.isExpired() ? "Expired" : "Expiring soon"});
                }
            }
            Map<String, Double> pie = new LinkedHashMap<String, Double>();
            pie.put("Expired", (double) expired);
            pie.put("Expiring in " + SOON_DAYS + " days", (double) soon);
            pie.put("OK", (double) good);
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new PieChartPanel("Expiry status", pie));
            open("Expired / Expiring Medicines", charts,
                    new String[] {"Medicine", "Expiry date", "Days left", "Qty", "Status"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showSuppliers() {
        try {
            Map<Integer, Integer> counts = supplierDAO.countMedicinesBySupplier();
            Map<String, Double> bars = new LinkedHashMap<String, Double>();
            List<Object[]> rows = new ArrayList<Object[]>();
            for (Supplier s : supplierDAO.findAll()) {
                Integer count = counts.get(s.getId());
                bars.put(s.getName(), count == null ? 0.0 : (double) count);
                for (Medicine m : supplierDAO.findMedicines(s.getId())) {
                    rows.add(new Object[] {s.getName(), m.getName(), m.getType(), m.getQuantity()});
                }
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new BarChartPanel("Medicines supplied per supplier", bars, false));
            open("Suppliers and their medicines", charts,
                    new String[] {"Supplier", "Medicine", "Type", "Qty in stock"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showCustomers() {
        try {
            Map<Integer, Integer> visits = new LinkedHashMap<Integer, Integer>();
            Map<Integer, Double> spent = new LinkedHashMap<Integer, Double>();
            for (Prescription p : prescriptionDAO.findAll()) {
                int id = p.getCustomer().getId();
                Integer v = visits.get(id);
                visits.put(id, v == null ? 1 : v + 1);
                Double s = spent.get(id);
                spent.put(id, (s == null ? 0 : s) + p.getTotal());
            }
            Map<String, Double> bars = new LinkedHashMap<String, Double>();
            List<Object[]> rows = new ArrayList<Object[]>();
            for (Customer c : customerDAO.findAll()) {
                Integer v = visits.get(c.getId());
                Double s = spent.get(c.getId());
                bars.put(c.getName(), v == null ? 0.0 : (double) v);
                rows.add(new Object[] {c.getName(), c.getPhone(), v == null ? 0 : v,
                        String.format("%.2f", s == null ? 0.0 : s)});
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new BarChartPanel("Prescriptions per customer", bars, false));
            open("Customers", charts, new String[] {"Name", "Phone", "Prescriptions", "Spent before tax (RM)"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    /** The last 7 days, oldest first, each with 0. */
    private Map<LocalDate, Double> lastDays() {
        Map<LocalDate, Double> days = new LinkedHashMap<LocalDate, Double>();
        for (int i = 6; i >= 0; i--) {
            days.put(LocalDate.now().minusDays(i), 0.0);
        }
        return days;
    }

    private Map<String, Double> labelled(Map<LocalDate, Double> days) {
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM");
        for (Map.Entry<LocalDate, Double> e : days.entrySet()) {
            result.put(e.getKey().format(format), e.getValue());
        }
        return result;
    }

    private void showPrescriptions() {
        try {
            Map<LocalDate, Double> days = lastDays();
            List<Object[]> rows = new ArrayList<Object[]>();
            DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            for (Prescription p : prescriptionDAO.findAll()) {
                LocalDate day = p.getDateIssued().toLocalDate();
                if (days.containsKey(day)) {
                    days.put(day, days.get(day) + 1);
                }
                rows.add(new Object[] {p.getId(), p.getDateIssued().format(format), p.getCustomer().getName(),
                        p.getPharmacist().getName(), p.getItems().size(), String.format("%.2f", p.getTotal())});
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new BarChartPanel("Prescriptions in the last 7 days", labelled(days), false));
            open("Prescriptions", charts,
                    new String[] {"No", "Date", "Customer", "Pharmacist", "Items", "Total (RM)"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showSales() {
        try {
            Map<LocalDate, Double> days = lastDays();
            Map<String, Double> byMethod = new LinkedHashMap<String, Double>();
            List<Object[]> rows = new ArrayList<Object[]>();
            DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            for (Bill b : billDAO.findAll()) {
                LocalDate day = b.getPaidAt().toLocalDate();
                if (days.containsKey(day)) {
                    days.put(day, days.get(day) + b.getTotal());
                }
                String method = b.getPayment().getMethodName();
                Double old = byMethod.get(method);
                byMethod.put(method, (old == null ? 0 : old) + b.getTotal());
                rows.add(new Object[] {b.getReceiptNo(), b.getPaidAt().format(format),
                        b.getPrescription().getCustomer().getName(), method,
                        String.format("%.2f", b.getDiscountAmount()), String.format("%.2f", b.getTaxAmount()),
                        String.format("%.2f", b.getTotal())});
            }
            List<JComponent> charts = new ArrayList<JComponent>();
            charts.add(new BarChartPanel("Sales per day, last 7 days (RM)", labelled(days), true));
            charts.add(new PieChartPanel("Sales by payment method (RM)", byMethod));
            open("Sales", charts,
                    new String[] {"Receipt", "Date", "Customer", "Payment", "Discount", "Tax", "Total (RM)"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }

    private void showActivity() {
        try {
            List<Object[]> rows = new ArrayList<Object[]>();
            for (String[] line : activityLogDAO.findRecent(200)) {
                rows.add(new Object[] {line[0], line[1], line[2], line[3]});
            }
            open("Recent Activity (latest 200)", null,
                    new String[] {"Time", "User", "Action", "Details"}, rows);
        } catch (Exception ex) {
            GuiUtil.showError(this, pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }
}
