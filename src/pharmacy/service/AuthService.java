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

        // Old accounts still have an unsalted hash: replace it now that we know the password
        if (PasswordUtil.isLegacy(pharmacist.getPasswordHash())) {
            String newHash = PasswordUtil.hash(password);
            try {
                pharmacistDAO.updatePassword(pharmacist.getId(), newHash);
                pharmacist.setPasswordHash(newHash);
            } catch (Exception e) {
                // not fatal: the user can still log in with the old hash
            }
        }

        currentUser = pharmacist;
        pharmacy.dao.ActivityLogDAO.log(pharmacist.getUsername(), "LOGIN", pharmacist.getUsername() + " logged in");
        return pharmacist;
    }

    /** Lets the logged-in user change their own password. The current password must be correct. */
    public void changePassword(String currentPassword, String newPassword, String confirmPassword)
            throws BusinessException {
        if (currentUser == null) {
            throw new BusinessException("Please log in first.");
        }
        if (!PasswordUtil.verify(currentPassword, currentUser.getPasswordHash())) {
            throw new BusinessException("The current password is wrong.");
        }
        Validator.checkPassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("The new passwords do not match.");
        }
        if (newPassword.equals(currentPassword)) {
            throw new BusinessException("The new password must be different from the current one.");
        }
        String newHash = PasswordUtil.hash(newPassword);
        try {
            pharmacistDAO.updatePassword(currentUser.getId(), newHash);
        } catch (Exception e) {
            throw new BusinessException("Could not change the password: " + pharmacy.dao.DBConnection.friendlyMessage(e));
        }
        currentUser.setPasswordHash(newHash);
        log("CHANGE PASSWORD", currentUser.getUsername() + " changed their password");
    }

    /** Stops the action unless an admin is logged in (checked here, not only by hiding the screen). */
    public static void requireAdmin() throws BusinessException {
        if (!isAdmin()) {
            throw new BusinessException("Only an admin can do this.");
        }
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
