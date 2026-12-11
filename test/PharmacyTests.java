import pharmacy.model.Bill;
import pharmacy.model.Customer;
import pharmacy.model.Payment;
import pharmacy.service.BillingService;
import pharmacy.service.ReceiptService;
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
        testNameValidation();
        testBillMath();
        testPayments();
        testReceipt();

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

    private static boolean fails(String kind, String value) {
        try {
            if (kind.equals("name")) {
                Validator.checkPersonName(value, "Name");
            } else if (kind.equals("user")) {
                Validator.checkUsername(value);
            } else if (kind.equals("phone")) {
                Validator.checkPhone(value);
            } else if (kind.equals("email")) {
                Validator.checkEmail(value);
            }
            return false;
        } catch (BusinessException e) {
            return true;
        }
    }

    private static void testNameValidation() {
        check(!fails("name", "Ali Hassan"), "name with letters is accepted");
        check(!fails("name", "Siti Nur Aisyah binti Ahmad"), "long Malay name is accepted");
        check(!fails("name", "Tan Ah Kow s/o O'Neil-Lim"), "name with / ' - is accepted");
        check(fails("name", "Ali123"), "name with numbers is rejected");
        check(fails("name", "R2D2"), "name with a digit inside is rejected");
        check(fails("name", "A"), "one-letter name is rejected");
        check(fails("name", "Ali@home"), "name with symbols is rejected");
        check(!fails("user", "sarah"), "letters-only username is accepted");
        check(fails("user", "sarah1"), "username with a number is rejected");
        check(fails("user", "abc"), "username shorter than 4 is rejected");
        check(fails("phone", "abcdefghij"), "phone with letters is rejected");
        check(fails("phone", "0123"), "phone with too few digits is rejected");
        check(!fails("phone", "+60 12-345 6789"), "phone with +60 and spaces is accepted");
        check(!fails("email", ""), "empty email is accepted (optional)");
        check(fails("email", "abc@"), "bad email is rejected");
    }

    private static Prescription samplePrescription() {
        Customer customer = new Customer(1, "Ali", "012-3456789");
        Pharmacist pharmacist = new Pharmacist(1, "Admin", "012-0000000", "admin",
                PasswordUtil.hash("admin123"), "ADMIN");
        Medicine tablet = new Tablet(1, "Panadol", 5.00, 100, LocalDate.now().plusYears(1), 1);
        Prescription p = new Prescription(customer, pharmacist);
        p.addItem(new PrescriptionItem(tablet, 3));
        p.setId(7);
        return p;
    }

    private static void testBillMath() {
        Prescription p = samplePrescription();
        Bill none = new Bill(p, Bill.DISCOUNT_NONE, 0, 0);
        check(none.getTotal() == 15.00, "bill without discount or tax = subtotal");

        Bill percent = new Bill(p, Bill.DISCOUNT_PERCENT, 10, 6);
        check(percent.getDiscountAmount() == 1.50, "10 percent discount is RM 1.50");
        check(percent.getTaxAmount() == 0.81, "6 percent tax is on the discounted amount");
        check(percent.getTotal() == 14.31, "total = subtotal - discount + tax");

        Bill amount = new Bill(p, Bill.DISCOUNT_AMOUNT, 100, 0);
        check(amount.getTotal() == 0.00, "discount cannot be more than the subtotal");

        BillingService service = new BillingService();
        try {
            service.prepareBill(p, Bill.DISCOUNT_PERCENT, 150, 0);
            check(false, "discount over 100 percent is rejected");
        } catch (BusinessException e) {
            check(true, "discount over 100 percent is rejected");
        }
    }

    private static void testPayments() {
        Payment cash = Payment.create(Payment.CASH, 20, "");
        check(cash.getChange(14.31) == 5.69, "cash change is calculated");
        try {
            Payment.create(Payment.CASH, 10, "").validate(14.31);
            check(false, "cash less than total is rejected");
        } catch (IllegalArgumentException e) {
            check(true, "cash less than total is rejected");
        }
        try {
            Payment.create(Payment.CARD, 14.31, "ab").validate(14.31);
            check(false, "short card approval code is rejected");
        } catch (IllegalArgumentException e) {
            check(true, "short card approval code is rejected");
        }
        Payment bank = Payment.create(Payment.BANK, 14.31, "TRX-20261210-01");
        check(bank.getMethodName().equals("Bank Transfer"), "bank transfer has its own name");
        check(bank.getChange(14.31) == 0, "bank transfer gives no change");
    }

    private static void testReceipt() {
        Prescription p = samplePrescription();
        Bill bill = new Bill(p, Bill.DISCOUNT_PERCENT, 10, 6);
        bill.setReceiptNo("RCP-TEST-00007");
        bill.setPayment(Payment.create(Payment.CASH, 20, ""));
        String text = new ReceiptService().build(bill);
        check(text.contains("RCP-TEST-00007"), "receipt shows the receipt number");
        check(text.contains("Panadol"), "receipt lists the medicine");
        check(text.contains("14.31"), "receipt shows the total");
        check(text.contains("5.69"), "receipt shows the change");
    }
}
