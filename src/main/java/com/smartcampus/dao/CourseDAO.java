package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.Course;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CourseDAO {

    private static final String BASE_SELECT = "SELECT id, course_code, course_title, credit_unit, department, "
            + "level, semester, academic_session FROM courses ";

    public List<Course> findAll() throws SQLException {
        return query(BASE_SELECT + "ORDER BY level, course_code");
    }

    public List<Course> findAll(String search) throws SQLException {
        if (search == null || search.isBlank()) {
            return findAll();
        }
        String like = "%" + search.trim() + "%";
        String sql = BASE_SELECT + "WHERE course_code LIKE ? OR course_title LIKE ? "
                + "OR department LIKE ? ORDER BY level, course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, like);
            statement.setString(2, like);
            statement.setString(3, like);
            return mapAll(statement.executeQuery());
        }
    }

    public List<Course> findByLevel(int level) throws SQLException {
        String sql = BASE_SELECT + "WHERE level = ? ORDER BY course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, level);
            return mapAll(statement.executeQuery());
        }
    }

    public List<Course> findRegistered(int studentId) throws SQLException {
        String sql = "SELECT c.id, c.course_code, c.course_title, c.credit_unit, c.department, "
                + "c.level, c.semester, c.academic_session "
                + "FROM registrations r JOIN courses c ON c.id = r.course_id "
                + "WHERE r.student_id = ? ORDER BY c.course_code";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            return mapAll(statement.executeQuery());
        }
    }

    public Optional<Course> findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Course> findByCode(String code) throws SQLException {
        String sql = BASE_SELECT + "WHERE course_code = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM courses")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int create(Course course) throws SQLException {
        String sql = "INSERT INTO courses (course_code, course_title, credit_unit, department, level, "
                + "semester, academic_session) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, course, false);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("Course created but no ID returned.");
        }
    }

    public void update(Course course) throws SQLException {
        String sql = "UPDATE courses SET course_code = ?, course_title = ?, credit_unit = ?, department = ?, "
                + "level = ?, semester = ?, academic_session = ? WHERE id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, course, true);
            statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, Course course, boolean includeId) throws SQLException {
        statement.setString(1, course.courseCode());
        statement.setString(2, course.courseTitle());
        statement.setInt(3, course.creditUnit());
        statement.setString(4, course.department());
        statement.setInt(5, course.level());
        statement.setString(6, course.semester());
        statement.setString(7, course.academicSession());
        if (includeId) {
            statement.setInt(8, course.id());
        }
    }

    public void delete(int courseId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM courses WHERE id = ?")) {
            statement.setInt(1, courseId);
            statement.executeUpdate();
        }
    }

    public int countRegistrations() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM registrations")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private List<Course> query(String sql) throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            return mapAll(rs);
        }
    }

    private List<Course> mapAll(ResultSet rs) throws SQLException {
        List<Course> courses = new ArrayList<>();
        while (rs.next()) {
            courses.add(map(rs));
        }
        return courses;
    }

    private Course map(ResultSet rs) throws SQLException {
        return new Course(
                rs.getInt("id"),
                rs.getString("course_code"),
                rs.getString("course_title"),
                rs.getInt("credit_unit"),
                rs.getString("department"),
                rs.getInt("level"),
                rs.getString("semester"),
                rs.getString("academic_session")
        );
    }
}
