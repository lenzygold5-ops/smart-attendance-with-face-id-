package com.smartcampus.model;

import java.time.LocalDateTime;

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
