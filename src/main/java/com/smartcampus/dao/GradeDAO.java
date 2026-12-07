package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.AdminGradeRow;
import com.smartcampus.model.GradeRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access for grade records.
 * Backs student results/GPA calculations and the joined admin grade listing.
 */
public class GradeDAO {

    private static final String STUDENT_GRADE_SELECT =
            "SELECT g.id, g.score, g.grade, g.grade_point, c.id AS course_id, c.course_code, "
                    + "c.course_title, c.credit_unit, c.department, c.level, c.semester, c.academic_session "
                    + "FROM grades g JOIN courses c ON c.id = g.course_id ";

    /** Inserts or updates a student's grade for a course. */
    public void save(int studentId, int courseId, double score, String grade, int gradePoint)
            throws SQLException {
        String sql = "INSERT INTO grades (student_id, course_id, score, grade, grade_point) "
                + "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE score = VALUES(score), "
                + "grade = VALUES(grade), grade_point = VALUES(grade_point), recorded_at = CURRENT_TIMESTAMP";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            statement.setDouble(3, score);
            statement.setString(4, grade);
            statement.setInt(5, gradePoint);
            statement.executeUpdate();
        }
    }

    /** Lists a student's grades in chronological order. */
    public List<GradeRecord> findByStudent(int studentId) throws SQLException {
        String sql = STUDENT_GRADE_SELECT
                + "WHERE g.student_id = ? ORDER BY c.academic_session, c.semester, c.course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<GradeRecord> grades = new ArrayList<>();
                while (rs.next()) {
                    grades.add(map(rs));
                }
                return grades;
            }
        }
    }

    /** Loads one student's grade for a specific course. */
    public Optional<GradeRecord> findByStudentAndCourse(int studentId, int courseId) throws SQLException {
        String sql = STUDENT_GRADE_SELECT + "WHERE g.student_id = ? AND g.course_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Checks whether a grade already exists for the student/course pair. */
    public boolean exists(int studentId, int courseId) throws SQLException {
        String sql = "SELECT 1 FROM grades WHERE student_id = ? AND course_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Loads the joined admin grade book, optionally filtered by student or course. */
    public List<AdminGradeRow> findAll(String search) throws SQLException {
        boolean filtered = search != null && !search.isBlank();
        String sql = "SELECT g.id AS grade_id, g.student_id, s.fullname, s.matric_no, s.department, "
                + "c.course_code, c.course_title, c.credit_unit, c.semester, c.academic_session, "
                + "g.score, g.grade, g.grade_point "
                + "FROM grades g JOIN students s ON s.id = g.student_id "
                + "JOIN courses c ON c.id = g.course_id "
                + (filtered ? "WHERE s.fullname LIKE ? OR s.matric_no LIKE ? OR c.course_code LIKE ? " : "")
                + "ORDER BY s.fullname, c.course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filtered) {
                String like = "%" + search.trim() + "%";
                statement.setString(1, like);
                statement.setString(2, like);
                statement.setString(3, like);
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<AdminGradeRow> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(new AdminGradeRow(
                            rs.getInt("grade_id"),
                            rs.getInt("student_id"),
                            rs.getString("fullname"),
                            rs.getString("matric_no"),
                            rs.getString("department"),
                            rs.getString("course_code"),
                            rs.getString("course_title"),
                            rs.getInt("credit_unit"),
                            rs.getString("semester"),
                            rs.getString("academic_session"),
                            rs.getDouble("score"),
                            rs.getString("grade"),
                            rs.getInt("grade_point")
                    ));
                }
                return rows;
            }
        }
    }

    /** Counts all grade records. */
    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM grades")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Computes the average GPA across all students for the dashboard KPI. */
    public double averageGpa() throws SQLException {
        String sql = "SELECT COALESCE(AVG(gpa), 0) FROM ("
                + "SELECT SUM(g.grade_point * c.credit_unit) / NULLIF(SUM(c.credit_unit), 0) AS gpa "
                + "FROM grades g JOIN courses c ON c.id = g.course_id GROUP BY g.student_id) AS student_gpas";
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    /** Deletes a grade record by id. */
    public void delete(int gradeId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM grades WHERE id = ?")) {
            statement.setInt(1, gradeId);
            statement.executeUpdate();
        }
    }

    /** Updates the score/grade of an existing grade record. */
    public void update(int gradeId, double score, String grade, int gradePoint) throws SQLException {
        String sql = "UPDATE grades SET score = ?, grade = ?, grade_point = ?, "
                + "recorded_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDouble(1, score);
            statement.setString(2, grade);
            statement.setInt(3, gradePoint);
            statement.setInt(4, gradeId);
            statement.executeUpdate();
        }
    }

    /** Maps the current result-set row to a {@link GradeRecord}. */
    private GradeRecord map(ResultSet rs) throws SQLException {
        return new GradeRecord(
                rs.getInt("id"),
                rs.getInt("course_id"),
                rs.getString("course_code"),
                rs.getString("course_title"),
                rs.getInt("credit_unit"),
                rs.getString("department"),
                rs.getInt("level"),
                rs.getString("semester"),
                rs.getString("academic_session"),
                rs.getDouble("score"),
                rs.getString("grade"),
                rs.getInt("grade_point")
        );
    }
}
