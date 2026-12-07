package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.FaceData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access for student face samples.
 * Stored paths are read back when the student recognizer is (re)trained.
 */
public class FaceDAO {

    /** Stores one captured student face image path. */
    public void add(int studentId, String imagePath) throws SQLException {
        String sql = "INSERT INTO face_data (student_id, image_path) VALUES (?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setString(2, imagePath);
            statement.executeUpdate();
        }
    }

    /** Lists the face samples enrolled by a student. */
    public List<FaceData> findByStudent(int studentId) throws SQLException {
        String sql = "SELECT * FROM face_data WHERE student_id = ? ORDER BY id";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<FaceData> images = new ArrayList<>();
                while (rs.next()) {
                    images.add(new FaceData(rs.getInt("id"), rs.getInt("student_id"),
                            rs.getString("image_path")));
                }
                return images;
            }
        }
    }

    /** Groups every image path by student id for recognizer training. */
    public Map<Integer, List<String>> allGroupedByStudent() throws SQLException {
        String sql = "SELECT student_id, image_path FROM face_data ORDER BY student_id, id";
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            Map<Integer, List<String>> grouped = new LinkedHashMap<>();
            while (rs.next()) {
                grouped.computeIfAbsent(rs.getInt("student_id"), key -> new ArrayList<>())
                        .add(rs.getString("image_path"));
            }
            return grouped;
        }
    }

    /** Counts the face samples enrolled by one student. */
    public int countByStudent(int studentId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM face_data WHERE student_id = ?")) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Counts all enrolled student face images. */
    public int countAll() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM face_data")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Lists every enrolled face sample. */
    public List<FaceData> findAll() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM face_data ORDER BY student_id, id")) {
            List<FaceData> images = new ArrayList<>();
            while (rs.next()) {
                images.add(new FaceData(rs.getInt("id"), rs.getInt("student_id"),
                        rs.getString("image_path")));
            }
            return images;
        }
    }

    /** Removes every stored face image belonging to a student. */
    public void deleteByStudent(int studentId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM face_data WHERE student_id = ?")) {
            statement.setInt(1, studentId);
            statement.executeUpdate();
        }
    }
}
