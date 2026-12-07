package com.smartcampus.model;

/**
 * A student's grade in a course.
 * Carries the course snapshot needed for transcripts and GPA display.
 */
public record GradeRecord(
        int id,
        int courseId,
        String courseCode,
        String courseTitle,
        int creditUnit,
        String department,
        int level,
        String semester,
        String academicSession,
        double score,
        String grade,
        int gradePoint
) {
    /** Formats session and semester for the results table. */
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }

    /** Drops the decimal part when the score is a whole number. */
    public String scoreLabel() {
        if (score == Math.rint(score)) {
            return String.valueOf((int) score);
        }
        return String.format("%.1f", score);
    }
}
