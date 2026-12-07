package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * A student's registration in a course, including when they enrolled.
 */
public record Registration(
        int id,
        int studentId,
        int courseId,
        LocalDateTime registeredAt
) {
}
