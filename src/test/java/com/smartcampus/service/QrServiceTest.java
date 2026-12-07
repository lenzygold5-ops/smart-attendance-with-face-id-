package com.smartcampus.service;

import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.util.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for QR attendance passes.
 * Verifies token contents, PNG rendering, validation and tamper rejection.
 */
class QrServiceTest {

    private final Student student = new Student(42, "CSC/2024/042", "Test Student",
            "qr-test@campus.edu", "hash", "Computer Science", 200, LocalDateTime.now());
    private final Course course = new Course(7, "CSC201", "Object-Oriented Programming", 3,
            "Computer Science", 200, "First", "2025/2026");

    @Test
    void generatedPassesValidateAndContainTheRightIdentity() throws Exception {
        QrService.QrPass pass = QrService.generate(student, course);
        assertTrue(pass.token().startsWith("SCA1|42|7|" + LocalDate.now() + "|"));
        assertTrue(pass.png().length > 100);

        QrService.QrPayload payload = QrService.validate(pass.token());
        assertEquals(42, payload.studentId());
        assertEquals(7, payload.courseId());
        assertEquals(LocalDate.now(), payload.date());
    }

    @Test
    void everyPassUsesAFreshNonce() {
        QrService.QrPass first = QrService.generate(student, course);
        QrService.QrPass second = QrService.generate(student, course);
        assertNotEquals(first.token(), second.token());
    }

    @Test
    void tamperedSignaturesAreRejected() throws Exception {
        String token = QrService.generate(student, course).token();
        String tampered = token.substring(0, token.length() - 1)
                + (token.endsWith("0") ? "1" : "0");
        ValidationException error = assertThrows(ValidationException.class,
                () -> QrService.validate(tampered));
        assertTrue(error.getMessage().contains("signature"));
    }

    @Test
    void tamperedPayloadIsRejected() throws Exception {
        String token = QrService.generate(student, course).token();
        String tampered = token.replace("|42|", "|43|");
        assertThrows(ValidationException.class, () -> QrService.validate(tampered));
    }

    @Test
    void malformedPassesAreRejected() {
        assertThrows(ValidationException.class, () -> QrService.validate(null));
        assertThrows(ValidationException.class, () -> QrService.validate("  "));
        assertThrows(ValidationException.class, () -> QrService.validate("hello"));
        assertThrows(ValidationException.class, () -> QrService.validate("SCA2|1|2|2025-01-01|abc|def"));
        assertThrows(ValidationException.class, () -> QrService.validate("SCA1|1|2|2025-01-01|abc"));
    }
}
