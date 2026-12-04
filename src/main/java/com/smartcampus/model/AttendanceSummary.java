package com.smartcampus.model;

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

    public double percentage() {
        if (total == 0) {
            return 0;
        }
        return Math.round((attended() * 10000.0) / total) / 100.0;
    }

    public String percentageLabel() {
        return String.format("%.1f%%", percentage());
    }

    public boolean isBelow(int threshold) {
        return total > 0 && percentage() < threshold;
    }
}
