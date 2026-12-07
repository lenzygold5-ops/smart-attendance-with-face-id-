package com.smartcampus.service;

import com.smartcampus.dao.NotificationDAO;
import com.smartcampus.dao.ProblemReportDAO;
import com.smartcampus.model.NotificationType;
import com.smartcampus.model.ProblemReport;
import com.smartcampus.model.ReportCategory;
import com.smartcampus.model.ReportStatus;
import com.smartcampus.util.ValidationException;

import java.sql.SQLException;
import java.util.List;

/**
 * Business rules for student problem reports.
 * <p>
 * Students may submit a report and read their own history. Staff are the only
 * ones who can change the status or write a response. Every staff update also
 * creates an in-app notification so the student sees the answer immediately.
 */
public class ProblemReportService {

    private final ProblemReportDAO reportDAO = new ProblemReportDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** Validates and stores a new report, then confirms receipt to the student. */
    public ProblemReport submit(int studentId, ReportCategory category, String subject,
                                String description) throws SQLException, ValidationException {
        if (category == null) {
            throw new ValidationException("Choose the category that best matches your problem.");
        }
        String cleanSubject = subject == null ? "" : subject.trim();
        String cleanDescription = description == null ? "" : description.trim();
        if (cleanSubject.length() < 5) {
            throw new ValidationException("Give your report a short subject (at least 5 characters).");
        }
        if (cleanSubject.length() > 120) {
            throw new ValidationException("The subject must be 120 characters or fewer.");
        }
        if (cleanDescription.length() < 15) {
            throw new ValidationException("Describe the problem in at least 15 characters so we can help.");
        }
        if (cleanDescription.length() > 2000) {
            throw new ValidationException("Keep the description under 2000 characters.");
        }

        int reportId = reportDAO.create(studentId, category, cleanSubject, cleanDescription);
        ProblemReport report = reportDAO.findById(reportId)
                .orElseThrow(() -> new SQLException("The report was saved but could not be reloaded."));
        notificationDAO.create(studentId, "Report " + report.reference() + " received",
                "We received your report \"" + cleanSubject + "\". The support team will review it "
                        + "and reply here in your notifications.",
                NotificationType.INFO);
        return report;
    }

    /** Returns the signed-in student's reports, newest first. */
    public List<ProblemReport> forStudent(int studentId) throws SQLException {
        return reportDAO.findByStudent(studentId);
    }

    /** Returns the staff inbox, optionally filtered by text and status. */
    public List<ProblemReport> search(String query, ReportStatus status) throws SQLException {
        return reportDAO.findAll(query, status);
    }

    /** Counts reports that are not yet resolved. */
    public int openCount() throws SQLException {
        return reportDAO.countOpen();
    }

    /**
     * Applies a staff status change and response, then notifies the student.
     * A resolved report must include an explanation for the student.
     */
    public void respond(ProblemReport report, ReportStatus status, String response)
            throws SQLException, ValidationException {
        if (report == null) {
            throw new ValidationException("Choose a report first.");
        }
        if (status == null) {
            throw new ValidationException("Choose the new status.");
        }
        String cleanResponse = response == null ? "" : response.trim();
        if (status == ReportStatus.RESOLVED && cleanResponse.isEmpty()) {
            throw new ValidationException("Write a response before marking the report resolved.");
        }
        if (cleanResponse.length() > 2000) {
            throw new ValidationException("Keep the response under 2000 characters.");
        }

        reportDAO.updateStatus(report.id(), status, cleanResponse);
        String message = "Your report \"" + report.subject() + "\" is now "
                + status.label().toLowerCase() + ".";
        if (!cleanResponse.isEmpty()) {
            message += " Support response: " + cleanResponse;
        }
        notificationDAO.create(report.studentId(), "Update on " + report.reference(),
                message, status == ReportStatus.RESOLVED
                        ? NotificationType.SUCCESS : NotificationType.INFO);
    }
}
