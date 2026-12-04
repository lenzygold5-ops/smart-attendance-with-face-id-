package com.smartcampus.service;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.util.ValidationException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class AttendanceService {

    public record Overall(int total, int present, int late, int absent, double percentage) {
        public String percentageLabel() {
            return String.format("%.1f%%", percentage);
        }

        public int attended() {
            return present + late;
        }
    }

    private final AttendanceDAO attendanceDAO;
    private final RegistrationDAO registrationDAO;

    public AttendanceService() {
        this.attendanceDAO = new AttendanceDAO();
        this.registrationDAO = new RegistrationDAO();
    }

    public static Overall overall(List<AttendanceSummary> summaries) {
        int total = 0;
        int present = 0;
        int late = 0;
        int absent = 0;
        for (AttendanceSummary summary : summaries) {
            total += summary.total();
            present += summary.present();
            late += summary.late();
            absent += summary.absent();
        }
        double percentage = total == 0 ? 0
                : Math.round(((present + late) * 10000.0) / total) / 100.0;
        return new Overall(total, present, late, absent, percentage);
    }

    /**
     * Records attendance for a registered student.
     *
     * @return {@code true} when the record was created or changed, {@code false} when the
     * same status was already recorded for that day.
     */
    public boolean mark(int studentId, int courseId, LocalDate date, AttendanceStatus status,
                        String source) throws SQLException, ValidationException {
        if (!registrationDAO.isRegistered(studentId, courseId)) {
            throw new ValidationException("The student is not registered for this course.");
        }
        if (date == null) {
            throw new ValidationException("Choose an attendance date.");
        }
        Optional<AttendanceStatus> existing = attendanceDAO.findStatus(studentId, courseId, date);
        if (existing.isPresent() && existing.get() == status) {
            return false;
        }
        attendanceDAO.mark(studentId, courseId, date, status, source == null ? "Manual" : source);
        return true;
    }

    public List<AttendanceSummary> summaries(int studentId) throws SQLException {
        return attendanceDAO.summariesForStudent(studentId);
    }
}
