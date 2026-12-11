package pharmacy.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hashes and checks passwords. Passwords are never saved as plain text.
 *
 * New hashes use PBKDF2 with a random salt, saved as
 *     pbkdf2$iterations$salt$hash
 * The random salt means two staff with the same password get different hashes,
 * and the many iterations make guessing passwords slow.
 *
 * Old hashes (plain SHA-256, 64 characters) are still accepted so existing
 * accounts can log in; AuthService replaces them with a new hash at login.
 */
public class PasswordUtil {

    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 65536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
    }

    public static boolean verify(String password, String savedHash) {
        if (password == null || savedHash == null) {
            return false;
        }
        if (isLegacy(savedHash)) {
            return MessageDigest.isEqual(
                    sha256Hex(password).getBytes(StandardCharsets.US_ASCII),
                    savedHash.toLowerCase().getBytes(StandardCharsets.US_ASCII));
        }
        String[] parts = savedHash.split("\\$");
        if (parts.length != 4 || !parts[0].equals(PREFIX)) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(password, salt, iterations);
            return MessageDigest.isEqual(expected, actual);   // compares in constant time
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True for an old unsalted SHA-256 hash that should be replaced. */
    public static boolean isLegacy(String savedHash) {
        return savedHash != null && savedHash.matches("[0-9a-fA-F]{64}");
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new RuntimeException("PBKDF2 is not available: " + e.getMessage());
        }
    }

    private static String sha256Hex(String password) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 not found");
        }
    }
}
