package pharmacy.service;

import pharmacy.dao.ActivityLogDAO;
import pharmacy.dao.BillDAO;
import pharmacy.dao.DBConnection;
import pharmacy.dao.MedicineDAO;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.model.Bill;
import pharmacy.model.Medicine;
import pharmacy.model.Payment;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Makes the bill for a prescription and saves stock, prescription, bill and payment together. */
public class BillingService {

    public static final double MAX_TAX_RATE = 30;

    private DispensingService dispensingService = new DispensingService();
    private MedicineDAO medicineDAO = new MedicineDAO();
    private PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
    private BillDAO billDAO = new BillDAO();

    /** Checks the discount and tax typed by the cashier, then builds the bill (not saved yet). */
    public Bill prepareBill(Prescription prescription, String discountType, double discountValue,
                            double taxRate) throws BusinessException {
        dispensingService.checkPrescription(prescription);

        if (discountValue < 0) {
            throw new BusinessException("Discount cannot be negative.");
        }
        if (Bill.DISCOUNT_PERCENT.equals(discountType) && discountValue > 100) {
            throw new BusinessException("Discount percent cannot be more than 100.");
        }
        if (Bill.DISCOUNT_AMOUNT.equals(discountType) && discountValue > Bill.round2(prescription.getTotal())) {
            throw new BusinessException("Discount amount cannot be more than the subtotal.");
        }
        if (taxRate < 0 || taxRate > MAX_TAX_RATE) {
            throw new BusinessException("Tax rate must be between 0 and " + (int) MAX_TAX_RATE + " percent.");
        }
        return new Bill(prescription, discountType, discountValue, taxRate);
    }

    /**
     * Takes the payment and saves everything in ONE transaction:
     * stock goes down, the prescription, the bill and the payment are saved.
     * If anything fails nothing is saved.
     */
    public void checkoutAndPay(Bill bill, Payment payment) throws BusinessException {
        Prescription prescription = bill.getPrescription();
        dispensingService.checkPrescription(prescription);
        try {
            payment.validate(bill.getTotal());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(e.getMessage());
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            for (PrescriptionItem item : prescription.getItems()) {
                Medicine medicine = item.getMedicine();
                medicine.setQuantity(medicine.getQuantity() - item.getQuantity());
                medicineDAO.update(conn, medicine);
            }
            prescriptionDAO.insert(conn, prescription);

            bill.setReceiptNo(makeReceiptNo(prescription));
            bill.setPayment(payment);
            bill.setPaidAt(LocalDateTime.now());
            billDAO.insert(conn, bill);

            conn.commit();
        } catch (Exception e) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                // ignore
            }
            throw new BusinessException("Payment failed. Nothing was saved. " + DBConnection.friendlyMessage(e));
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException ex) {
                // ignore
            }
        }

        String user = prescription.getPharmacist() == null ? "?" : prescription.getPharmacist().getUsername();
        ActivityLogDAO.log(user, "PAYMENT", bill.getReceiptNo() + " " + payment.getMethodName()
                + " RM " + String.format("%.2f", bill.getTotal()));
    }

    /** Example: RCP-20261210-00007 (date + prescription number). */
    public static String makeReceiptNo(Prescription prescription) {
        return "RCP-" + prescription.getDateIssued().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + String.format("%05d", prescription.getId());
    }
}
