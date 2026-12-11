package pharmacy.service;

import pharmacy.dao.DBConnection;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.dao.StockMovementDAO;
import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.model.StockMovement;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class DispensingService {

    private MedicineDAO medicineDAO;
    private PrescriptionDAO prescriptionDAO;
    private StockMovementDAO stockMovementDAO;

    public DispensingService() {
        medicineDAO = new MedicineDAO();
        prescriptionDAO = new PrescriptionDAO();
        stockMovementDAO = new StockMovementDAO();
    }


    /** Checks the prescription before it is paid. Throws a clear message if something is wrong. */
    public void checkPrescription(Prescription prescription) throws BusinessException {
        if (prescription.getCustomer() == null) {
            throw new BusinessException("Please choose a customer.");
        }
        if (prescription.getItems().size() == 0) {
            throw new BusinessException("Please add at least one medicine.");
        }
        for (PrescriptionItem item : prescription.getItems()) {
            Medicine medicine = item.getMedicine();

            Validator.checkPositive(item.getQuantity(), "Quantity");

            if (medicine.isExpired()) {
                throw new BusinessException(medicine.getName() + " is expired and cannot be dispensed.");
            }
            // Polymorphism: each medicine type decides if it needs a doctor's prescription
            if (medicine.requiresPrescription() && !prescription.hasDoctor()) {
                throw new BusinessException(medicine.getName() + " needs a doctor's prescription. "
                        + "Please enter the doctor's name.");
            }
        }

        // The same medicine may be on more than one line, so add the lines up first
        Map<Integer, Integer> totals = totalPerMedicine(prescription);
        for (PrescriptionItem item : prescription.getItems()) {
            Medicine medicine = item.getMedicine();
            int wanted = totals.get(medicine.getId());
            if (wanted > medicine.getQuantity()) {
                throw new BusinessException("Not enough " + medicine.getName()
                        + ". Only " + medicine.getQuantity() + " left, but " + wanted + " are on the list.");
            }
        }
    }

    /** Medicine id -> total quantity on the prescription (all lines of that medicine added up). */
    public static Map<Integer, Integer> totalPerMedicine(Prescription prescription) {
        Map<Integer, Integer> totals = new LinkedHashMap<Integer, Integer>();
        for (PrescriptionItem item : prescription.getItems()) {
            int id = item.getMedicine().getId();
            Integer old = totals.get(id);
            totals.put(id, (old == null ? 0 : old) + item.getQuantity());
        }
        return totals;
    }

    /**
     * The allergies of the customer that match this medicine's name, for example
     * a customer allergic to "amoxicillin" and the medicine "Amoxicillin 500mg".
     * An empty list means no warning.
     */
    public static List<String> findAllergyConflicts(Customer customer, Medicine medicine) {
        List<String> result = new ArrayList<String>();
        if (customer == null || medicine == null || customer.getAllergies() == null) {
            return result;
        }
        String medicineName = medicine.getName().toLowerCase();
        for (String allergy : customer.getAllergies().split("[,;]")) {
            String word = allergy.trim().toLowerCase();
            if (word.length() >= 3 && medicineName.contains(word)) {
                result.add(allergy.trim());
            }
        }
        return result;
    }

    public double calculateTotal(Prescription prescription) {
        double total = 0;
        for (PrescriptionItem item : prescription.getItems()) {
            total = total + item.getSubtotal();
        }
        return total;
    }

    /**
     * Takes the stock for every line of a SAVED prescription and records each change.
     * Must run inside the caller's transaction. The stock is checked again in the
     * database, so it is still correct if someone else sold the medicine meanwhile.
     */
    void takeStock(Connection conn, Prescription prescription, String reference, String username)
            throws SQLException, BusinessException {
        for (Map.Entry<Integer, Integer> line : totalPerMedicine(prescription).entrySet()) {
            int medicineId = line.getKey();
            int amount = line.getValue();
            if (!medicineDAO.reduceStock(conn, medicineId, amount)) {
                int left = medicineDAO.currentStock(conn, medicineId);
                throw new BusinessException("Not enough " + nameOf(prescription, medicineId)
                        + " in stock any more. Only " + Math.max(left, 0) + " left.");
            }
            stockMovementDAO.insert(conn, new StockMovement(medicineId, StockMovement.DISPENSE,
                    -amount, null, reference, username));
        }
    }

    private String nameOf(Prescription prescription, int medicineId) {
        for (PrescriptionItem item : prescription.getItems()) {
            if (item.getMedicine().getId() == medicineId) {
                return item.getMedicine().getName();
            }
        }
        return "medicine #" + medicineId;
    }

    /** Dispenses without a bill: saves the prescription and takes the stock in one transaction. */
    public void dispense(Prescription prescription) throws BusinessException {
        checkPrescription(prescription);

        String username = prescription.getPharmacist() == null ? "?" : prescription.getPharmacist().getUsername();
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);          // start transaction: nothing is saved yet
            try {
                prescriptionDAO.insert(conn, prescription);
                takeStock(conn, prescription, "Prescription #" + prescription.getId(), username);
                conn.commit();
            } catch (SQLException | BusinessException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (BusinessException e) {
            throw new BusinessException("Dispensing failed. Nothing was saved. " + e.getMessage());
        } catch (Exception e) {
            throw new BusinessException("Dispensing failed. Nothing was saved. " + DBConnection.friendlyMessage(e));
        }
    }
}
