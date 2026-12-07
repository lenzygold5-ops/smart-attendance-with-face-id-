package com.smartcampus.model;

/**
 * One stored face image belonging to a student.
 * The collection of a student's rows forms their recognizer training set.
 */
public record FaceData(int id, int studentId, String imagePath) {
}
