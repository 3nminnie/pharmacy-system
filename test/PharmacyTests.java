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
        testStockRules();
        testMoneyRounding();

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
        check(hash.startsWith("pbkdf2$"), "new hashes use salted PBKDF2");
        check(PasswordUtil.verify("abc123", hash), "correct password is accepted");
        check(!PasswordUtil.verify("wrong", hash), "wrong password is rejected");
        check(!hash.equals(PasswordUtil.hash("abc123")), "same password gives a different hash (random salt)");
        check(!PasswordUtil.isLegacy(hash), "a PBKDF2 hash is not marked as old");

        // Old SHA-256 hash of "admin123" (from the sample data) must still log in
        String oldHash = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        check(PasswordUtil.isLegacy(oldHash), "old SHA-256 hash is recognised");
        check(PasswordUtil.verify("admin123", oldHash), "old SHA-256 hash still accepts the right password");
        check(!PasswordUtil.verify("admin124", oldHash), "old SHA-256 hash rejects a wrong password");
        check(!PasswordUtil.verify("abc123", "garbage"), "a broken hash never matches");
    }

    private static void testStockRules() {
        DispensingService service = new DispensingService();
        Customer customer = new Customer(1, "Ali", "012-3456789");
        Pharmacist pharmacist = new Pharmacist(1, "Admin", "012-0000000", "admin", "x", "ADMIN");
        Medicine panadol = new Tablet(1, "Panadol", 0.50, 200, LocalDate.now().plusYears(1), 10);

        // 150 + 150 of the same medicine when only 200 are in stock: must be blocked
        Prescription twoLines = new Prescription(customer, pharmacist);
        twoLines.addItem(new PrescriptionItem(panadol, 150));
        twoLines.addItem(new PrescriptionItem(panadol, 150));
        try {
            service.checkPrescription(twoLines);
            check(false, "same medicine on two lines cannot exceed the stock");
        } catch (BusinessException e) {
            check(true, "same medicine on two lines cannot exceed the stock");
        }
        check(DispensingService.totalPerMedicine(twoLines).get(1) == 300, "quantities of the same medicine are added up");

        // Checking must never change the stock on screen
        check(panadol.getQuantity() == 200, "checking a prescription does not change the stock");

        // Injections need a doctor's prescription (polymorphism: Injection.requiresPrescription)
        Medicine injection = new pharmacy.model.Injection(2, "Vitamin B12 Inj", 8.50, 25,
                LocalDate.now().plusYears(1), 1);
        check(injection.requiresPrescription(), "injections need a prescription");
        check(!panadol.requiresPrescription(), "tablets can be sold over the counter");
        Prescription noDoctor = new Prescription(customer, pharmacist);
        noDoctor.addItem(new PrescriptionItem(injection, 1));
        try {
            service.checkPrescription(noDoctor);
            check(false, "injection without a doctor is blocked");
        } catch (BusinessException e) {
            check(true, "injection without a doctor is blocked");
        }
        noDoctor.setDoctorName("Dr. Lim Wei Ming");
        try {
            service.checkPrescription(noDoctor);
            check(true, "injection with a doctor's name is accepted");
        } catch (BusinessException e) {
            check(false, "injection with a doctor's name is accepted");
        }

        // Near expiry
        Medicine soon = new Tablet(3, "Amoxicillin 500mg", 1.00, 40, LocalDate.now().plusDays(20), 10);
        check(soon.isExpiringWithin(30), "medicine expiring in 20 days is 'expiring soon'");
        check(!panadol.isExpiringWithin(30), "medicine expiring next year is not 'expiring soon'");
        check(pharmacy.service.InventoryService.statusOf(soon).equals("Expiring soon"), "status shows expiring soon");

        // Allergy warning
        Customer allergic = new Customer(2, "Mei Ling", "016-9876543", "amoxicillin, Aspirin");
        check(DispensingService.findAllergyConflicts(allergic, soon).size() == 1, "allergy to amoxicillin is found");
        check(DispensingService.findAllergyConflicts(allergic, panadol).isEmpty(), "no warning for a safe medicine");
        check(DispensingService.findAllergyConflicts(customer, soon).isEmpty(), "no warning without allergies");
        check(!fails("allergies", "Amoxicillin, Aspirin"), "allergy list is accepted");
        check(fails("allergies", "Aspirin <script>"), "allergy list with symbols is rejected");
        check(!fails("doctor", ""), "empty doctor name is accepted (over the counter)");
        check(fails("doctor", "Dr 123"), "doctor name with numbers is rejected");
    }

    private static void testMoneyRounding() {
        check(Bill.round2(1.005) == 1.01, "1.005 rounds up to 1.01");
        check(Bill.round2(2.675) == 2.68, "2.675 rounds up to 2.68");
        check(Bill.round2(0.1 + 0.2) == 0.30, "0.1 + 0.2 becomes 0.30");
        check(Payment.create(Payment.CASH, 20, "").getChange(19.99) == 0.01, "change of 1 sen is exact");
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
            } else if (kind.equals("allergies")) {
                Validator.checkAllergies(value);
            } else if (kind.equals("doctor")) {
                Validator.checkDoctorName(value);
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
