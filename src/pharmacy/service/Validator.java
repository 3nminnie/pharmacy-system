package pharmacy.service;

import java.time.LocalDate;

public class Validator {

    public static void checkNotEmpty(String text, String fieldName) throws BusinessException {
        if (text == null || text.trim().equals("")) {
            throw new BusinessException(fieldName + " cannot be empty.");
        }
    }

    public static void checkPhone(String phone) throws BusinessException {
        checkNotEmpty(phone, "Phone");
        String text = phone.trim();
        if (!text.matches("\\+?[0-9][0-9\\- ]*")) {
            throw new BusinessException("Phone can only have numbers, spaces and '-' (and + at the start).");
        }
        int digits = text.replaceAll("[^0-9]", "").length();
        if (digits < 9 || digits > 13) {
            throw new BusinessException("Phone must have 9 to 13 digits, for example 012-3456789.");
        }
    }

    /** A person's name: letters only (any language), with spaces and . ' / - allowed. No numbers. */
    public static void checkPersonName(String name, String fieldName) throws BusinessException {
        checkNotEmpty(name, fieldName);
        String text = name.trim();
        if (text.length() < 2 || text.length() > 60) {
            throw new BusinessException(fieldName + " must be 2 to 60 characters.");
        }
        if (!text.matches("\\p{L}[\\p{L} .'/\\-]*")) {
            throw new BusinessException(fieldName + " can only have letters (no numbers or symbols).");
        }
    }

    /** Username: letters only, 4 to 20 characters. */
    public static void checkUsername(String username) throws BusinessException {
        checkNotEmpty(username, "Username");
        String text = username.trim();
        if (!text.matches("[A-Za-z]+")) {
            throw new BusinessException("Username can only have letters (no numbers, spaces or symbols).");
        }
        if (text.length() < 4 || text.length() > 20) {
            throw new BusinessException("Username must be 4 to 20 letters.");
        }
    }

    public static void checkPassword(String password) throws BusinessException {
        if (password == null || password.length() < 6) {
            throw new BusinessException("Password must be at least 6 characters.");
        }
        if (password.length() > 30) {
            throw new BusinessException("Password must be 30 characters or less.");
        }
        if (password.contains(" ")) {
            throw new BusinessException("Password cannot have spaces.");
        }
    }

    /** Email is optional: an empty text is accepted. */
    public static void checkEmail(String email) throws BusinessException {
        if (email == null || email.trim().equals("")) {
            return;
        }
        if (!email.trim().matches("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")) {
            throw new BusinessException("Please enter a valid email, for example name@mail.com.");
        }
    }

    /** Names of medicines and suppliers: letters and numbers are fine (Paracetamol 500mg), at least one letter. */
    public static void checkItemName(String name, String fieldName) throws BusinessException {
        checkNotEmpty(name, fieldName);
        String text = name.trim();
        if (text.length() < 2 || text.length() > 60) {
            throw new BusinessException(fieldName + " must be 2 to 60 characters.");
        }
        if (!text.matches("[\\p{L}0-9 .,'()/&\\-]+") || !text.matches(".*\\p{L}.*")) {
            throw new BusinessException(fieldName + " must have letters and no strange symbols.");
        }
    }

    /** Allergies are optional: names separated by commas, e.g. "Amoxicillin, Aspirin". */
    public static void checkAllergies(String allergies) throws BusinessException {
        if (allergies == null || allergies.trim().equals("")) {
            return;
        }
        String text = allergies.trim();
        if (text.length() > 200) {
            throw new BusinessException("Allergies must be 200 characters or less.");
        }
        if (!text.matches("[\\p{L}0-9 ,;.'()/\\-]+")) {
            throw new BusinessException("Allergies can only have names separated by commas, e.g. Amoxicillin, Aspirin.");
        }
    }

    /** Doctor's name is optional (empty = over-the-counter sale). If given it must look like a name. */
    public static void checkDoctorName(String name) throws BusinessException {
        if (name == null || name.trim().equals("")) {
            return;
        }
        String text = name.trim();
        if (text.length() < 3 || text.length() > 100) {
            throw new BusinessException("Doctor's name must be 3 to 100 characters.");
        }
        if (!text.matches("\\p{L}[\\p{L} .'/\\-]*")) {
            throw new BusinessException("Doctor's name can only have letters (for example Dr. Lim Wei Ming).");
        }
    }

    public static void checkPositive(double number, String fieldName) throws BusinessException {
        if (number <= 0) {
            throw new BusinessException(fieldName + " must be more than 0.");
        }
    }

    public static void checkNotNegative(int number, String fieldName) throws BusinessException {
        if (number < 0) {
            throw new BusinessException(fieldName + " cannot be negative.");
        }
    }

    public static void checkNotPast(LocalDate date, String fieldName) throws BusinessException {
        if (date == null) {
            throw new BusinessException(fieldName + " cannot be empty.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new BusinessException(fieldName + " cannot be in the past.");
        }
    }

    public static int toInt(String text, String fieldName) throws BusinessException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(fieldName + " must be a whole number.");
        }
    }

    public static double toDouble(String text, String fieldName) throws BusinessException {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(fieldName + " must be a number.");
        }
    }

    // Accepts 2026-02-08, 2026-2-8 or 2026/2/8 (month and day do not need a leading zero)
    public static LocalDate toDate(String text, String fieldName) throws BusinessException {
        if (text == null || text.trim().equals("")) {
            throw new BusinessException(fieldName + " cannot be empty.");
        }
        String[] parts = text.trim().split("[-/.]");
        if (parts.length != 3) {
            throw new BusinessException(fieldName + " must look like 2027-12-31.");
        }
        try {
            int year = Integer.parseInt(parts[0].trim());
            int month = Integer.parseInt(parts[1].trim());
            int day = Integer.parseInt(parts[2].trim());
            return LocalDate.of(year, month, day);
        } catch (Exception e) {
            throw new BusinessException(fieldName + " must be a real date like 2027-12-31.");
        }
    }
}
