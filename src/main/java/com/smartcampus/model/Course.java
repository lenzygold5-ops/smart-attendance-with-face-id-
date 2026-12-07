package com.smartcampus.model;

/**
 * A course in the catalogue: code, title, credit units and offering details.
 * Display helpers format level and semester labels for the UI.
 */
public record Course(
        int id,
        String courseCode,
        String courseTitle,
        int creditUnit,
        String department,
        int level,
        String semester,
        String academicSession
) {
    /** Formats the numeric level (e.g. {@code 200 Level}). */
    public String levelLabel() {
        return level + " Level";
    }

    /** Formats session and semester for course cards. */
    public String semesterLabel() {
        return academicSession + " · " + semester + " Semester";
    }

    /** Compact label used in combo boxes and search results. */
    @Override
    public String toString() {
        return courseCode + " - " + courseTitle;
    }
}
