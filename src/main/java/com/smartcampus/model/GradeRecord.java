package com.smartcampus.model;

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
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }

    public String scoreLabel() {
        if (score == Math.rint(score)) {
            return String.valueOf((int) score);
        }
        return String.format("%.1f", score);
    }
}
