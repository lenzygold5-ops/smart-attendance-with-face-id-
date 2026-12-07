package com.smartcampus.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for BCrypt password hashing and verification.
 * Ensures salts are unique and malformed hashes fail safely.
 */
class PasswordUtilTest {

    @Test
    void hashesAreSaltedAndVerifiable() {
        String password = "student123";
        String first = PasswordUtil.hash(password);
        String second = PasswordUtil.hash(password);

        assertNotEquals(password, first);
        assertNotEquals(first, second, "BCrypt should use a fresh salt for every hash.");
        assertTrue(first.startsWith("$2a$12$"));
        assertTrue(PasswordUtil.verify(password, first));
        assertTrue(PasswordUtil.verify(password, second));
    }

    @Test
    void wrongPasswordsAndMalformedHashesAreRejected() {
        String hash = PasswordUtil.hash("student123");
        assertFalse(PasswordUtil.verify("Student123", hash));
        assertFalse(PasswordUtil.verify("", hash));
        assertFalse(PasswordUtil.verify("student123", null));
        assertFalse(PasswordUtil.verify("student123", ""));
        assertFalse(PasswordUtil.verify("student123", "not-a-bcrypt-hash"));
    }

    @Test
    void emptyAndOverlongPasswordsCannotBeHashed() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash("   "));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash("x".repeat(73)));
    }
}
