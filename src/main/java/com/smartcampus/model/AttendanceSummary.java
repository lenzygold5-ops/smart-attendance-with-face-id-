package com.smartcampus.model;

/**
 * Per-course attendance totals.
 * Percentage helpers treat late arrivals as attended, matching campus policy.
 */
public record AttendanceSummary(
        int courseId,
        String courseCode,
        String courseTitle,
        int total,
        int present,
        int late,
        int absent
) {
    /** Late arrivals still count as attended, matching common campus policy. */
    public int attended() {
        return present + late;
    }

    /** Percentage attended (present + late) out of total classes. */
    public double percentage() {
        if (total == 0) {
            return 0;
        }
        return Math.round((attended() * 10000.0) / total) / 100.0;
    }

    /** Percentage formatted with one decimal place. */
    public String percentageLabel() {
        return String.format("%.1f%%", percentage());
    }

    /** True when attendance is strictly below the given threshold. */
    public boolean isBelow(int threshold) {
        return total > 0 && percentage() < threshold;
    }
}
