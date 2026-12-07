package com.smartcampus.service;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.NotificationDAO;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Notification;
import com.smartcampus.model.NotificationType;
import com.smartcampus.util.AppConfig;

import java.sql.SQLException;
import java.util.List;

/**
 * Notification business rules.
 * Reads recent notifications and raises low-attendance warnings without
 * duplicating one per course per day.
 */
public class NotificationService {

    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();

    /** Returns the most recent notifications for a student. */
    public List<Notification> recent(int studentId, int limit) throws SQLException {
        return notificationDAO.findForStudent(studentId, limit);
    }

    /** Counts unread notifications for the dashboard badge. */
    public int unreadCount(int studentId) throws SQLException {
        return notificationDAO.unreadCount(studentId);
    }

    /** Marks every notification for a student as read. */
    public void markAllRead(int studentId) throws SQLException {
        notificationDAO.markAllRead(studentId);
    }

    /**
     * Creates one warning per low-attendance course per day. Returns the number created.
     */
    public int checkAttendanceWarnings(int studentId) throws SQLException {
        int threshold = AppConfig.getInt("attendance.warning.threshold", 75);
        int created = 0;
        List<AttendanceSummary> summaries = attendanceDAO.summariesForStudent(studentId);
        for (AttendanceSummary summary : summaries) {
            if (!summary.isBelow(threshold) || summary.total() < 3) {
                continue;
            }
            String title = "Low attendance in " + summary.courseCode();
            if (notificationDAO.existsToday(studentId, title)) {
                continue;
            }
            String message = String.format(
                    "Your attendance in %s is %s (%d of %d classes), below the %d%% requirement. "
                            + "Attend the next class or speak with your course adviser.",
                    summary.courseCode(), summary.percentageLabel(), summary.attended(),
                    summary.total(), threshold);
            notificationDAO.create(studentId, title, message, NotificationType.WARNING);
            created++;
        }
        return created;
    }
}
