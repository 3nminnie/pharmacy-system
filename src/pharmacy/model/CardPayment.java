package pharmacy.model;

/** Debit or credit card payment: needs the approval code from the card machine. */
public class CardPayment extends Payment {

    public CardPayment(String approvalCode) {
        super(approvalCode);
    }

    @Override
    public String getMethodCode() {
        return CARD;
    }

    @Override
    public String getMethodName() {
        return "Card";
    }

    @Override
    public double getAmountPaid(double amountDue) {
        return amountDue;
    }

    @Override
    public void validate(double amountDue) {
        checkReference("Approval code");
    }
}
