package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * An in-app notification delivered to a student.
 * The {@code read} flag drives the unread badge in the dashboard.
 */
public record Notification(
        int id,
        int studentId,
        String title,
        String message,
        NotificationType type,
        boolean read,
        LocalDateTime createdAt
) {
}
