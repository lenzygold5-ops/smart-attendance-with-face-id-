package com.smartcampus.service;

import com.smartcampus.model.AttendanceSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for attendance maths.
 * Covers the late-counts-as-attended rule, threshold boundaries and
 * empty-course handling.
 */
class AttendanceServiceTest {

    @Test
    void lateArrivalsCountAsAttended() {
        AttendanceSummary summary = new AttendanceSummary(1, "CSC201", "OOP", 10, 5, 2, 3);
        assertEquals(7, summary.attended());
        assertEquals(70.0, summary.percentage(), 0.0001);
        assertEquals("70.0%", summary.percentageLabel());
        assertTrue(summary.isBelow(75));
    }

    @Test
    void thresholdIsStrictlyBelowSeventyFivePercent() {
        assertFalse(new AttendanceSummary(1, "CSC201", "OOP", 4, 3, 0, 1).isBelow(75));
        assertTrue(new AttendanceSummary(1, "CSC201", "OOP", 5, 2, 1, 2).isBelow(75));
    }

    @Test
    void emptyCourseIsNotTreatedAsLowAttendance() {
        AttendanceSummary summary = new AttendanceSummary(1, "CSC201", "OOP", 0, 0, 0, 0);
        assertEquals(0, summary.percentage());
        assertFalse(summary.isBelow(75));
    }

    @Test
    void overallAggregatesEveryCourse() {
        List<AttendanceSummary> summaries = List.of(
                new AttendanceSummary(1, "CSC201", "OOP", 12, 8, 2, 2),
                new AttendanceSummary(2, "MTH201", "Linear Algebra", 8, 4, 1, 3)
        );
        AttendanceService.Overall overall = AttendanceService.overall(summaries);
        assertEquals(20, overall.total());
        assertEquals(12, overall.present());
        assertEquals(3, overall.late());
        assertEquals(5, overall.absent());
        assertEquals(15, overall.attended());
        assertEquals(75.0, overall.percentage(), 0.0001);
        assertEquals("75.0%", overall.percentageLabel());
    }

    @Test
    void overallHandlesNoRecords() {
        AttendanceService.Overall overall = AttendanceService.overall(List.of());
        assertEquals(0, overall.total());
        assertEquals(0, overall.attended());
        assertEquals(0, overall.percentage());
    }

    @Test
    void percentagesAreRoundedToTwoDecimals() {
        AttendanceSummary summary = new AttendanceSummary(1, "CSC201", "OOP", 3, 2, 0, 1);
        assertEquals(66.67, summary.percentage(), 0.0001);
        assertEquals("66.7%", summary.percentageLabel());
    }
}
