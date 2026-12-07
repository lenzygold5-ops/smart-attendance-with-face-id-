package com.smartcampus.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.util.AppConfig;
import com.smartcampus.util.ValidationException;
import javafx.scene.image.Image;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Signed, single-day QR passes used as an attendance backup when Face ID is
 * unavailable. Handles pass generation plus HMAC token validation.
 */
public final class QrService {

    private static final String VERSION = "SCA1";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** A signed QR token plus its rendered PNG bytes. */
    public record QrPass(String token, byte[] png) {
    }

    /** Decoded token contents after signature verification. */
    public record QrPayload(int studentId, int courseId, LocalDate date, String token) {
    }

    /** Utility class: prevent instantiation. */
    private QrService() {
    }

    /** Generates today's signed pass and QR image for a student/course pair. */
    public static QrPass generate(Student student, Course course) {
        LocalDate date = LocalDate.now();
        String nonce = Integer.toHexString(RANDOM.nextInt(Integer.MAX_VALUE));
        String payload = String.join("|", VERSION, String.valueOf(student.id()),
                String.valueOf(course.id()), date.toString(), nonce);
        String token = payload + "|" + sign(payload);
        return new QrPass(token, renderPng(token));
    }

    /** Verifies the token signature/date and returns its payload. */
    public static QrPayload validate(String token) throws ValidationException {
        if (token == null || token.isBlank()) {
            throw new ValidationException("Paste a QR pass token to continue.");
        }
        String[] parts = token.trim().split("\\|");
        if (parts.length != 6 || !VERSION.equals(parts[0])) {
            throw new ValidationException("This is not a valid Smart Campus QR pass.");
        }
        String payload = String.join("|", parts[0], parts[1], parts[2], parts[3], parts[4]);
        if (!MessageDigest.isEqual(sign(payload).getBytes(StandardCharsets.UTF_8),
                parts[5].getBytes(StandardCharsets.UTF_8))) {
            throw new ValidationException("The QR pass signature is invalid.");
        }
        try {
            int studentId = Integer.parseInt(parts[1]);
            int courseId = Integer.parseInt(parts[2]);
            LocalDate date = LocalDate.parse(parts[3]);
            if (!date.equals(LocalDate.now())) {
                throw new ValidationException("This QR pass expired on " + date
                        + ". Ask the student to generate a new pass.");
            }
            return new QrPayload(studentId, courseId, date, token.trim());
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new ValidationException("This QR pass is malformed.");
        }
    }

    /** Converts PNG bytes into a JavaFX image. */
    public static Image toFxImage(byte[] png) {
        return new Image(new ByteArrayInputStream(png), 360, 360, true, true);
    }

    /** Renders a token as a QR code PNG using ZXing. */
    private static byte[] renderPng(String token) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(token, BarcodeFormat.QR_CODE, 420, 420, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Could not generate the QR pass.", e);
        }
    }

    /** Signs a payload with the app secret (HMAC) to prevent tampering. */
    private static String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            byte[] secret = AppConfig.get("qr.secret", "smart-campus-qr-secret")
                    .getBytes(StandardCharsets.UTF_8);
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                hex.append(String.format("%02x", digest[i]));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("QR signing is unavailable.", e);
        }
    }
}
