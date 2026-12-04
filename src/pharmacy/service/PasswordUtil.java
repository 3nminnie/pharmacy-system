package pharmacy.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


public class PasswordUtil {

    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes());

            String result = "";
            for (int i = 0; i < bytes.length; i++) {
                result = result + String.format("%02x", bytes[i]);
            }
            return result;
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not found");
        }
    }

    public static boolean verify(String password, String savedHash) {
        return hash(password).equals(savedHash);
    }
}
