package com.smartcampus.model;

/**
 * Severity/style of a notification, used to pick its colour and icon.
 */
public enum NotificationType {
    INFO,
    SUCCESS,
    WARNING;

    /** Parses a stored type name, defaulting to {@link #INFO} when unknown. */
    public static NotificationType fromDb(String value) {
        if (value == null) {
            return INFO;
        }
        return switch (value.trim().toUpperCase()) {
            case "WARNING" -> WARNING;
            case "SUCCESS" -> SUCCESS;
            default -> INFO;
        };
    }
}
