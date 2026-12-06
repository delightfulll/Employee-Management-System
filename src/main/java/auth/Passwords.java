package auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Password hashing utility (package-private so only the auth package can use it).
 *
 * Passwords are never stored in plain text. They are hashed with PBKDF2-HMAC-SHA256
 * using a unique random salt per account and a high iteration count to make
 * brute-force attacks expensive. Comparison is done in constant time.
 */
final class Passwords {
    // Length in bytes of the random salt and of the resulting hash
    static final int SALT_BYTES = 16;
    static final int HASH_BYTES = 32;
    // Number of PBKDF2 rounds; a high count deliberately slows down guessing attacks
    private static final int ITERATIONS = 600_000;
    // Cryptographically strong random generator used to create salts
    private static final SecureRandom RANDOM = new SecureRandom();

    // Private constructor: this is a static utility class and must not be instantiated
    private Passwords() { }

    /**
     * Generates a new random salt.
     *
     * @return a fresh array of SALT_BYTES random bytes
     */
    static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }

    /**
     * Derives a PBKDF2 hash from a password and salt.
     * The key specification is cleared afterwards so the password does not linger in memory.
     *
     * @param password the plain-text password characters
     * @param salt the per-account random salt
     * @return the derived hash of HASH_BYTES bytes
     */
    static byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, HASH_BYTES * Byte.SIZE);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            // Algorithm not available in this JVM: treat as an unrecoverable configuration problem
            throw new IllegalStateException("Password hashing is unavailable.", e);
        } finally {
            // Always clear the key specification so the password does not linger in memory
            spec.clearPassword();
        }
    }

    /**
     * Checks a password attempt against a stored hash.
     * MessageDigest.isEqual is used because it compares in constant time, which prevents
     * timing attacks that could reveal how much of the hash matched.
     *
     * @param password the password attempt
     * @param salt the salt stored for the account
     * @param expected the stored hash
     * @return true if the password produces the stored hash
     */
    static boolean matches(char[] password, byte[] salt, byte[] expected) {
        // Hash the attempt using the stored salt, then compare it with the stored hash
        byte[] actual = hash(password, salt);
        try {
            return MessageDigest.isEqual(expected, actual);
        } finally {
            // Wipe the temporary hash from memory
            Arrays.fill(actual, (byte) 0);
        }
    }
}
