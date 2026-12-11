package pharmacy.model;

/** Bank transfer payment (for example DuitNow or online banking): needs the transfer reference. */
public class BankTransferPayment extends Payment {

    public BankTransferPayment(String transferReference) {
        super(transferReference);
    }

    @Override
    public String getMethodCode() {
        return BANK;
    }

    @Override
    public String getMethodName() {
        return "Bank Transfer";
    }

    @Override
    public double getAmountPaid(double amountDue) {
        return amountDue;
    }

    @Override
    public void validate(double amountDue) {
        checkReference("Transfer reference");
    }
}
