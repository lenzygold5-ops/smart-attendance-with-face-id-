package com.smartcampus.model;

/**
 * Attendance outcome recorded for a class meeting.
 * The enum is persisted by name and rendered through {@link #label()}.
 */
public enum AttendanceStatus {
    PRESENT("Present"),
    LATE("Late"),
    ABSENT("Absent");

    private final String label;

    AttendanceStatus(String label) {
        this.label = label;
    }

    /** Human-readable status shown in tables and badges. */
    public String label() {
        return label;
    }

    /** Parses a stored status string, defaulting to {@link #ABSENT} when unknown. */
    public static AttendanceStatus fromDb(String value) {
        if (value == null) {
            return ABSENT;
        }
        return switch (value.trim().toLowerCase()) {
            case "present" -> PRESENT;
            case "late" -> LATE;
            default -> ABSENT;
        };
    }

    @Override
    public String toString() {
        return label;
    }
}
