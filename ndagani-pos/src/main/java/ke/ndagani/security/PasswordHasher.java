package ke.ndagani.security;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Salted password hashing with PBKDF2 (HMAC-SHA256).
 * Stored format: {@code iterations:salt(Base64):hash(Base64)} - the salt is random per password.
 */
public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int MIN_VERIFY_ITERATIONS = 10_000;
    private static final int MAX_VERIFY_ITERATIONS = 1_000_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    /** A valid hash nobody knows the password for; used to keep timing equal when a username does not exist. */
    public static final String DUMMY_HASH = hash("dummy-password-for-timing".toCharArray());

    private PasswordHasher() { }

    /**
     * Hashes a password with a fresh random salt.
     *
     * @param password the plain password (the array is not modified; callers should wipe it)
     * @return the value to store in users.password_hash
     */
    public static String hash(char[] password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS);
        return ITERATIONS + ":" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(key);
    }

    /**
     * Checks a password against a stored hash without ever comparing plain text.
     *
     * @param password the password typed by the user
     * @param stored   the stored value produced by {@link #hash(char[])}
     * @return true if the password matches
     */
    public static boolean verify(char[] password, String stored) {
        if (password == null || stored == null) {
            return false;
        }
        try {
            String[] parts = stored.split(":");
            if (parts.length != 3) {
                return false;
            }
            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expected = Base64.getDecoder().decode(parts[2]);
            if (iterations < MIN_VERIFY_ITERATIONS || iterations > MAX_VERIFY_ITERATIONS
                    || salt.length != SALT_BYTES || expected.length != KEY_BITS / 8) {
                return false;
            }
            byte[] actual = derive(password, salt, iterations);
            return MessageDigest.isEqual(expected, actual); // constant-time comparison
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Prints a hash for each argument - handy for adding users to schema.sql. */
    public static void main(String[] args) {
        for (String pw : args) {
            char[] chars = pw.toCharArray();
            System.out.println(hash(chars));
            Arrays.fill(chars, '\0');
        }
    }
}
