package pharmacy.model;

/** Cash payment: the customer hands over an amount and gets change. */
public class CashPayment extends Payment {

    private double tendered;

    public CashPayment(double tendered) {
        super("");
        this.tendered = tendered;
    }

    @Override
    public String getMethodCode() {
        return CASH;
    }

    @Override
    public String getMethodName() {
        return "Cash";
    }

    @Override
    public double getAmountPaid(double amountDue) {
        return tendered;
    }

    @Override
    public double getChange(double amountDue) {
        return Bill.round2(tendered - amountDue);
    }

    @Override
    public void validate(double amountDue) {
        if (tendered < amountDue - 0.0001) {
            throw new IllegalArgumentException("Cash received is less than the total (RM "
                    + String.format("%.2f", amountDue) + ").");
        }
    }
}
