package com.smartcampus.model;

import java.time.LocalDate;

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
