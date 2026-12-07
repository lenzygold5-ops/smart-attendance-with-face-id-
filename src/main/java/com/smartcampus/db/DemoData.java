package com.smartcampus.db;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.NotificationDAO;
import com.smartcampus.dao.ProblemReportDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.Course;
import com.smartcampus.model.NotificationType;
import com.smartcampus.model.ReportCategory;
import com.smartcampus.model.Student;
import com.smartcampus.service.GpaService;
import com.smartcampus.util.AppConfig;
import com.smartcampus.util.PasswordUtil;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Creates the demo accounts and sample academic data on a fresh database.
 * Real usage simply starts with the generated administrator account.
 */
public final class DemoData {

    /** Utility class: prevent instantiation. */
    private DemoData() {
    }

    /** Seeds the admin, courses, demo student and sample records on first run. */
    public static void seedIfNeeded() throws SQLException {
        AdminDAO adminDAO = new AdminDAO();
        if (adminDAO.count() == 0) {
            adminDAO.create("admin", "Dr. Samuel Okafor", "admin@campus.edu",
                    PasswordUtil.hash("admin123"), com.smartcampus.model.AdminRole.SUPER_ADMIN);
        } else {
            adminDAO.promoteToSuperAdmin("admin");
        }

        CourseDAO courseDAO = new CourseDAO();
        if (courseDAO.count() == 0) {
            seedCourses(courseDAO);
        }

        if (!AppConfig.getBoolean("demo.enabled", true)) {
            return;
        }

        StudentDAO studentDAO = new StudentDAO();
        Optional<Student> existingDemo = studentDAO.findByIdentifier("student@campus.edu");
        if (existingDemo.isPresent()) {
            seedProblemReportsIfNeeded(existingDemo.get().id());
            return;
        }

        int studentId = studentDAO.create(
                "CSC/2024/001",
                "Amina Bello",
                "student@campus.edu",
                PasswordUtil.hash("student123"),
                "Computer Science",
                200
        );
        Student student = studentDAO.findById(studentId).orElseThrow();

        RegistrationDAO registrationDAO = new RegistrationDAO();
        for (String code : List.of("CSC201", "CSC202", "MTH201")) {
            courseDAO.findByCode(code).ifPresent(course -> {
                try {
                    registrationDAO.register(studentId, course.id());
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
            });
        }

        seedGrades(studentId, courseDAO);
        seedAttendance(studentId, courseDAO);
        seedNotifications(studentId);
        seedProblemReportsIfNeeded(studentId);
    }

    /** Inserts the sample course catalogue. */
    private static void seedCourses(CourseDAO dao) throws SQLException {
        List<Course> courses = List.of(
                new Course(0, "CSC101", "Introduction to Computer Science", 3, "Computer Science", 100, "First", "2024/2025"),
                new Course(0, "CSC102", "Introduction to Programming", 3, "Computer Science", 100, "First", "2024/2025"),
                new Course(0, "MTH101", "Elementary Mathematics I", 3, "Mathematics", 100, "First", "2024/2025"),
                new Course(0, "PHY101", "General Physics I", 2, "Physics", 100, "First", "2024/2025"),
                new Course(0, "GST101", "Communication in English", 2, "General Studies", 100, "First", "2024/2025"),
                new Course(0, "CSC103", "Computer Hardware Essentials", 3, "Computer Science", 100, "Second", "2024/2025"),
                new Course(0, "MTH102", "Elementary Mathematics II", 3, "Mathematics", 100, "Second", "2024/2025"),
                new Course(0, "STA101", "Introduction to Statistics", 3, "Statistics", 100, "Second", "2024/2025"),
                new Course(0, "GST102", "Nigerian Peoples and Culture", 2, "General Studies", 100, "Second", "2024/2025"),
                new Course(0, "CSC201", "Object-Oriented Programming", 3, "Computer Science", 200, "First", "2025/2026"),
                new Course(0, "CSC202", "Database Management Systems", 3, "Computer Science", 200, "First", "2025/2026"),
                new Course(0, "CSC203", "Data Structures and Algorithms", 3, "Computer Science", 200, "First", "2025/2026"),
                new Course(0, "CSC204", "Operating Systems", 3, "Computer Science", 200, "Second", "2025/2026"),
                new Course(0, "MTH201", "Linear Algebra", 2, "Mathematics", 200, "First", "2025/2026"),
                new Course(0, "ENT201", "Entrepreneurship and Innovation", 2, "General Studies", 200, "First", "2025/2026")
        );
        for (Course course : courses) {
            dao.create(course);
        }
    }

    /** Inserts sample grades and derives their letter grade/points. */
    private static void seedGrades(int studentId, CourseDAO courseDAO) throws SQLException {
        GradeDAO gradeDAO = new GradeDAO();
        record SeedGrade(String code, double score) {
        }
        List<SeedGrade> grades = List.of(
                new SeedGrade("CSC101", 82),
                new SeedGrade("CSC102", 67),
                new SeedGrade("MTH101", 76),
                new SeedGrade("PHY101", 55),
                new SeedGrade("GST101", 63),
                new SeedGrade("CSC103", 74),
                new SeedGrade("MTH102", 58),
                new SeedGrade("STA101", 68),
                new SeedGrade("GST102", 71)
        );
        for (SeedGrade seed : grades) {
            Optional<Course> course = courseDAO.findByCode(seed.code());
            if (course.isPresent()) {
                String grade = GpaService.gradeFor(seed.score());
                int point = GpaService.gradePointFor(seed.score());
                gradeDAO.save(studentId, course.get().id(), seed.score(), grade, point);
            }
        }
    }

    /** Inserts one month of sample attendance across three courses. */
    private static void seedAttendance(int studentId, CourseDAO courseDAO) throws SQLException {
        AttendanceDAO attendanceDAO = new AttendanceDAO();
        List<LocalDate> dates = lastWeekdays(10);
        seedAttendanceForCourse(attendanceDAO, studentId, courseDAO, "CSC201", dates,
                new AttendanceStatus[]{
                        AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT,
                        AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.PRESENT,
                        AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.ABSENT,
                        AttendanceStatus.PRESENT
                });
        seedAttendanceForCourse(attendanceDAO, studentId, courseDAO, "CSC202", dates,
                new AttendanceStatus[]{
                        AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.ABSENT,
                        AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.LATE,
                        AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.LATE,
                        AttendanceStatus.PRESENT
                });
        seedAttendanceForCourse(attendanceDAO, studentId, courseDAO, "MTH201", dates,
                new AttendanceStatus[]{
                        AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.ABSENT,
                        AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.ABSENT,
                        AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.PRESENT,
                        AttendanceStatus.ABSENT
                });
    }

    /** Writes the supplied statuses for one course over the given dates. */
    private static void seedAttendanceForCourse(AttendanceDAO dao, int studentId, CourseDAO courseDAO,
                                                String code, List<LocalDate> dates, AttendanceStatus[] statuses)
            throws SQLException {
        Optional<Course> course = courseDAO.findByCode(code);
        if (course.isEmpty()) {
            return;
        }
        for (int i = 0; i < dates.size() && i < statuses.length; i++) {
            String markedBy = statuses[i] == AttendanceStatus.ABSENT ? "Manual" : "Face ID";
            dao.mark(studentId, course.get().id(), dates.get(i), statuses[i], markedBy);
        }
    }

    /** Returns the last {@code count} weekdays, oldest first. */
    private static List<LocalDate> lastWeekdays(int count) {
        java.util.ArrayList<LocalDate> dates = new java.util.ArrayList<>();
        LocalDate cursor = LocalDate.now();
        while (dates.size() < count) {
            DayOfWeek day = cursor.getDayOfWeek();
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                dates.add(0, cursor);
            }
            cursor = cursor.minusDays(1);
        }
        return dates;
    }

    /** Inserts welcome and low-attendance sample notifications. */
    private static void seedNotifications(int studentId) throws SQLException {
        NotificationDAO dao = new NotificationDAO();
        dao.create(studentId, "Welcome to Smart Campus",
                "Your student portal is ready. Register your courses, track your GPA and use "
                        + "Face ID check-in for attendance.", NotificationType.SUCCESS);
        dao.create(studentId, "Low attendance in MTH201",
                "Your attendance in MTH201 is 50.0%, below the 75% requirement. "
                        + "Please attend the next class or speak with your adviser.",
                NotificationType.WARNING);
    }

    /** Seeds one open support report so the demo support inbox is never empty. */
    private static void seedProblemReportsIfNeeded(int studentId) throws SQLException {
        ProblemReportDAO dao = new ProblemReportDAO();
        if (dao.countForStudent(studentId) > 0) {
            return;
        }
        dao.create(studentId, ReportCategory.ATTENDANCE,
                "CSC202 attendance missing for two classes",
                "My attendance page shows only four of the last six CSC202 classes. I was in class "
                        + "on Monday and Tuesday but those days are not listed. Please check the kiosk "
                        + "records and update my attendance.");
    }
}
