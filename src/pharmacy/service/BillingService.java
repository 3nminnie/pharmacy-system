package pharmacy.service;

import pharmacy.dao.ActivityLogDAO;
import pharmacy.dao.BillDAO;
import pharmacy.dao.DBConnection;
import pharmacy.dao.PrescriptionDAO;
import pharmacy.model.Bill;
import pharmacy.model.Payment;
import pharmacy.model.Prescription;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Makes the bill for a prescription and saves stock, prescription, bill and payment together. */
public class BillingService {

    public static final double MAX_TAX_RATE = 30;

    private DispensingService dispensingService = new DispensingService();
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

        String user = prescription.getPharmacist() == null ? "?" : prescription.getPharmacist().getUsername();

        // The objects on screen are NOT changed here. Stock is only taken in the database
        // (with a check that enough is left), so a failed payment can be tried again safely.
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                prescriptionDAO.insert(conn, prescription);
                String receiptNo = makeReceiptNo(prescription);
                dispensingService.takeStock(conn, prescription, receiptNo, user);

                bill.setReceiptNo(receiptNo);
                bill.setPayment(payment);
                bill.setPaidAt(LocalDateTime.now());
                billDAO.insert(conn, bill);

                conn.commit();
            } catch (SQLException | BusinessException | RuntimeException e) {
                conn.rollback();
                prescription.setId(0);
                bill.setReceiptNo("");
                throw e;
            }
        } catch (BusinessException e) {
            throw new BusinessException("Payment failed. Nothing was saved. " + e.getMessage());
        } catch (Exception e) {
            throw new BusinessException("Payment failed. Nothing was saved. " + DBConnection.friendlyMessage(e));
        }

        ActivityLogDAO.log(user, "PAYMENT", bill.getReceiptNo() + " " + payment.getMethodName()
                + " RM " + String.format("%.2f", bill.getTotal()));
    }

    /** Example: RCP-20261210-00007 (date + prescription number). */
    public static String makeReceiptNo(Prescription prescription) {
        return "RCP-" + prescription.getDateIssued().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + String.format("%05d", prescription.getId());
    }
}
