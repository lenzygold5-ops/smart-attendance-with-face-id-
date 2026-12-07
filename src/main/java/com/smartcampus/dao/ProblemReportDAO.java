package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.ProblemReport;
import com.smartcampus.model.ReportCategory;
import com.smartcampus.model.ReportStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access for student problem reports.
 * Joins the student record so both the student's own list and the staff inbox
 * can show names and matric numbers without extra queries.
 */
public class ProblemReportDAO {

    private static final String BASE_SELECT =
            "SELECT r.id, r.student_id, r.category, r.subject, r.description, r.status, "
                    + "r.admin_response, r.created_at, r.updated_at, s.fullname, s.matric_no "
                    + "FROM problem_reports r JOIN students s ON s.id = r.student_id ";

    /** Inserts a new open report and returns its generated id. */
    public int create(int studentId, ReportCategory category, String subject, String description)
            throws SQLException {
        String sql = "INSERT INTO problem_reports (student_id, category, subject, description) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql,
                     Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, studentId);
            statement.setString(2, category.name());
            statement.setString(3, subject);
            statement.setString(4, description);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    /** Returns one report by id, or empty when it no longer exists. */
    public Optional<ProblemReport> findById(int reportId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reportId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Lists a student's own reports, newest first. */
    public List<ProblemReport> findByStudent(int studentId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.student_id = ? ORDER BY r.created_at DESC, r.id DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<ProblemReport> reports = new ArrayList<>();
                while (rs.next()) {
                    reports.add(map(rs));
                }
                return reports;
            }
        }
    }

    /**
     * Lists every report for the staff inbox, optionally filtered by free text
     * and status. Open reports are listed before in-progress and resolved ones.
     */
    public List<ProblemReport> findAll(String search, ReportStatus status) throws SQLException {
        boolean filtered = search != null && !search.isBlank();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        if (filtered) {
            sql.append("AND (s.fullname LIKE ? OR s.matric_no LIKE ? OR r.subject LIKE ? ")
                    .append("OR r.description LIKE ?) ");
        }
        if (status != null) {
            sql.append("AND r.status = ? ");
        }
        sql.append("ORDER BY CASE r.status WHEN 'OPEN' THEN 0 WHEN 'IN_PROGRESS' THEN 1 ")
                .append("ELSE 2 END, r.created_at DESC, r.id DESC");

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int index = 1;
            if (filtered) {
                String like = "%" + search.trim() + "%";
                statement.setString(index++, like);
                statement.setString(index++, like);
                statement.setString(index++, like);
                statement.setString(index++, like);
            }
            if (status != null) {
                statement.setString(index, status.name());
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<ProblemReport> reports = new ArrayList<>();
                while (rs.next()) {
                    reports.add(map(rs));
                }
                return reports;
            }
        }
    }

    /** Updates the status and staff response for a report. */
    public void updateStatus(int reportId, ReportStatus status, String response) throws SQLException {
        String sql = "UPDATE problem_reports SET status = ?, admin_response = ? WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            if (response == null || response.isBlank()) {
                statement.setNull(2, java.sql.Types.VARCHAR);
            } else {
                statement.setString(2, response.trim());
            }
            statement.setInt(3, reportId);
            statement.executeUpdate();
        }
    }

    /** Counts reports that still need attention, for dashboard badges. */
    public int countOpen() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT COUNT(*) FROM problem_reports WHERE status <> 'RESOLVED'")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Counts a student's reports, used to seed demo data only once. */
    public int countForStudent(int studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM problem_reports WHERE student_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Maps the current joined row to a {@link ProblemReport}. */
    private ProblemReport map(ResultSet rs) throws SQLException {
        return new ProblemReport(
                rs.getInt("id"),
                rs.getInt("student_id"),
                rs.getString("fullname"),
                rs.getString("matric_no"),
                ReportCategory.fromDatabase(rs.getString("category")),
                rs.getString("subject"),
                rs.getString("description"),
                ReportStatus.fromDatabase(rs.getString("status")),
                rs.getString("admin_response"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
