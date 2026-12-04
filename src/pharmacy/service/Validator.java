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
        if (!phone.trim().matches("[0-9+\\- ]{7,15}")) {
            throw new BusinessException("Please enter a valid phone number (7-15 digits).");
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
}
