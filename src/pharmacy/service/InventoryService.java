package pharmacy.service;

import pharmacy.dao.DBConnection;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.StockMovementDAO;
import pharmacy.dao.SupplierDAO;
import pharmacy.model.Medicine;
import pharmacy.model.StockMovement;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InventoryService {

    /** A medicine with this many units or fewer is "low stock". */
    public static final int LOW_STOCK_LIMIT = 10;

    /** A medicine that expires within this many days is "expiring soon". */
    public static final int NEAR_EXPIRY_DAYS = 30;

    private MedicineDAO medicineDAO;
    private StockMovementDAO stockMovementDAO;
    private SupplierDAO supplierDAO;

    public InventoryService() {
        medicineDAO = new MedicineDAO();
        stockMovementDAO = new StockMovementDAO();
        supplierDAO = new SupplierDAO();
    }

    /** Adds a new medicine. Its starting quantity is recorded as "opening stock". */
    public void addMedicine(Medicine medicine) throws BusinessException {
        checkMedicine(medicine);
        Validator.checkNotPast(medicine.getExpiryDate(), "Expiry date");
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                medicineDAO.insert(conn, medicine);
                if (medicine.getQuantity() > 0) {
                    stockMovementDAO.insert(conn, new StockMovement(medicine.getId(), StockMovement.OPENING,
                            medicine.getQuantity(), null, "Opening stock", currentUsername()));
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new BusinessException("Could not add medicine: " + DBConnection.friendlyMessage(e));
        }
    }

    /** Changes name, price, expiry and type. The quantity is changed on the Stock In screen. */
    public void updateMedicine(Medicine medicine) throws BusinessException {
        checkMedicine(medicine);
        try {
            medicineDAO.update(medicine);
        } catch (Exception e) {
            throw new BusinessException("Could not update medicine: " + DBConnection.friendlyMessage(e));
        }
    }

    public void deleteMedicine(int medicineId) throws BusinessException {
        try {
            medicineDAO.delete(medicineId);
        } catch (Exception e) {
            throw new BusinessException("Could not delete medicine: " + DBConnection.friendlyMessage(e));
        }
    }

    /**
     * A delivery arrived: adds stock, records who supplied it and the invoice number,
     * and remembers that this supplier supplies this medicine. All in one transaction.
     */
    public void receiveStock(Medicine medicine, int supplierId, int quantity, String invoiceNo)
            throws BusinessException {
        if (medicine == null) {
            throw new BusinessException("Please choose a medicine.");
        }
        if (supplierId <= 0) {
            throw new BusinessException("Please choose the supplier who delivered the stock.");
        }
        Validator.checkPositive(quantity, "Quantity received");
        if (quantity > 100000) {
            throw new BusinessException("Quantity received looks too big. Please check it.");
        }
        Validator.checkNotEmpty(invoiceNo, "Invoice / delivery order number");

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                medicineDAO.addStock(conn, medicine.getId(), quantity);
                stockMovementDAO.insert(conn, new StockMovement(medicine.getId(), StockMovement.STOCK_IN,
                        quantity, supplierId, invoiceNo, currentUsername()));
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
            supplierDAO.addMedicine(supplierId, medicine.getId());
        } catch (Exception e) {
            throw new BusinessException("Could not receive stock: " + DBConnection.friendlyMessage(e));
        }
        AuthService.log("STOCK IN", medicine.getName() + " +" + quantity + " (" + invoiceNo.trim() + ")");
    }

    /** Removes stock that cannot be sold (expired, damaged or lost) and records the reason. */
    public void writeOff(Medicine medicine, int quantity, String reason) throws BusinessException {
        if (medicine == null) {
            throw new BusinessException("Please choose a medicine.");
        }
        Validator.checkPositive(quantity, "Quantity to write off");
        Validator.checkNotEmpty(reason, "Reason");

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!medicineDAO.reduceStock(conn, medicine.getId(), quantity)) {
                    int left = medicineDAO.currentStock(conn, medicine.getId());
                    throw new BusinessException("Cannot write off " + quantity + ". Only "
                            + Math.max(left, 0) + " " + medicine.getName() + " in stock.");
                }
                stockMovementDAO.insert(conn, new StockMovement(medicine.getId(), StockMovement.WRITE_OFF,
                        -quantity, null, reason, currentUsername()));
                conn.commit();
            } catch (SQLException | BusinessException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Could not write off stock: " + DBConnection.friendlyMessage(e));
        }
        AuthService.log("WRITE OFF", medicine.getName() + " -" + quantity + " (" + reason.trim() + ")");
    }

    public List<StockMovement> getRecentMovements(int limit) throws BusinessException {
        try {
            return stockMovementDAO.findRecent(limit);
        } catch (Exception e) {
            throw new BusinessException("Could not load stock history: " + DBConnection.friendlyMessage(e));
        }
    }

    public List<Medicine> getAllMedicines() throws BusinessException {
        try {
            return medicineDAO.findAll();
        } catch (Exception e) {
            throw new BusinessException("Could not load medicines: " + DBConnection.friendlyMessage(e));
        }
    }

    public List<Medicine> getLowStockMedicines() throws BusinessException {
        List<Medicine> result = new ArrayList<Medicine>();
        for (Medicine m : getAllMedicines()) {
            if (isLowStock(m)) {
                result.add(m);
            }
        }
        return result;
    }

    public List<Medicine> getExpiredMedicines() throws BusinessException {
        List<Medicine> result = new ArrayList<Medicine>();
        for (Medicine m : getAllMedicines()) {
            if (m.isExpired()) {
                result.add(m);
            }
        }
        return result;
    }

    public List<Medicine> getNearExpiryMedicines() throws BusinessException {
        List<Medicine> result = new ArrayList<Medicine>();
        for (Medicine m : getAllMedicines()) {
            if (m.isExpiringWithin(NEAR_EXPIRY_DAYS)) {
                result.add(m);
            }
        }
        return result;
    }

    public static boolean isLowStock(Medicine m) {
        return m.getQuantity() <= LOW_STOCK_LIMIT;
    }

    /** One word for the state of a medicine, used by every screen so they all agree. */
    public static String statusOf(Medicine m) {
        if (m.isExpired()) {
            return "Expired";
        }
        if (m.isExpiringWithin(NEAR_EXPIRY_DAYS)) {
            return "Expiring soon";
        }
        if (isLowStock(m)) {
            return "Low stock";
        }
        return "OK";
    }

    private static String currentUsername() {
        return AuthService.getCurrentUser() == null ? "?" : AuthService.getCurrentUser().getUsername();
    }

    private void checkMedicine(Medicine medicine) throws BusinessException {
        if (medicine == null) {
            throw new BusinessException("Medicine cannot be empty.");
        }
        Validator.checkNotEmpty(medicine.getName(), "Medicine name");
        Validator.checkPositive(medicine.getPrice(), "Price");
        Validator.checkNotNegative(medicine.getQuantity(), "Quantity");
    }
}
