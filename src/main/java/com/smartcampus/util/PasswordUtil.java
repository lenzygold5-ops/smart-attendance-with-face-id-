package com.smartcampus.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * BCrypt password hashing. Plain-text passwords are never stored.
 */
public final class PasswordUtil {

    private static final int WORK_FACTOR = 12;

    /** Utility class: prevent instantiation. */
    private PasswordUtil() {
    }

    /** Hashes a plaintext password with BCrypt (cost 12). */
    public static String hash(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Password must be 72 characters or fewer.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(WORK_FACTOR));
    }

    /** Verifies a password against a BCrypt hash, returning false when invalid. */
    public static boolean verify(String password, String hash) {
        if (password == null || hash == null || hash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
