package com.smartcampus.util;

import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;

/**
 * Holds the authenticated user for the current application session.
 */
public final class Session {

    private static Student student;
    private static Admin admin;

    /** Utility class: prevent instantiation. */
    private Session() {
    }

    /** Starts a student session. */
    public static void login(Student value) {
        student = value;
        admin = null;
    }

    /** Starts a staff session. */
    public static void login(Admin value) {
        admin = value;
        student = null;
    }

    /** Clears both user references. */
    public static void clear() {
        student = null;
        admin = null;
    }

    /** Returns the signed-in student, or null for a staff session. */
    public static Student student() {
        if (student == null) {
            throw new IllegalStateException("No student is signed in.");
        }
        return student;
    }

    /** Returns the signed-in admin, or null for a student session. */
    public static Admin admin() {
        if (admin == null) {
            throw new IllegalStateException("No administrator is signed in.");
        }
        return admin;
    }

    /** True when a student is signed in. */
    public static boolean isStudent() {
        return student != null;
    }

    /** True when a staff member is signed in. */
    public static boolean isAdmin() {
        return admin != null;
    }

    /** Replaces the cached student after a profile update. */
    public static void refreshStudent(Student value) {
        if (student != null && value != null) {
            student = value;
        }
    }
}
