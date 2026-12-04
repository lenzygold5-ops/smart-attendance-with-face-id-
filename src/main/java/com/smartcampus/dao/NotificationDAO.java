package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.Notification;
import com.smartcampus.model.NotificationType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public void create(int studentId, String title, String message, NotificationType type)
            throws SQLException {
        String sql = "INSERT INTO notifications (student_id, title, message, type) VALUES (?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setString(2, title);
            statement.setString(3, message);
            statement.setString(4, type.name());
            statement.executeUpdate();
        }
    }

    public List<Notification> findForStudent(int studentId, int limit) throws SQLException {
        String sql = "SELECT * FROM notifications WHERE student_id = ? ORDER BY created_at DESC LIMIT ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, Math.max(1, limit));
            try (ResultSet rs = statement.executeQuery()) {
                List<Notification> notifications = new ArrayList<>();
                while (rs.next()) {
                    notifications.add(map(rs));
                }
                return notifications;
            }
        }
    }

    public List<Notification> findUnread(int studentId) throws SQLException {
        String sql = "SELECT * FROM notifications WHERE student_id = ? AND is_read = 0 "
                + "ORDER BY created_at DESC";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Notification> notifications = new ArrayList<>();
                while (rs.next()) {
                    notifications.add(map(rs));
                }
                return notifications;
            }
        }
    }

    public int unreadCount(int studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE student_id = ? AND is_read = 0";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public void markAllRead(int studentId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = 1 WHERE student_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.executeUpdate();
        }
    }

    public boolean existsToday(int studentId, String title) throws SQLException {
        String sql = "SELECT 1 FROM notifications WHERE student_id = ? AND title = ? "
                + "AND created_at >= CURDATE() LIMIT 1";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setString(2, title);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Notification map(ResultSet rs) throws SQLException {
        return new Notification(
                rs.getInt("id"),
                rs.getInt("student_id"),
                rs.getString("title"),
                rs.getString("message"),
                NotificationType.fromDb(rs.getString("type")),
                rs.getBoolean("is_read"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
