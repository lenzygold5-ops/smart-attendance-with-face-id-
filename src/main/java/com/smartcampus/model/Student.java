package com.smartcampus.model;

import java.time.LocalDateTime;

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
    public String firstName() {
        String trimmed = fullname == null ? "" : fullname.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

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

    public String levelLabel() {
        return level + " Level";
    }

    @Override
    public String toString() {
        return fullname + " (" + matricNo + ")";
    }
}
