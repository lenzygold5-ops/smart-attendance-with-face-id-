package com.smartcampus.model;

import java.time.LocalDate;

/**
 * Flattened attendance row for the admin report table.
 * Joins the attendance entry with student and course details in one record.
 */
public record AdminAttendanceRow(
        int attendanceId,
        int studentId,
        String studentName,
        String matricNo,
        String courseCode,
        String courseTitle,
        LocalDate date,
        AttendanceStatus status,
        String markedBy
) {
}
