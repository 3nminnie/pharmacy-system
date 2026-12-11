package pharmacy.service;

import pharmacy.dao.PharmacistDAO;
import pharmacy.model.Pharmacist;


public class AuthService {

    private PharmacistDAO pharmacistDAO;

    private static Pharmacist currentUser = null;

    public AuthService() {
        pharmacistDAO = new PharmacistDAO();
    }

    public Pharmacist login(String username, String password) throws BusinessException {
        Validator.checkNotEmpty(username, "Username");
        Validator.checkNotEmpty(password, "Password");

        Pharmacist pharmacist;
        try {
            pharmacist = pharmacistDAO.findByUsername(username.trim());
        } catch (Exception e) {
            throw new BusinessException(pharmacy.dao.DBConnection.friendlyMessage(e));
        }

        if (pharmacist == null) {
            throw new BusinessException("Invalid username or password.");
        }
        if (!PasswordUtil.verify(password, pharmacist.getPasswordHash())) {
            throw new BusinessException("Invalid username or password.");
        }

        currentUser = pharmacist;
        pharmacy.dao.ActivityLogDAO.log(pharmacist.getUsername(), "LOGIN", pharmacist.getUsername() + " logged in");
        return pharmacist;
    }

    public static void logout() {
        currentUser = null;
    }

    public static Pharmacist getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean isAdmin() {
        return currentUser != null && currentUser.getRole().equalsIgnoreCase("ADMIN");
    }

    /** Writes one line to the activity log with the name of the user who is logged in. */
    public static void log(String action, String details) {
        String user = currentUser == null ? "?" : currentUser.getUsername();
        pharmacy.dao.ActivityLogDAO.log(user, action, details);
    }
}
