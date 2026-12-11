package pharmacy.model;

/**
 * A payment for a bill. This is an abstract class: each way of paying
 * (cash, card, bank transfer, e-wallet) is a subclass that checks and
 * describes itself in its own way (polymorphism).
 */
public abstract class Payment {

    public static final String CASH = "CASH";
    public static final String CARD = "CARD";
    public static final String BANK = "BANK_TRANSFER";
    public static final String EWALLET = "EWALLET";

    // Reference number: card approval code, bank transfer reference, e-wallet reference
    private String reference;

    protected Payment(String reference) {
        this.reference = reference == null ? "" : reference.trim();
    }

    public String getReference() {
        return reference;
    }

    /** Code saved in the database, for example CASH. */
    public abstract String getMethodCode();

    /** Name shown to the user and printed on the receipt. */
    public abstract String getMethodName();

    /** How much the customer really handed over. */
    public abstract double getAmountPaid(double amountDue);

    /** Change to give back to the customer (only cash has change). */
    public double getChange(double amountDue) {
        return 0;
    }

    /** Throws IllegalArgumentException with a clear message when the payment is not acceptable. */
    public abstract void validate(double amountDue);

    /** Checks that a reference number looks reasonable (4 to 30 letters or digits). */
    protected void checkReference(String label) {
        if (!reference.matches("[A-Za-z0-9\\-]{4,30}")) {
            throw new IllegalArgumentException(label + " must be 4 to 30 letters or digits.");
        }
    }

    /** Creates the right subclass from the code saved in the database. */
    public static Payment create(String code, double amountPaid, String reference) {
        if (CARD.equals(code)) {
            return new CardPayment(reference);
        } else if (BANK.equals(code)) {
            return new BankTransferPayment(reference);
        } else if (EWALLET.equals(code)) {
            return new EWalletPayment(reference);
        }
        return new CashPayment(amountPaid);
    }

    public static String[] methodNames() {
        return new String[] {"Cash", "Card (Debit/Credit)", "Bank Transfer", "E-Wallet"};
    }
}
