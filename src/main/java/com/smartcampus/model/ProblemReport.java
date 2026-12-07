package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * A support ticket raised by a student.
 * Reports are always created by the signed-in student and can only be
 * answered or re-statused by staff, so the student cannot resolve their own
 * issue without an official response.
 */
public record ProblemReport(
        int id,
        int studentId,
        String studentName,
        String matricNo,
        ReportCategory category,
        String subject,
        String description,
        ReportStatus status,
        String adminResponse,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    /** Short reference shown to students and staff, for example {@code RPT-0007}. */
    public String reference() {
        return String.format("RPT-%04d", id);
    }

    /** Returns true when staff have written a response. */
    public boolean hasResponse() {
        return adminResponse != null && !adminResponse.isBlank();
    }
}
