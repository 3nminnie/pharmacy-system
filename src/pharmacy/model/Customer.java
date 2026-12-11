package pharmacy.model;

public class Customer extends Person {

    // Things the customer is allergic to, separated by commas, e.g. "Penicillin, Aspirin"
    private String allergies;

    public Customer(int id, String name, String phone) {
        this(id, name, phone, "");
    }

    public Customer(int id, String name, String phone, String allergies) {
        super(id, name, phone);
        this.allergies = allergies == null ? "" : allergies.trim();
    }

    public String getAllergies() {
        return allergies;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies == null ? "" : allergies.trim();
    }

    public boolean hasAllergies() {
        return !allergies.isEmpty();
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }
}
