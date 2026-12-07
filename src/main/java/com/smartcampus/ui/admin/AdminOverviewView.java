package com.smartcampus.ui.admin;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.FaceDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.ProblemReportDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.service.FaceRecognitionService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.StatCard;
import com.smartcampus.ui.Ui;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * System-wide administrator dashboard: headline numbers, enrolment by level and
 * the overall attendance mix.
 */
public class AdminOverviewView extends VBox {

    private final AppShell shell;
    private final StudentDAO studentDAO = new StudentDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();
    private final FaceDAO faceDAO = new FaceDAO();
    private final ProblemReportDAO problemReportDAO = new ProblemReportDAO();

    private final StatCard studentsCard = new StatCard("Students", "0", "Registered on campus",
            "accent-indigo", Icons.USERS);
    private final StatCard coursesCard = new StatCard("Courses", "0", "In the catalogue",
            "accent-sky", Icons.BOOK);
    private final StatCard attendanceCard = new StatCard("Attendance records", "0", "All check-ins",
            "accent-emerald", Icons.CALENDAR);
    private final StatCard gpaCard = new StatCard("Average CGPA", "—", "Across graded students",
            "accent-amber", Icons.CHART);
    private final StatCard faceCard = new StatCard("Face samples", "0", "Enrolled face images",
            "accent-rose", Icons.FACE);
    private final StatCard presentTodayCard = new StatCard("Present today", "0", "Check-ins today",
            "accent-emerald", Icons.CHECK);
    private final StatCard absentTodayCard = new StatCard("Absent today", "0", "Missed classes today",
            "accent-rose", Icons.ALERT);
    private final StatCard attendanceRateCard = new StatCard("Attendance rate", "—", "Check-ins today",
            "accent-violet", Icons.CALENDAR);
    private final StatCard unknownFacesCard = new StatCard("Unknown faces", "0", "Unrecognized scans",
            "accent-slate", Icons.CAMERA);
    private final StatCard supportCard = new StatCard("Open reports", "0", "Student issues awaiting a reply",
            "accent-amber", Icons.ALERT);

    private final BarChart<String, Number> levelChart;
    private final PieChart attendanceChart = new PieChart();
    private final Label levelEmpty = emptyLabel("No students have registered yet.");
    private final Label attendanceEmpty = emptyLabel("No attendance has been recorded yet.");
    private final VBox warningSlot = new VBox();

    /** Builds the admin dashboard and triggers its first data load. */
    public AdminOverviewView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(true);
        levelChart = new BarChart<>(xAxis, yAxis);
        levelChart.setAnimated(false);
        levelChart.setLegendVisible(false);
        levelChart.setMinHeight(270);
        levelChart.setBarGap(6);
        levelChart.setCategoryGap(26);
        xAxis.setLabel("");
        yAxis.setLabel("");

        attendanceChart.setAnimated(false);
        attendanceChart.setLabelsVisible(false);
        attendanceChart.setLegendVisible(true);
        attendanceChart.setMinHeight(270);

        getChildren().addAll(buildHeader(), warningSlot, buildStats(), buildCharts(), buildQuickActions());
        loadData();
    }

    /** Dashboard heading with refresh and quick actions. */
    private HBox buildHeader() {
        Label title = new Label("Campus at a glance");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Enrolment, results and attendance across the whole institution.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label date = Ui.badge(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)), "badge-muted");
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, date, refresh);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Responsive grid of campus KPI cards. */
    private GridPane buildStats() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(100.0 / 3.0);
        column.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(column, column, column);

        List<StatCard> cards = List.of(studentsCard, coursesCard, attendanceCard,
                gpaCard, faceCard, presentTodayCard, absentTodayCard,
                attendanceRateCard, unknownFacesCard, supportCard);
        for (int i = 0; i < cards.size(); i++) {
            StatCard card = cards.get(i);
            card.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(card, Priority.ALWAYS);
            grid.add(card, i % 3, i / 3);
        }

        VBox filler = new VBox(6, Icons.of(Icons.FILE, 18),
                Ui.muted("Tip: export transcripts and attendance PDFs from the Reports page."));
        filler.getStyleClass().addAll("stat-card", "accent-sky");
        filler.setMaxWidth(Double.MAX_VALUE);
        filler.setAlignment(Pos.CENTER_LEFT);
        GridPane.setHgrow(filler, Priority.ALWAYS);
        GridPane.setColumnSpan(filler, 2);
        grid.add(filler, 1, 3);
        return grid;
    }

    /** Level distribution and attendance mix charts. */
    private HBox buildCharts() {
        VBox levelCard = Ui.card(12,
                cardHeader("Students by level", "How the student body is distributed", Icons.USERS),
                chartStack(levelChart, levelEmpty));
        HBox.setHgrow(levelCard, Priority.ALWAYS);
        levelCard.setMaxWidth(Double.MAX_VALUE);

        VBox attendanceCard = Ui.card(12,
                cardHeader("Attendance mix", "All records by status", Icons.CALENDAR),
                chartStack(attendanceChart, attendanceEmpty));
        attendanceCard.setPrefWidth(380);
        attendanceCard.setMinWidth(340);

        HBox charts = new HBox(20, levelCard, attendanceCard);
        charts.setAlignment(Pos.TOP_LEFT);
        return charts;
    }

    /** Shortcut panel linking to common admin tasks. */
    private VBox buildQuickActions() {
        Label title = Ui.sectionTitle("Quick actions");
        Button students = actionButton("Manage students", Icons.USERS, "admin-students");
        Button courses = actionButton("Course catalogue", Icons.BOOK, "admin-courses");
        Button attendance = actionButton("Attendance records", Icons.CALENDAR, "admin-attendance");
        Button reports = actionButton("Generate reports", Icons.FILE, "admin-reports");
        Button support = actionButton("Support inbox", Icons.ALERT, "admin-support");
        Button kiosk = actionButton("Open face kiosk", Icons.FACE, "admin-face");
        FlowPane actions = new FlowPane(10, 10, students, courses, attendance, reports, support, kiosk);
        actions.setAlignment(Pos.CENTER_LEFT);
        return Ui.card(12, title, actions);
    }

    /** Builds a quick-action button that navigates to another page. */
    private Button actionButton(String text, String icon, String page) {
        Button button = Ui.secondary(text, icon);
        button.setOnAction(event -> shell.navigate(page));
        return button;
    }

    /** Standard chart-card header. */
    private HBox cardHeader(String title, String subtitle, String icon) {
        StackPane iconBox = new StackPane(Icons.of(icon, 17));
        iconBox.getStyleClass().add("stat-icon");
        Label titleLabel = Ui.sectionTitle(title);
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("section-sub");
        VBox text = new VBox(2, titleLabel, subtitleLabel);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, iconBox, text, spacer);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Wraps a chart with an overlaid empty-state label. */
    private StackPane chartStack(javafx.scene.chart.Chart chart, Label empty) {
        StackPane stack = new StackPane(chart, empty);
        empty.setVisible(false);
        empty.setManaged(false);
        StackPane.setAlignment(empty, Pos.CENTER);
        return stack;
    }

    /** Loads KPI values and chart data, tolerating partial failures. */
    private void loadData() {
        try {
            int students = studentDAO.count();
            int courses = courseDAO.count();
            int registrations = registrationDAO.countAll();
            int attendance = attendanceDAO.count();
            double averageGpa = gradeDAO.averageGpa();
            int faces = faceDAO.countAll();
            int markedToday = attendanceDAO.countToday();
            int absentToday = attendanceDAO.countAbsentToday();

            studentsCard.setValue(String.valueOf(students));
            studentsCard.setHint(students == 1 ? "student registered" : "students registered");
            coursesCard.setValue(String.valueOf(courses));
            coursesCard.setHint(registrations + " course enrolments");
            attendanceCard.setValue(String.valueOf(attendance));
            attendanceCard.setHint("all check-ins on record");
            gpaCard.setValue(averageGpa > 0 ? String.format("%.2f", averageGpa) : "—");
            gpaCard.setHint(averageGpa > 0 ? "out of a 5.00 scale" : "No graded results yet");
            faceCard.setValue(String.valueOf(faces));
            faceCard.setHint("captured face images");
            presentTodayCard.setValue(String.valueOf(Math.max(0, markedToday - absentToday)));
            presentTodayCard.setHint("including late arrivals");
            absentTodayCard.setValue(String.valueOf(absentToday));
            absentTodayCard.setHint("missed classes today");
            attendanceRateCard.setValue(markedToday > 0
                    ? String.format("%.1f%%", ((markedToday - absentToday) / (double) markedToday) * 100)
                    : "—");
            attendanceRateCard.setHint(markedToday > 0
                    ? "Of today's check-ins, " + (markedToday - absentToday) + " were present or late."
                    : "No check-ins recorded today");
            unknownFacesCard.setValue(String.valueOf(FaceRecognitionService.unknownRecognitions()));
            int openReports = problemReportDAO.countOpen();
            supportCard.setValue(String.valueOf(openReports));
            supportCard.setHint(openReports == 1 ? "student issue awaiting a reply"
                    : "student issues awaiting a reply");

            updateLevelChart();
            updateAttendanceChart();
            updateWarning(markedToday, absentToday);
        } catch (Exception e) {
            shell.toastError("Could not load the overview: " + e.getMessage());
        }
    }

    /** Fills the student-by-level pie chart. */
    private void updateLevelChart() throws Exception {
        levelChart.getData().clear();
        Map<Integer, Integer> counts = studentDAO.countByLevel();
        boolean empty = counts.isEmpty();
        levelChart.setVisible(!empty);
        levelChart.setManaged(!empty);
        levelEmpty.setVisible(empty);
        levelEmpty.setManaged(empty);
        if (empty) {
            return;
        }
        var series = new javafx.scene.chart.XYChart.Series<String, Number>();
        series.setName("Students");
        for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
            series.getData().add(new javafx.scene.chart.XYChart.Data<>(
                    entry.getKey() + " Level", entry.getValue()));
        }
        levelChart.getData().add(series);
    }

    /** Fills the attendance status pie chart. */
    private void updateAttendanceChart() throws Exception {
        attendanceChart.getData().clear();
        Map<AttendanceStatus, Integer> counts = attendanceDAO.countByStatus();
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        boolean empty = total == 0;
        attendanceChart.setVisible(!empty);
        attendanceChart.setManaged(!empty);
        attendanceEmpty.setVisible(empty);
        attendanceEmpty.setManaged(empty);
        if (empty) {
            return;
        }
        Map<String, Integer> ordered = new LinkedHashMap<>();
        ordered.put("Present", counts.getOrDefault(AttendanceStatus.PRESENT, 0));
        ordered.put("Late", counts.getOrDefault(AttendanceStatus.LATE, 0));
        ordered.put("Absent", counts.getOrDefault(AttendanceStatus.ABSENT, 0));
        for (Map.Entry<String, Integer> entry : ordered.entrySet()) {
            if (entry.getValue() > 0) {
                attendanceChart.getData().add(new PieChart.Data(entry.getKey(), entry.getValue()));
            }
        }
    }

    /** Warns when today's check-ins are low or absences are high. */
    private void updateWarning(int markedToday, int absentToday) throws Exception {
        warningSlot.getChildren().clear();
        if (markedToday == 0) {
            return;
        }
        String message = absentToday > 0
                ? absentToday + " absence" + (absentToday == 1 ? "" : "s") + " recorded today across "
                + markedToday + " check-in" + (markedToday == 1 ? "" : "s") + "."
                : markedToday + " attendance check-in" + (markedToday == 1 ? "" : "s")
                + " recorded today — no absences so far.";
        HBox banner = new HBox(10, Icons.of(absentToday > 0 ? Icons.ALERT : Icons.CHECK, 18));
        Label label = new Label(message);
        label.setWrapText(true);
        HBox.setHgrow(label, Priority.ALWAYS);
        Button open = Ui.link("Open attendance →");
        open.setOnAction(event -> shell.navigate("admin-attendance"));
        banner.getChildren().addAll(label, open);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add(absentToday > 0 ? "warning-banner" : "info-banner");
        warningSlot.getChildren().add(banner);
    }

    /** Creates a consistent muted empty-state label. */
    private static Label emptyLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        label.setMaxWidth(300);
        label.setAlignment(Pos.CENTER);
        return label;
    }
}
