package pharmacy.model;

/**
 * A staff member who can log in. The role is "ADMIN" or "PHARMACIST".
 * The password is never stored as plain text, only as a SHA-256 hash.
 */
public class Pharmacist extends Person {

    private String username;
    private String passwordHash;
    private String role;

    public Pharmacist(int id, String name, String phone,
                      String username, String passwordHash, String role) {
        super(id, name, phone);
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setRole(String role) {
        this.role = role;
    }

    @Override
    public String getRole() {
        return role;
    }
}
