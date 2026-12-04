package com.smartcampus.util;

import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;

/**
 * Holds the authenticated user for the current application session.
 */
public final class Session {

    private static Student student;
    private static Admin admin;

    private Session() {
    }

    public static void login(Student value) {
        student = value;
        admin = null;
    }

    public static void login(Admin value) {
        admin = value;
        student = null;
    }

    public static void clear() {
        student = null;
        admin = null;
    }

    public static Student student() {
        if (student == null) {
            throw new IllegalStateException("No student is signed in.");
        }
        return student;
    }

    public static Admin admin() {
        if (admin == null) {
            throw new IllegalStateException("No administrator is signed in.");
        }
        return admin;
    }

    public static boolean isStudent() {
        return student != null;
    }

    public static boolean isAdmin() {
        return admin != null;
    }

    public static void refreshStudent(Student value) {
        if (student != null && value != null) {
            student = value;
        }
    }
}
