package com.smartcampus.integration;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.ProblemReportDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.db.Database;
import com.smartcampus.model.Admin;
import com.smartcampus.model.AdminRole;
import com.smartcampus.model.AttendanceRecord;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Course;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.ProblemReport;
import com.smartcampus.model.ReportCategory;
import com.smartcampus.model.ReportStatus;
import com.smartcampus.model.Student;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.AuthService;
import com.smartcampus.service.GpaService;
import com.smartcampus.service.NotificationService;
import com.smartcampus.service.ProblemReportService;
import com.smartcampus.service.QrService;
import com.smartcampus.service.ReportService;
import com.smartcampus.util.PasswordUtil;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end smoke test against the local MySQL instance. The test is skipped
 * automatically when the database is not running, so unit-test builds still work
 * on machines without MySQL.
 */
class DatabaseSmokeTest {

    private static final AuthService authService = new AuthService();
    private static final StudentDAO studentDAO = new StudentDAO();
    private static final AdminDAO adminDAO = new AdminDAO();
    private static final CourseDAO courseDAO = new CourseDAO();
    private static final RegistrationDAO registrationDAO = new RegistrationDAO();
    private static final GradeDAO gradeDAO = new GradeDAO();
    private static final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private static final AttendanceService attendanceService = new AttendanceService();
    private static final NotificationService notificationService = new NotificationService();
    private static final ReportService reportService = new ReportService();
    private static final ProblemReportDAO problemReportDAO = new ProblemReportDAO();
    private static final ProblemReportService problemReportService = new ProblemReportService();

    @BeforeAll
    static void startDatabase() throws Exception {
        Assumptions.assumeTrue(databaseIsAvailable(),
                "MySQL is not running on 127.0.0.1:3307 - skipping database smoke tests.");
        Database.bootstrap();
    }

    @Test
    void demoAccountsAndCatalogueAreSeeded() throws Exception {
        assertEquals("admin", authService.loginAdmin("admin", "admin123").username());
        assertTrue(courseDAO.count() >= 15, "The demo catalogue should be seeded on first boot.");
        assertNotNull(studentDAO.findByIdentifier("student@campus.edu"),
                "The demo student is seeded on a fresh database.");
    }

    @Test
    void adminCanCreateAndLoginAsSubAdmin() throws Exception {
        String suffix = String.format("%06d", System.nanoTime() % 1_000_000);
        String username = "subadmin" + suffix;
        String email = "subadmin." + suffix + "@campus.edu";
        int createdId = -1;
        try {
            adminDAO.create(username, "Sub Admin " + suffix, email,
                    PasswordUtil.hash("subadmin123"), AdminRole.SUB_ADMIN);
            createdId = adminDAO.findAll().stream()
                    .filter(admin -> admin.username().equals(username))
                    .mapToInt(Admin::id)
                    .findFirst()
                    .orElse(-1);

            Admin subAdmin = authService.loginAdmin(username, "subadmin123");
            assertEquals(username, subAdmin.username());
            assertEquals(AdminRole.SUB_ADMIN, subAdmin.role());
        } finally {
            if (createdId > 0) {
                adminDAO.deleteById(createdId);
            }
        }
    }

    @Test
    void fullStudentLifecycleWorksEndToEnd() throws Exception {
        String suffix = String.format("%06d", System.nanoTime() % 1_000_000);
        String matric = "SMK/" + suffix;
        String email = "smoke." + suffix + "@campus.edu";
        String courseCode = "TST" + suffix;

        int studentId = -1;
        int courseId = -1;
        List<Path> reports = new ArrayList<>();
        try {
            Student student = authService.register("Smoke Test Student", matric, email,
                    "Computer Science", 200, "smoke123", "smoke123");
            studentId = student.id();

            assertEquals(studentId, authService.loginStudent(email, "smoke123").id());
            assertEquals(studentId, authService.loginStudent(matric, "smoke123").id());

            Course course = new Course(0, courseCode, "Integration Testing", 3,
                    "Computer Science", 200, "First", "2025/2026");
            courseId = courseDAO.create(course);
            course = courseDAO.findById(courseId).orElseThrow();
            assertEquals(courseCode, course.courseCode());
            assertEquals(3, course.creditUnit());

            registrationDAO.register(studentId, courseId);
            assertTrue(registrationDAO.isRegistered(studentId, courseId));
            assertEquals(1, registrationDAO.countForStudent(studentId));
            assertEquals(3, registrationDAO.registeredUnits(studentId));

            LocalDate today = LocalDate.now();
            assertTrue(attendanceService.mark(studentId, courseId, today,
                    AttendanceStatus.PRESENT, "Smoke Test"));
            assertFalse(attendanceService.mark(studentId, courseId, today,
                    AttendanceStatus.PRESENT, "Smoke Test"),
                    "Repeating the same status must be idempotent.");
            assertTrue(attendanceService.mark(studentId, courseId, today,
                    AttendanceStatus.LATE, "Smoke Test"),
                    "Changing the status for the same day must update the record.");

            assertTrue(attendanceService.mark(studentId, courseId, today.minusDays(1),
                    AttendanceStatus.ABSENT, "Smoke Test"));
            assertTrue(attendanceService.mark(studentId, courseId, today.minusDays(2),
                    AttendanceStatus.ABSENT, "Smoke Test"));

            List<AttendanceSummary> summaries = attendanceService.summaries(studentId);
            assertEquals(1, summaries.size());
            AttendanceSummary summary = summaries.get(0);
            assertEquals(3, summary.total());
            assertEquals(1, summary.attended());
            assertEquals(1, summary.late());
            assertEquals(2, summary.absent());
            assertEquals(33.33, summary.percentage(), 0.001);
            assertEquals(3, attendanceDAO.findAll(courseCode, null, matric).size());
            int statusTotal = attendanceDAO.countByStatus().values().stream()
                    .mapToInt(Integer::intValue).sum();
            assertEquals(attendanceDAO.count(), statusTotal,
                    "Status counts must reconcile with the total attendance row count.");
            assertTrue(attendanceDAO.countToday() >= 1);

            assertEquals(1, notificationService.checkAttendanceWarnings(studentId));
            assertEquals(0, notificationService.checkAttendanceWarnings(studentId),
                    "The same warning must not be created twice in one day.");
            assertTrue(notificationService.unreadCount(studentId) >= 1);
            notificationService.markAllRead(studentId);
            assertEquals(0, notificationService.unreadCount(studentId));

            QrService.QrPass pass = QrService.generate(student, course);
            QrService.QrPayload payload = QrService.validate(pass.token());
            assertEquals(studentId, payload.studentId());
            assertEquals(courseId, payload.courseId());
            assertEquals(today, payload.date());
            assertTrue(attendanceService.mark(payload.studentId(), payload.courseId(), payload.date(),
                    AttendanceStatus.PRESENT, "QR Backup"),
                    "QR check-in should upgrade the existing late record to present.");
            assertEquals(AttendanceStatus.PRESENT,
                    attendanceDAO.findStatus(studentId, courseId, today).orElseThrow());

            gradeDAO.save(studentId, courseId, 82, "A", 5);
            List<GradeRecord> grades = gradeDAO.findByStudent(studentId);
            assertEquals(1, grades.size());
            GradeRecord grade = gradeDAO.findByStudentAndCourse(studentId, courseId).orElseThrow();
            GpaService.GpaResult cgpa = GpaService.calculate(grades);
            assertEquals(3, cgpa.units());
            assertEquals(5.0, cgpa.gpa(), 0.0001);
            assertEquals("First Class", cgpa.classification());

            gradeDAO.update(grade.id(), 65, "B", 4);
            GradeRecord updated = gradeDAO.findByStudentAndCourse(studentId, courseId).orElseThrow();
            assertEquals(65.0, updated.score(), 0.0001);
            assertEquals("B", updated.grade());
            assertEquals(4, updated.gradePoint());
            assertTrue(gradeDAO.findAll(matric).size() >= 1);

            ProblemReport ticket = problemReportService.submit(studentId, ReportCategory.ACADEMIC,
                    "Missing result for " + courseCode,
                    "The result for this course is not visible on my grades page. Please check.");
            assertEquals(ReportStatus.OPEN, ticket.status());
            assertEquals(1, problemReportDAO.findByStudent(studentId).size());
            assertEquals(1, problemReportService.search(courseCode, ReportStatus.OPEN).size(),
                    "The staff inbox must filter reports by status.");
            problemReportService.respond(ticket, ReportStatus.RESOLVED,
                    "The result has been recorded and is now visible.");
            assertEquals(1, problemReportService.search(courseCode, ReportStatus.RESOLVED).size(),
                    "A resolved report must move out of the open filter.");
            ProblemReport answered = problemReportDAO.findByStudent(studentId).get(0);
            assertEquals(ReportStatus.RESOLVED, answered.status());
            assertEquals("The result has been recorded and is now visible.", answered.adminResponse());
            assertTrue(notificationService.unreadCount(studentId) >= 1,
                    "Submitting and answering a report must notify the student.");

            reports.add(reportService.transcript(student, gradeDAO.findByStudent(studentId)));
            reports.add(reportService.attendanceReport(student,
                    attendanceDAO.summariesForStudent(studentId),
                    attendanceDAO.findByStudent(studentId, null)));
            reports.add(reportService.studentSummary(student,
                    registrationDAO.countForStudent(studentId),
                    registrationDAO.registeredUnits(studentId),
                    gradeDAO.findByStudent(studentId),
                    attendanceDAO.summariesForStudent(studentId)));

            for (Path report : reports) {
                assertTrue(Files.size(report) > 1000, "PDF should contain real content.");
                byte[] header = new byte[4];
                try (var in = Files.newInputStream(report)) {
                    assertEquals(4, in.read(header));
                }
                assertEquals("%PDF", new String(header, java.nio.charset.StandardCharsets.US_ASCII));
            }

            studentDAO.delete(studentId);
            assertTrue(studentDAO.findById(studentId).isEmpty());
            assertTrue(attendanceDAO.findByStudent(studentId, null).isEmpty(),
                    "Deleting a student must cascade to attendance.");
            assertTrue(gradeDAO.findByStudent(studentId).isEmpty(),
                    "Deleting a student must cascade to grades.");
            assertTrue(problemReportDAO.findByStudent(studentId).isEmpty(),
                    "Deleting a student must cascade to problem reports.");
            assertEquals(0, registrationDAO.countForStudent(studentId));
            studentId = -1;

            courseDAO.delete(courseId);
            assertTrue(courseDAO.findById(courseId).isEmpty());
            courseId = -1;
        } finally {
            if (studentId > 0) {
                try {
                    studentDAO.delete(studentId);
                } catch (SQLException ignored) {
                    // Best-effort cleanup.
                }
            }
            if (courseId > 0) {
                try {
                    courseDAO.delete(courseId);
                } catch (SQLException ignored) {
                    // Best-effort cleanup.
                }
            }
            for (Path report : reports) {
                try {
                    Files.deleteIfExists(report);
                } catch (Exception ignored) {
                    // Best-effort cleanup.
                }
            }
        }
    }

    private static boolean databaseIsAvailable() {
        try {
            Database.verifyConnection();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
