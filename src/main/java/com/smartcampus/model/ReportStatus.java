package com.smartcampus.model;

/**
 * Lifecycle of a student problem report.
 * New reports start as {@link #OPEN}; staff move them to in progress and
 * finally resolved once the student has been given an answer.
 */
public enum ReportStatus {

    OPEN("Open"),
    IN_PROGRESS("In progress"),
    RESOLVED("Resolved");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    /** Human-readable status name shown in the UI. */
    public String label() {
        return label;
    }

    /** Uses the friendly label when JavaFX renders the enum in a control. */
    @Override
    public String toString() {
        return label;
    }

    /** Maps a database value back to a status, defaulting to {@link #OPEN}. */
    public static ReportStatus fromDatabase(String value) {
        if (value != null) {
            for (ReportStatus status : values()) {
                if (status.name().equalsIgnoreCase(value)) {
                    return status;
                }
            }
        }
        return OPEN;
    }
}
