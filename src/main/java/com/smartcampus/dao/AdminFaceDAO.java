package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.AdminFaceData;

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
 * Data access for face images enrolled by staff/admin accounts.
 * The image paths returned here feed the staff LBPH recognizer during training.
 */
public class AdminFaceDAO {

    /** Stores one captured staff face image path. */
    public void add(int adminId, String imagePath) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO admin_face_data (admin_id, image_path) VALUES (?, ?)")) {
            statement.setInt(1, adminId);
            statement.setString(2, imagePath);
            statement.executeUpdate();
        }
    }

    /** Lists the enrolled face images for one admin. */
    public List<AdminFaceData> findByAdmin(int adminId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM admin_face_data WHERE admin_id = ? ORDER BY id")) {
            statement.setInt(1, adminId);
            try (ResultSet rs = statement.executeQuery()) {
                List<AdminFaceData> images = new ArrayList<>();
                while (rs.next()) {
                    images.add(new AdminFaceData(rs.getInt("id"), rs.getInt("admin_id"),
                            rs.getString("image_path")));
                }
                return images;
            }
        }
    }

    /** Groups every image path by admin id for recognizer training. */
    public Map<Integer, List<String>> allGroupedByAdmin() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT admin_id, image_path FROM admin_face_data ORDER BY admin_id, id")) {
            Map<Integer, List<String>> grouped = new LinkedHashMap<>();
            while (rs.next()) {
                grouped.computeIfAbsent(rs.getInt("admin_id"), key -> new ArrayList<>())
                        .add(rs.getString("image_path"));
            }
            return grouped;
        }
    }

    /** Counts the images enrolled by one admin. */
    public int countByAdmin(int adminId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM admin_face_data WHERE admin_id = ?")) {
            statement.setInt(1, adminId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Counts all enrolled staff face images. */
    public int countAll() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM admin_face_data")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Removes every stored face image belonging to an admin. */
    public void deleteByAdmin(int adminId) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM admin_face_data WHERE admin_id = ?")) {
            statement.setInt(1, adminId);
            statement.executeUpdate();
        }
    }
}
