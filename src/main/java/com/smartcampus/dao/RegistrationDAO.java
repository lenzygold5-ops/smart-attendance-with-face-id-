package com.smartcampus.dao;

import com.smartcampus.db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Data access for course registrations.
 * A registration links a student to a course they are enrolled in.
 */
public class RegistrationDAO {

    /** Enrolls a student in a course. */
    public void register(int studentId, int courseId) throws SQLException {
        String sql = "INSERT INTO registrations (student_id, course_id) VALUES (?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            statement.executeUpdate();
        }
    }

    /** Removes a student's registration from a course. */
    public void drop(int studentId, int courseId) throws SQLException {
        String sql = "DELETE FROM registrations WHERE student_id = ? AND course_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            statement.executeUpdate();
        }
    }

    /** Checks whether a student is registered for a course. */
    public boolean isRegistered(int studentId, int courseId) throws SQLException {
        String sql = "SELECT 1 FROM registrations WHERE student_id = ? AND course_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, courseId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Sums the credit units of a student's registered courses. */
    public int registeredUnits(int studentId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(c.credit_unit), 0) FROM registrations r "
                + "JOIN courses c ON c.id = r.course_id WHERE r.student_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Counts the courses a student is registered in. */
    public int countForStudent(int studentId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM registrations WHERE student_id = ?")) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Counts all registrations across the institution. */
    public int countAll() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM registrations")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
