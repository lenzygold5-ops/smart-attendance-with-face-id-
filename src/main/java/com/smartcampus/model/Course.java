package com.smartcampus.model;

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
    public String levelLabel() {
        return level + " Level";
    }

    public String semesterLabel() {
        return academicSession + " · " + semester + " Semester";
    }

    @Override
    public String toString() {
        return courseCode + " - " + courseTitle;
    }
}
