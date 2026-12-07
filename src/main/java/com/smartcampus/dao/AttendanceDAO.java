package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.AdminAttendanceRow;
import com.smartcampus.model.AttendanceRecord;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.AttendanceSummary;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data access for attendance records.
 * Supports marking check-ins, listing history, computing per-course summaries
 * and loading the joined rows used by the admin attendance report.
 */
public class AttendanceDAO {

    /** Marks (or updates) a student's attendance for a course on a date. */
    public void mark(int studentId, int courseId, LocalDate date, AttendanceStatus status, String markedBy)
            throws SQLException {
        String sql = "INSERT INTO attendance (student_id, course_id, date, status, marked_by) "
                + "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE status = VALUES(status), "
                + "marked_by = VALUES(marked_by)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            statement.setDate(3, Date.valueOf(date));
            statement.setString(4, status.label());
            statement.setString(5, markedBy);
            statement.executeUpdate();
        }
    }

    /** Returns the recorded status for one student/course/date, if any. */
    public Optional<AttendanceStatus> findStatus(int studentId, int courseId, LocalDate date)
            throws SQLException {
        String sql = "SELECT status FROM attendance WHERE student_id = ? AND course_id = ? AND date = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            statement.setDate(3, Date.valueOf(date));
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(AttendanceStatus.fromDb(rs.getString("status"))) : Optional.empty();
            }
        }
    }

    /** Lists a student's attendance history, optionally filtered to one course. */
    public List<AttendanceRecord> findByStudent(int studentId, Integer courseId) throws SQLException {
        boolean byCourse = courseId != null && courseId > 0;
        String sql = "SELECT a.id, a.date, a.status, a.marked_by, c.id AS course_id, c.course_code, "
                + "c.course_title, c.semester, c.academic_session "
                + "FROM attendance a JOIN courses c ON c.id = a.course_id "
                + "WHERE a.student_id = ? "
                + (byCourse ? "AND a.course_id = ? " : "")
                + "ORDER BY a.date DESC, c.course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            if (byCourse) {
                statement.setInt(2, courseId);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<AttendanceRecord> records = new ArrayList<>();
                while (rs.next()) {
                    records.add(new AttendanceRecord(
                            rs.getInt("id"),
                            rs.getInt("course_id"),
                            rs.getString("course_code"),
                            rs.getString("course_title"),
                            rs.getString("semester"),
                            rs.getString("academic_session"),
                            rs.getDate("date").toLocalDate(),
                            AttendanceStatus.fromDb(rs.getString("status")),
                            rs.getString("marked_by")
                    ));
                }
                return records;
            }
        }
    }

    /** Computes per-course attendance totals for one student. */
    public List<AttendanceSummary> summariesForStudent(int studentId) throws SQLException {
        String sql = "SELECT c.id, c.course_code, c.course_title, COUNT(a.id) AS total, "
                + "COALESCE(SUM(a.status = 'Present'), 0) AS present, "
                + "COALESCE(SUM(a.status = 'Late'), 0) AS late, "
                + "COALESCE(SUM(a.status = 'Absent'), 0) AS absent "
                + "FROM registrations r "
                + "JOIN courses c ON c.id = r.course_id "
                + "LEFT JOIN attendance a ON a.student_id = r.student_id AND a.course_id = r.course_id "
                + "WHERE r.student_id = ? "
                + "GROUP BY c.id, c.course_code, c.course_title "
                + "ORDER BY c.course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<AttendanceSummary> summaries = new ArrayList<>();
                while (rs.next()) {
                    summaries.add(new AttendanceSummary(
                            rs.getInt("id"),
                            rs.getString("course_code"),
                            rs.getString("course_title"),
                            rs.getInt("total"),
                            rs.getInt("present"),
                            rs.getInt("late"),
                            rs.getInt("absent")
                    ));
                }
                return summaries;
            }
        }
    }

    /** Loads the joined admin report rows with optional course/date/search filters. */
    public List<AdminAttendanceRow> findAll(String courseCode, LocalDate date, String search)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT a.id, a.student_id, s.fullname, s.matric_no, a.date, a.status, a.marked_by, "
                        + "c.course_code, c.course_title "
                        + "FROM attendance a JOIN students s ON s.id = a.student_id "
                        + "JOIN courses c ON c.id = a.course_id WHERE 1 = 1 ");
        List<Object> parameters = new ArrayList<>();
        if (courseCode != null && !courseCode.isBlank()) {
            sql.append("AND c.course_code = ? ");
            parameters.add(courseCode);
        }
        if (date != null) {
            sql.append("AND a.date = ? ");
            parameters.add(Date.valueOf(date));
        }
        if (search != null && !search.isBlank()) {
            sql.append("AND (s.fullname LIKE ? OR s.matric_no LIKE ?) ");
            String like = "%" + search.trim() + "%";
            parameters.add(like);
            parameters.add(like);
        }
        sql.append("ORDER BY a.date DESC, c.course_code, s.fullname LIMIT 1000");
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<AdminAttendanceRow> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(new AdminAttendanceRow(
                            rs.getInt("id"),
                            rs.getInt("student_id"),
                            rs.getString("fullname"),
                            rs.getString("matric_no"),
                            rs.getString("course_code"),
                            rs.getString("course_title"),
                            rs.getDate("date").toLocalDate(),
                            AttendanceStatus.fromDb(rs.getString("status")),
                            rs.getString("marked_by")
                    ));
                }
                return rows;
            }
        }
    }

    /** Counts all attendance entries. */
    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM attendance")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Groups all attendance entries by status for dashboard charts. */
    public Map<AttendanceStatus, Integer> countByStatus() throws SQLException {
        Map<AttendanceStatus, Integer> counts = new EnumMap<>(AttendanceStatus.class);
        for (AttendanceStatus status : AttendanceStatus.values()) {
            counts.put(status, 0);
        }
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT status, COUNT(*) AS total FROM attendance GROUP BY status")) {
            while (rs.next()) {
                counts.put(AttendanceStatus.fromDb(rs.getString("status")), rs.getInt("total"));
            }
        }
        return counts;
    }

    /** Deletes a single attendance entry by id. */
    public void delete(int attendanceId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM attendance WHERE id = ?")) {
            statement.setInt(1, attendanceId);
            statement.executeUpdate();
        }
    }

    /** Counts attendance entries recorded today. */
    public int countToday() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM attendance WHERE date = CURDATE()")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Counts today's entries marked absent. */
    public int countAbsentToday() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT COUNT(*) FROM attendance WHERE date = CURDATE() AND status = 'Absent'")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
