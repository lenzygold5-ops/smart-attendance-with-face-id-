package com.smartcampus.model;

public enum AttendanceStatus {
    PRESENT("Present"),
    LATE("Late"),
    ABSENT("Absent");

    private final String label;

    AttendanceStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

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
