package com.smartcampus.model;

/**
 * Categories used to route student problem reports to the right support area.
 * The label is shown in combo boxes and tables, while the constant name is
 * persisted in the database.
 */
public enum ReportCategory {

    ACADEMIC("Academic"),
    ATTENDANCE("Attendance"),
    FACE_ID("Face ID"),
    REGISTRATION("Course registration"),
    ACCOUNT("Account & login"),
    FACILITIES("Facilities & IT"),
    OTHER("Other");

    private final String label;

    ReportCategory(String label) {
        this.label = label;
    }

    /** Human-readable category name shown in the UI. */
    public String label() {
        return label;
    }

    /** Uses the friendly label when JavaFX renders the enum in a control. */
    @Override
    public String toString() {
        return label;
    }

    /** Maps a database value back to a category, defaulting to {@link #OTHER}. */
    public static ReportCategory fromDatabase(String value) {
        if (value != null) {
            for (ReportCategory category : values()) {
                if (category.name().equalsIgnoreCase(value)) {
                    return category;
                }
            }
        }
        return OTHER;
    }
}
