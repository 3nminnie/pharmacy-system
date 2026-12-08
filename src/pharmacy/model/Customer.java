package pharmacy.model;

public class Customer extends Person {

    public Customer(int id, String name, String phone) {
        super(id, name, phone);
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }
}
