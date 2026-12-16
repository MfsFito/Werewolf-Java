package util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtil {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int HASH_LENGTH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    public static byte[] generateSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        return salt;
    }

    public static byte[] hashPassword(char[] password, byte[] salt) {
        validate(password, salt);
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, ITERATIONS, HASH_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM)
                    .generateSecret(keySpec)
                    .getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Required password hashing algorithm is unavailable.", e);
        } finally {
            keySpec.clearPassword();
        }
    }

    public static boolean verifyPassword(char[] password, byte[] storedHash, byte[] salt) {
        if (password == null || password.length == 0 || storedHash == null || salt == null
                || storedHash.length != HASH_LENGTH_BITS / 8
                || salt.length != SALT_LENGTH_BYTES) {
            return false;
        }
        byte[] candidateHash = hashPassword(password, salt);
        try {
            return MessageDigest.isEqual(candidateHash, storedHash);
        } finally {
            Arrays.fill(candidateHash, (byte) 0);
        }
    }

    private static void validate(char[] password, byte[] salt) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        if (salt == null || salt.length != SALT_LENGTH_BYTES) {
            throw new IllegalArgumentException("Password salt must contain 16 bytes.");
        }
    }
}
