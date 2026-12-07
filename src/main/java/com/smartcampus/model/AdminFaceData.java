package com.smartcampus.model;

/**
 * One stored face image belonging to a staff/admin account.
 * Multiple rows per admin make up their training sample set.
 */
public record AdminFaceData(int id, int adminId, String imagePath) {
}
