package pharmacy.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A supplier. It keeps a list of the medicines it supplies (aggregation):
 * the medicines still exist even if the supplier is removed.
 */
public class Supplier {

    private int id;
    private String name;
    private String phone;
    private String email;
    private String address;
    private List<Medicine> medicines = new ArrayList<Medicine>();

    public Supplier(int id, String name, String phone, String email, String address) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.address = address;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<Medicine> getMedicines() {
        return medicines;
    }

    public void addMedicine(Medicine medicine) {
        medicines.add(medicine);
    }

    @Override
    public String toString() {
        return name;
    }
}
