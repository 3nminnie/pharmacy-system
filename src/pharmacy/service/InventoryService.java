package pharmacy.service;

import pharmacy.dao.MedicineDAO;
import pharmacy.model.Medicine;

import java.util.ArrayList;
import java.util.List;

public class InventoryService {

    public static final int LOW_STOCK_LIMIT = 10;

    private MedicineDAO medicineDAO;

    public InventoryService() {
        medicineDAO = new MedicineDAO();
    }

    public void addMedicine(Medicine medicine) throws BusinessException {
        checkMedicine(medicine);
        Validator.checkNotPast(medicine.getExpiryDate(), "Expiry date");
        try {
            medicineDAO.insert(medicine);
        } catch (Exception e) {
            throw new BusinessException("Could not add medicine: " + e.getMessage());
        }
    }

    public void updateMedicine(Medicine medicine) throws BusinessException {
        checkMedicine(medicine);
        try {
            medicineDAO.update(medicine);
        } catch (Exception e) {
            throw new BusinessException("Could not update medicine: " + e.getMessage());
        }
    }

    public void deleteMedicine(int medicineId) throws BusinessException {
        try {
            medicineDAO.delete(medicineId);
        } catch (Exception e) {
            throw new BusinessException("Could not delete medicine. It may be used in a prescription.");
        }
    }

    public List<Medicine> getAllMedicines() throws BusinessException {
        try {
            return medicineDAO.findAll();
        } catch (Exception e) {
            throw new BusinessException("Could not load medicines: " + e.getMessage());
        }
    }

    public List<Medicine> getLowStockMedicines() throws BusinessException {
        List<Medicine> result = new ArrayList<Medicine>();
        for (Medicine m : getAllMedicines()) {
            if (m.getQuantity() <= LOW_STOCK_LIMIT) {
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

    private void checkMedicine(Medicine medicine) throws BusinessException {
        if (medicine == null) {
            throw new BusinessException("Medicine cannot be empty.");
        }
        Validator.checkNotEmpty(medicine.getName(), "Medicine name");
        Validator.checkPositive(medicine.getPrice(), "Price");
        Validator.checkNotNegative(medicine.getQuantity(), "Quantity");
    }
}
