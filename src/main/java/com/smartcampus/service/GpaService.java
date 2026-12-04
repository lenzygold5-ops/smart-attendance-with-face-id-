package com.smartcampus.service;

import com.smartcampus.model.GradeRecord;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Nigerian 5-point grading scale.
 * A = 70-100 (5), B = 60-69 (4), C = 50-59 (3), D = 45-49 (2), E = 40-44 (1), F = below 40 (0).
 */
public final class GpaService {

    public record GpaResult(int units, double points, double gpa, String classification) {
        public String gpaLabel() {
            return String.format("%.2f", gpa);
        }

        public boolean hasGrades() {
            return units > 0;
        }
    }

    public record SemesterGpa(String label, double gpa, int units) {
    }

    private GpaService() {
    }

    public static String gradeFor(double score) {
        requireValidScore(score);
        if (score >= 70) {
            return "A";
        }
        if (score >= 60) {
            return "B";
        }
        if (score >= 50) {
            return "C";
        }
        if (score >= 45) {
            return "D";
        }
        if (score >= 40) {
            return "E";
        }
        return "F";
    }

    public static int gradePointFor(double score) {
        requireValidScore(score);
        if (score >= 70) {
            return 5;
        }
        if (score >= 60) {
            return 4;
        }
        if (score >= 50) {
            return 3;
        }
        if (score >= 45) {
            return 2;
        }
        if (score >= 40) {
            return 1;
        }
        return 0;
    }

    public static GpaResult calculate(List<GradeRecord> grades) {
        int units = 0;
        int points = 0;
        for (GradeRecord grade : grades) {
            units += grade.creditUnit();
            points += grade.creditUnit() * grade.gradePoint();
        }
        double gpa = units == 0 ? 0 : round(points / (double) units);
        return new GpaResult(units, points, gpa, classification(gpa, units));
    }

    public static GpaResult forSemester(List<GradeRecord> grades) {
        return calculate(grades);
    }

    public static List<SemesterGpa> trend(List<GradeRecord> grades) {
        Map<String, List<GradeRecord>> bySemester = new TreeMap<>();
        for (GradeRecord grade : grades) {
            bySemester.computeIfAbsent(grade.semesterLabel(), key -> new java.util.ArrayList<>()).add(grade);
        }
        Map<String, SemesterGpa> results = new LinkedHashMap<>();
        for (Map.Entry<String, List<GradeRecord>> entry : bySemester.entrySet()) {
            GpaResult result = calculate(entry.getValue());
            results.put(entry.getKey(), new SemesterGpa(entry.getKey(), result.gpa(), result.units()));
        }
        return List.copyOf(results.values());
    }

    public static String classification(double gpa, int units) {
        if (units == 0) {
            return "No results yet";
        }
        if (gpa >= 4.50) {
            return "First Class";
        }
        if (gpa >= 3.50) {
            return "Second Class Upper";
        }
        if (gpa >= 2.40) {
            return "Second Class Lower";
        }
        if (gpa >= 1.50) {
            return "Third Class";
        }
        return "Pass";
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static void requireValidScore(double score) {
        if (score < 0 || score > 100 || Double.isNaN(score)) {
            throw new IllegalArgumentException("Score must be between 0 and 100.");
        }
    }
}
