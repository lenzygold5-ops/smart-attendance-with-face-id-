package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * Immutable student account.
 * Provides display helpers for names and initials used across the UI.
 */
public record Student(
        int id,
        String matricNo,
        String fullname,
        String email,
        String password,
        String department,
        int level,
        LocalDateTime createdAt
) {
    /** Returns the first word of the full name for greetings. */
    public String firstName() {
        String trimmed = fullname == null ? "" : fullname.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    /** Builds up to two uppercase initials for avatar placeholders. */
    public String initials() {
        String trimmed = fullname == null ? "" : fullname.trim();
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "?";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /** Formats the numeric level (e.g. {@code 200 Level}). */
    public String levelLabel() {
        return level + " Level";
    }

    /** Compact label used in tables and combo boxes. */
    @Override
    public String toString() {
        return fullname + " (" + matricNo + ")";
    }
}
