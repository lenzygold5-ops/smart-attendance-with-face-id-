package com.smartcampus.model;

/**
 * Distinguishes the two kinds of people who can enrol a face.
 */
public enum SubjectType {

    STUDENT("Student"),
    ADMIN("Staff");

    private final String label;

    SubjectType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
