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

/**
 * Data access for in-app notifications.
 * Handles creation, recent/unread queries and marking notifications as read.
 */
public class NotificationDAO {

    /** Inserts a notification for a student. */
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

    /** Returns the newest notifications for a student, capped by {@code limit}. */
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

    /** Lists every unread notification for a student. */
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

    /** Counts a student's unread notifications for the badge. */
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

    /** Marks every notification for a student as read. */
    public void markAllRead(int studentId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = 1 WHERE student_id = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.executeUpdate();
        }
    }

    /** Returns true when a notification with this title was already sent today. */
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

    /** Maps the current result-set row to a {@link Notification}. */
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
