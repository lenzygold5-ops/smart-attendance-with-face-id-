package com.smartcampus.model;

public enum NotificationType {
    INFO,
    SUCCESS,
    WARNING;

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
