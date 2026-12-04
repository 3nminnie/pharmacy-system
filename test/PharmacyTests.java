import pharmacy.model.Customer;
import pharmacy.model.Medicine;
import pharmacy.model.Pharmacist;
import pharmacy.model.Prescription;
import pharmacy.model.PrescriptionItem;
import pharmacy.model.Tablet;
import pharmacy.service.BusinessException;
import pharmacy.service.DispensingService;
import pharmacy.service.PasswordUtil;
import pharmacy.service.Validator;

import java.time.LocalDate;


public class PharmacyTests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testPasswordUtil();
        testValidator();
        testDispensingRules();

        System.out.println();
        System.out.println("Passed: " + passed + ", Failed: " + failed);
    }

    private static void check(boolean result, String testName) {
        if (result) {
            passed++;
            System.out.println("PASS  " + testName);
        } else {
            failed++;
            System.out.println("FAIL  " + testName);
        }
    }

    private static void testPasswordUtil() {
        String hash = PasswordUtil.hash("abc123");
        check(hash.length() == 64, "hash is 64 characters");
        check(PasswordUtil.verify("abc123", hash), "correct password is accepted");
        check(!PasswordUtil.verify("wrong", hash), "wrong password is rejected");
    }

    private static void testValidator() {
        try {
            Validator.checkNotEmpty("   ", "Name");
            check(false, "empty name is rejected");
        } catch (BusinessException e) {
            check(true, "empty name is rejected");
        }

        try {
            Validator.checkPhone("012-3456789");
            check(true, "valid phone is accepted");
        } catch (BusinessException e) {
            check(false, "valid phone is accepted");
        }

        try {
            Validator.checkPhone("12345");
            check(false, "invalid phone is rejected");
        } catch (BusinessException e) {
            check(true, "invalid phone is rejected");
        }

        try {
            Validator.checkPositive(-5, "Price");
            check(false, "negative price is rejected");
        } catch (BusinessException e) {
            check(true, "negative price is rejected");
        }

        try {
            Validator.toInt("abc", "Quantity");
            check(false, "letters as quantity are rejected");
        } catch (BusinessException e) {
            check(true, "letters as quantity are rejected");
        }
    }

    private static void testDispensingRules() {
        DispensingService service = new DispensingService();
        Customer customer = new Customer(1, "Ali", "012-3456789");
        Pharmacist pharmacist = new Pharmacist(1, "Admin", "012-0000000", "admin",
                PasswordUtil.hash("admin123"), "ADMIN");

        // Expired medicine must be blocked
        Medicine expired = new Tablet(1, "Panadol", 0.50, 100, LocalDate.now().minusDays(1), 10);
        Prescription p1 = new Prescription(customer, pharmacist);
        p1.addItem(new PrescriptionItem(expired, 2));
        try {
            service.checkPrescription(p1);
            check(false, "expired medicine is blocked");
        } catch (BusinessException e) {
            check(true, "expired medicine is blocked");
        }

        Medicine lowStock = new Tablet(2, "Zyrtec", 1.20, 5, LocalDate.now().plusYears(1), 10);
        Prescription p2 = new Prescription(customer, pharmacist);
        p2.addItem(new PrescriptionItem(lowStock, 10));
        try {
            service.checkPrescription(p2);
            check(false, "quantity above stock is blocked");
        } catch (BusinessException e) {
            check(true, "quantity above stock is blocked");
        }

        Prescription p3 = new Prescription(customer, pharmacist);
        p3.addItem(new PrescriptionItem(lowStock, 2));
        try {
            service.checkPrescription(p3);
            check(true, "normal prescription is accepted");
        } catch (BusinessException e) {
            check(false, "normal prescription is accepted");
        }

        check(service.calculateTotal(p3) > 0, "total price is calculated");
    }
}
