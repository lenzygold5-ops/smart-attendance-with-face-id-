package com.smartcampus.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Reads {@code app.properties} once and exposes typed configuration helpers.
 */
public final class AppConfig {

    private static final Properties PROPERTIES = load();

    /** Utility class: prevent instantiation. */
    private AppConfig() {
    }

    /** Loads application.properties from the classpath, falling back to empty. */
    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/app.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            System.err.println("Could not read app.properties: " + e.getMessage());
        }
        return properties;
    }

    /** Reads a string setting, falling back to the supplied default. */
    public static String get(String key, String fallback) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = PROPERTIES.getProperty(key);
        }
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    /** Reads an integer setting, falling back when missing or malformed. */
    public static int getInt(String key, int fallback) {
        try {
            return Integer.parseInt(get(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Reads a decimal setting, falling back when missing or malformed. */
    public static double getDouble(String key, double fallback) {
        try {
            return Double.parseDouble(get(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Reads a boolean setting, falling back when missing or malformed. */
    public static boolean getBoolean(String key, boolean fallback) {
        String value = get(key, String.valueOf(fallback));
        return value.equalsIgnoreCase("true") || value.equalsIgnoreCase("yes") || value.equals("1");
    }

    /** Application display name. */
    public static String appName() {
        return get("app.name", "Smart Campus Assistant");
    }

    /** Institution name shown in reports and headers. */
    public static String institution() {
        return get("app.institution", "Smart Campus University");
    }

    /** Application version string. */
    public static String version() {
        return get("app.version", "1.0.0");
    }

    /** Base directory for writable app data. */
    public static Path dataDirectory() {
        return ensureDirectory(Path.of(get("app.data.dir", "data")));
    }

    /** Directory where enrolled face images are stored. */
    public static Path faceImagesDirectory() {
        return ensureDirectory(Path.of(get("face.images.dir", "data/faces")));
    }

    /** Path of the trained student recognizer model. */
    public static Path faceModelPath() {
        Path path = Path.of(get("face.model.path", "data/face_model.yml")).toAbsolutePath().normalize();
        ensureDirectory(path.getParent());
        return path;
    }

    /** Path of the trained staff/admin recognizer model. */
    public static Path adminFaceModelPath() {
        Path path = Path.of(get("face.admin.model.path", "data/face_model_admins.yml"))
                .toAbsolutePath().normalize();
        ensureDirectory(path.getParent());
        return path;
    }

    /** Directory where generated PDF reports are saved. */
    public static Path reportsDirectory() {
        return ensureDirectory(Path.of(get("app.reports.dir", "data/reports")));
    }

    /** Creates the directory if needed and returns it. */
    public static Path ensureDirectory(Path path) {
        Path absolute = path.toAbsolutePath().normalize();
        try {
            Files.createDirectories(absolute);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create directory " + absolute + ": " + e.getMessage(), e);
        }
        return absolute;
    }
}
