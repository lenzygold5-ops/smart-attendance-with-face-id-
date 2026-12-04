package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class StudentDAO {

    public Optional<Student> findById(int id) throws SQLException {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Student> findByIdentifier(String identifier) throws SQLException {
        String sql = "SELECT * FROM students WHERE matric_no = ? OR email = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String value = identifier == null ? "" : identifier.trim();
            statement.setString(1, value);
            statement.setString(2, value);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Student> findAll(String search) throws SQLException {
        boolean filtered = search != null && !search.isBlank();
        String sql = filtered
                ? "SELECT * FROM students WHERE fullname LIKE ? OR matric_no LIKE ? OR email LIKE ? "
                + "OR department LIKE ? ORDER BY fullname"
                : "SELECT * FROM students ORDER BY fullname";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filtered) {
                String like = "%" + search.trim() + "%";
                for (int i = 1; i <= 4; i++) {
                    statement.setString(i, like);
                }
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<Student> students = new ArrayList<>();
                while (rs.next()) {
                    students.add(map(rs));
                }
                return students;
            }
        }
    }

    public int create(String matricNo, String fullname, String email, String passwordHash,
                      String department, int level) throws SQLException {
        String sql = "INSERT INTO students (matric_no, fullname, email, password, department, level) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, matricNo);
            statement.setString(2, fullname);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            statement.setString(5, department);
            statement.setInt(6, level);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The student was created but no ID was returned.");
        }
    }

    public boolean matricExists(String matricNo) throws SQLException {
        return exists("SELECT 1 FROM students WHERE matric_no = ?", matricNo);
    }

    public boolean emailExists(String email) throws SQLException {
        return exists("SELECT 1 FROM students WHERE email = ?", email);
    }

    private boolean exists(String sql, String value) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM students")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public Map<Integer, Integer> countByLevel() throws SQLException {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT level, COUNT(*) AS total FROM students GROUP BY level ORDER BY level")) {
            while (rs.next()) {
                counts.put(rs.getInt("level"), rs.getInt("total"));
            }
        }
        return counts;
    }

    public void updateProfile(int studentId, String fullname, String email, String department, int level)
            throws SQLException {
        String sql = "UPDATE students SET fullname = ?, email = ?, department = ?, level = ? WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullname);
            statement.setString(2, email);
            statement.setString(3, department);
            statement.setInt(4, level);
            statement.setInt(5, studentId);
            statement.executeUpdate();
        }
    }

    public void updatePassword(int studentId, String passwordHash) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE students SET password = ? WHERE id = ?")) {
            statement.setString(1, passwordHash);
            statement.setInt(2, studentId);
            statement.executeUpdate();
        }
    }

    public void delete(int studentId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM students WHERE id = ?")) {
            statement.setInt(1, studentId);
            statement.executeUpdate();
        }
    }

    private Student map(ResultSet rs) throws SQLException {
        LocalDateTime created = rs.getTimestamp("created_at") == null
                ? null : rs.getTimestamp("created_at").toLocalDateTime();
        return new Student(
                rs.getInt("id"),
                rs.getString("matric_no"),
                rs.getString("fullname"),
                rs.getString("email"),
                rs.getString("password"),
                rs.getString("department"),
                rs.getInt("level"),
                created
        );
    }
}
