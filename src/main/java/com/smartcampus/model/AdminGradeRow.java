package com.smartcampus.model;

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
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }
}
