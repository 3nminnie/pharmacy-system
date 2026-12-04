package pharmacy.service;

import pharmacy.dao.DBConnection;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.model.Medicine;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;

import java.sql.Connection;
import java.sql.SQLException;


public class DispensingService {

    private MedicineDAO medicineDAO;
    private PrescriptionDAO prescriptionDAO;

    public DispensingService() {
        medicineDAO = new MedicineDAO();
        prescriptionDAO = new PrescriptionDAO();
    }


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
            if (item.getQuantity() > medicine.getQuantity()) {
                throw new BusinessException("Not enough " + medicine.getName()
                        + ". Only " + medicine.getQuantity() + " left.");
            }
        }
    }


    public double calculateTotal(Prescription prescription) {
        double total = 0;
        for (PrescriptionItem item : prescription.getItems()) {
            total = total + item.getMedicine().calculatePrice() * item.getQuantity();
        }
        return total;
    }

    public void dispense(Prescription prescription) throws BusinessException {
        checkPrescription(prescription);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);          // start transaction: nothing is saved yet

            for (PrescriptionItem item : prescription.getItems()) {
                Medicine medicine = item.getMedicine();
                medicine.setQuantity(medicine.getQuantity() - item.getQuantity());
                medicineDAO.update(conn, medicine);
            }
            prescriptionDAO.insert(conn, prescription);

            conn.commit();                      
        } catch (Exception e) {
            try {
                if (conn != null) {
                    conn.rollback();            
                }
            } catch (SQLException ex) {
                
            }
            throw new BusinessException("Dispensing failed. Nothing was saved. " + e.getMessage());
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);   
                }
            } catch (SQLException ex) {
                
            }
        }
    }
}
