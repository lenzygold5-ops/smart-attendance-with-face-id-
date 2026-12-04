package com.smartcampus.model;

import java.time.LocalDateTime;

public record Registration(
        int id,
        int studentId,
        int courseId,
        LocalDateTime registeredAt
) {
}
