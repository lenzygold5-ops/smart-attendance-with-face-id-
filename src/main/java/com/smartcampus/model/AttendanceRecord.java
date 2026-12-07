package com.smartcampus.model;

import java.time.LocalDate;

/**
 * One attendance entry for a student's course on a specific date.
 * Includes the course snapshot so history can be displayed without extra joins.
 */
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
    /** Formats session and semester for the attendance history table. */
    public String semesterLabel() {
        return academicSession + " · " + semester;
    }
}
