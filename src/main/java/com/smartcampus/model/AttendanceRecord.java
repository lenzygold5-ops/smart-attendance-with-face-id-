package com.smartcampus.model;

import java.time.LocalDate;

public record AttendanceRecord(
        int id,
        int courseId,
        String courseCode,
        String courseTitle,
        String semester,
        String academicSession,
        LocalDate date,
        AttendanceStatus status,
        String markedBy
) {
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }
}
