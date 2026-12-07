package com.smartcampus.service;

import com.smartcampus.model.GradeRecord;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the five-point grading scale and GPA calculations.
 * Verifies grade boundaries, grade points and weighted averages.
 */
class GpaServiceTest {

    @Test
    void gradeBoundariesFollowTheFivePointScale() {
        assertEquals("A", GpaService.gradeFor(100));
        assertEquals("A", GpaService.gradeFor(70));
        assertEquals("B", GpaService.gradeFor(69.99));
        assertEquals("B", GpaService.gradeFor(60));
        assertEquals("C", GpaService.gradeFor(59.99));
        assertEquals("C", GpaService.gradeFor(50));
        assertEquals("D", GpaService.gradeFor(49.99));
        assertEquals("D", GpaService.gradeFor(45));
        assertEquals("E", GpaService.gradeFor(44.99));
        assertEquals("E", GpaService.gradeFor(40));
        assertEquals("F", GpaService.gradeFor(39.99));
        assertEquals("F", GpaService.gradeFor(0));
    }

    @Test
    void gradePointsMatchTheLetterGrades() {
        assertEquals(5, GpaService.gradePointFor(70));
        assertEquals(4, GpaService.gradePointFor(60));
        assertEquals(3, GpaService.gradePointFor(50));
        assertEquals(2, GpaService.gradePointFor(45));
        assertEquals(1, GpaService.gradePointFor(40));
        assertEquals(0, GpaService.gradePointFor(39));
    }

    @Test
    void invalidScoresAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> GpaService.gradeFor(-0.5));
        assertThrows(IllegalArgumentException.class, () -> GpaService.gradeFor(100.5));
        assertThrows(IllegalArgumentException.class, () -> GpaService.gradeFor(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> GpaService.gradePointFor(101));
    }

    @Test
    void cgpaIsWeightedByCreditUnits() {
        List<GradeRecord> grades = List.of(
                grade(1, 3, 82, "A", 5),
                grade(2, 2, 55, "C", 3)
        );
        GpaService.GpaResult result = GpaService.calculate(grades);
        assertEquals(5, result.units());
        assertEquals(21, result.points());
        assertEquals(4.2, result.gpa(), 0.0001);
        assertEquals("Second Class Upper", result.classification());
        assertTrue(result.hasGrades());
        assertEquals("4.20", result.gpaLabel());
    }

    @Test
    void classificationBoundariesAreInclusive() {
        assertEquals("First Class", GpaService.classification(4.50, 10));
        assertEquals("Second Class Upper", GpaService.classification(4.49, 10));
        assertEquals("Second Class Upper", GpaService.classification(3.50, 10));
        assertEquals("Second Class Lower", GpaService.classification(3.49, 10));
        assertEquals("Second Class Lower", GpaService.classification(2.40, 10));
        assertEquals("Third Class", GpaService.classification(2.39, 10));
        assertEquals("Third Class", GpaService.classification(1.50, 10));
        assertEquals("Pass", GpaService.classification(1.49, 10));
    }

    @Test
    void emptyResultsProduceAZeroGpaAndNoClassification() {
        GpaService.GpaResult result = GpaService.calculate(List.of());
        assertEquals(0, result.units());
        assertEquals(0, result.points());
        assertEquals(0, result.gpa());
        assertEquals("No results yet", result.classification());
        assertFalse(result.hasGrades());
    }

    @Test
    void semesterTrendIsChronological() {
        List<GradeRecord> grades = List.of(
                grade(1, "2025/2026", "Second", 3, 75, "A", 5),
                grade(2, "2024/2025", "First", 3, 62, "B", 4),
                grade(3, "2024/2025", "Second", 3, 52, "C", 3)
        );
        List<GpaService.SemesterGpa> trend = GpaService.trend(grades);
        assertEquals(3, trend.size());
        assertEquals("2024/2025 · First", trend.get(0).label());
        assertEquals("2024/2025 · Second", trend.get(1).label());
        assertEquals("2025/2026 · Second", trend.get(2).label());
    }

    private GradeRecord grade(int id, int units, double score, String letter, int points) {
        return grade(id, "2025/2026", "First", units, score, letter, points);
    }

    private GradeRecord grade(int id, String session, String semester, int units,
                              double score, String letter, int points) {
        return new GradeRecord(id, id, "CSC" + id, "Test Course " + id, units, "Computer Science",
                200, semester, session, score, letter, points);
    }
}
