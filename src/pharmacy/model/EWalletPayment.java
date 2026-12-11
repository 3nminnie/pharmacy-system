package pharmacy.model;

/** E-wallet payment (for example Touch 'n Go or GrabPay): needs the transaction reference. */
public class EWalletPayment extends Payment {

    public EWalletPayment(String transactionReference) {
        super(transactionReference);
    }

    @Override
    public String getMethodCode() {
        return EWALLET;
    }

    @Override
    public String getMethodName() {
        return "E-Wallet";
    }

    @Override
    public double getAmountPaid(double amountDue) {
        return amountDue;
    }

    @Override
    public void validate(double amountDue) {
        checkReference("Transaction reference");
    }
}
