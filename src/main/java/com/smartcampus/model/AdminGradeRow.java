package com.smartcampus.model;

/**
 * Flattened grade row for the admin grade book.
 * Combines a grade entry with the student and course information needed for display.
 */
public record AdminGradeRow(
        int gradeId,
        int studentId,
        String studentName,
        String matricNo,
        String department,
        String courseCode,
        String courseTitle,
        int creditUnit,
        String semester,
        String academicSession,
        double score,
        String grade,
        int gradePoint
) {
    /** Formats session and semester for the admin grade book. */
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }
}
