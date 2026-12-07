package com.smartcampus.ui;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.Notification;
import com.smartcampus.model.Student;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.GpaService;
import com.smartcampus.service.NotificationService;
import com.smartcampus.util.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Student dashboard.
 * Summarises GPA, attendance percentage, weekly charts and recent
 * notifications in one responsive view.
 */
public class DashboardView extends VBox {

    private final AppShell shell;
    private final Student student;

    private final StatCard cgpaCard = new StatCard("CGPA", "—", "No results yet", "accent-indigo", Icons.CHART);
    private final StatCard attendanceCard = new StatCard("Attendance", "—", "No classes yet", "accent-emerald", Icons.CALENDAR);
    private final StatCard coursesCard = new StatCard("Registered Courses", "0", "This semester", "accent-sky", Icons.BOOK);
    private final StatCard unitsCard = new StatCard("Total Units", "0", "Maximum 24 units", "accent-amber", Icons.GRADUATION);
    private final VBox warningSlot = new VBox();
    private final VBox courseAttendanceBox = new VBox(13);
    private final VBox noticesBox = new VBox(0);
    private final LineChart<String, Number> gpaChart;
    private final PieChart attendanceChart;
    private final Label gpaEmpty = emptyLabel("Add course results to see your GPA trend.");
    private final Label attendanceEmpty = emptyLabel("Attendance will appear after your first class.");

    /** Builds the student dashboard and loads its data. */
    public DashboardView(AppShell shell) {
        this.shell = shell;
        this.student = Session.student();
        getStyleClass().add("page");
        setSpacing(20);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis(0, 5, 1);
        gpaChart = new LineChart<>(xAxis, yAxis);
        gpaChart.setAnimated(false);
        gpaChart.setLegendVisible(true);
        gpaChart.setMinHeight(245);
        gpaChart.setCreateSymbols(true);
        gpaChart.setHorizontalGridLinesVisible(true);
        gpaChart.setVerticalGridLinesVisible(false);
        xAxis.setLabel("");
        yAxis.setLabel("");

        attendanceChart = new PieChart();
        attendanceChart.setAnimated(false);
        attendanceChart.setLabelsVisible(false);
        attendanceChart.setLegendVisible(true);
        attendanceChart.setMinHeight(230);

        getChildren().addAll(
                buildHeader(),
                warningSlot,
                buildStats(),
                buildMainColumns()
        );
        loadData();
    }

    /** Greeting header with the current date and refresh action. */
    private HBox buildHeader() {
        String greeting = switch (LocalTime.now().getHour()) {
            case 5, 6, 7, 8, 9, 10, 11 -> "Good morning";
            case 12, 13, 14, 15, 16 -> "Good afternoon";
            default -> "Good evening";
        };
        Label title = new Label(greeting + ", " + student.firstName() + ".");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Here's your academic snapshot for the semester.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label date = Ui.badge(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)), "badge-muted");
        HBox header = new HBox(12, text, spacer, date);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("page-header");
        return header;
    }

    /** Lays out the four KPI cards in a responsive grid. */
    private GridPane buildStats() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(50);
        column.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(column, column);

        for (StatCard card : List.of(cgpaCard, attendanceCard, coursesCard, unitsCard)) {
            card.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(card, Priority.ALWAYS);
        }
        grid.add(cgpaCard, 0, 0);
        grid.add(attendanceCard, 1, 0);
        grid.add(coursesCard, 0, 1);
        grid.add(unitsCard, 1, 1);
        return grid;
    }

    /** Two-column layout: GPA trend, attendance mix and notices. */
    private HBox buildMainColumns() {
        VBox gpaCard = Ui.card(14,
                cardHeader("GPA Trend", "Semester GPA against your cumulative average", Icons.CHART),
                chartStack(gpaChart, gpaEmpty)
        );
        VBox attendanceListCard = Ui.card(14,
                cardHeader("Course attendance", "Attended classes include late arrivals", Icons.CALENDAR),
                courseAttendanceBox
        );
        VBox left = new VBox(20, gpaCard, attendanceListCard);
        HBox.setHgrow(left, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);

        VBox pieCard = Ui.card(14,
                cardHeader("Attendance mix", "Across your registered courses", Icons.CHECK),
                chartStack(attendanceChart, attendanceEmpty)
        );
        VBox noticesCard = Ui.card(14,
                cardHeader("Latest notices", "Alerts and campus updates", Icons.BELL),
                noticesBox
        );
        VBox right = new VBox(20, pieCard, noticesCard);
        right.setPrefWidth(365);
        right.setMinWidth(320);
        right.setMaxWidth(400);
        HBox.setHgrow(right, Priority.NEVER);

        HBox columns = new HBox(20, left, right);
        columns.setAlignment(Pos.TOP_LEFT);
        return columns;
    }

    /** Standard card header with title, subtitle and icon. */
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

    /** Places a chart in a stack so an empty-state label can overlay it. */
    private StackPane chartStack(javafx.scene.chart.Chart chart, Label emptyLabel) {
        StackPane stack = new StackPane(chart, emptyLabel);
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);
        StackPane.setAlignment(emptyLabel, Pos.CENTER);
        return stack;
    }

    /** Loads grades, attendance, courses and notices, then refreshes the UI. */
    private void loadData() {
        try {
            GradeDAO gradeDAO = new GradeDAO();
            AttendanceDAO attendanceDAO = new AttendanceDAO();
            RegistrationDAO registrationDAO = new RegistrationDAO();

            List<GradeRecord> grades = gradeDAO.findByStudent(student.id());
            GpaService.GpaResult cgpa = GpaService.calculate(grades);
            List<AttendanceSummary> summaries = attendanceDAO.summariesForStudent(student.id());
            AttendanceService.Overall overall = AttendanceService.overall(summaries);
            int courses = registrationDAO.countForStudent(student.id());
            int units = registrationDAO.registeredUnits(student.id());

            cgpaCard.setValue(cgpa.hasGrades() ? cgpa.gpaLabel() : "—");
            cgpaCard.setHint(cgpa.hasGrades()
                    ? cgpa.classification() + " · " + cgpa.units() + " graded units"
                    : "No results yet");

            attendanceCard.setValue(overall.total() > 0 ? overall.percentageLabel() : "—");
            attendanceCard.setHint(overall.total() > 0
                    ? overall.attended() + " of " + overall.total() + " classes attended"
                    : "No classes yet");

            coursesCard.setValue(String.valueOf(courses));
            coursesCard.setHint(courses == 1 ? "course this semester" : "courses this semester");
            unitsCard.setValue(String.valueOf(units));
            unitsCard.setHint("out of 24 maximum units");

            updateWarning(overall);
            updateGpaChart(grades);
            updateAttendanceChart(overall);
            updateCourseAttendance(summaries);

            NotificationService notificationService = new NotificationService();
            notificationService.checkAttendanceWarnings(student.id());
            List<Notification> notices = notificationService.recent(student.id(), 3);
            updateNotices(notices);
            shell.refreshNotificationBadge();
        } catch (Exception e) {
            warningSlot.getChildren().setAll(errorBanner("Dashboard data could not be loaded: " + e.getMessage()));
        }
    }

    /** Shows a warning when overall attendance falls below the threshold. */
    private void updateWarning(AttendanceService.Overall overall) {
        warningSlot.getChildren().clear();
        if (overall.total() > 0 && overall.percentage() < 75) {
            HBox banner = new HBox(12, Icons.of(Icons.ALERT, 20));
            Label text = new Label(String.format(
                    "Your overall attendance is %s — below the 75%% requirement. "
                            + "Check each course below and attend your next class.",
                    overall.percentageLabel()));
            text.setWrapText(true);
            HBox.setHgrow(text, Priority.ALWAYS);
            var view = Ui.link("View attendance");
            view.setOnAction(event -> shell.navigate("attendance"));
            banner.getChildren().addAll(text, view);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.getStyleClass().add("warning-banner");
            warningSlot.getChildren().add(banner);
        }
    }

    /** Builds the cumulative GPA trend line chart by semester. */
    private void updateGpaChart(List<GradeRecord> grades) {
        gpaChart.getData().clear();
        List<GpaService.SemesterGpa> trend = GpaService.trend(grades);
        boolean empty = trend.isEmpty();
        gpaChart.setVisible(!empty);
        gpaChart.setManaged(!empty);
        gpaEmpty.setVisible(empty);
        gpaEmpty.setManaged(empty);
        if (empty) {
            return;
        }
        var semesterSeries = new javafx.scene.chart.XYChart.Series<String, Number>();
        semesterSeries.setName("Semester GPA");
        var cumulativeSeries = new javafx.scene.chart.XYChart.Series<String, Number>();
        cumulativeSeries.setName("CGPA");

        double cumulativeUnits = 0;
        double cumulativePoints = 0;
        for (GpaService.SemesterGpa semester : trend) {
            String label = shortSemester(semester.label());
            semesterSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(label, semester.gpa()));
            cumulativeUnits += semester.units();
            cumulativePoints += semester.gpa() * semester.units();
            double cgpa = cumulativeUnits == 0 ? 0
                    : Math.round((cumulativePoints / cumulativeUnits) * 100.0) / 100.0;
            cumulativeSeries.getData().add(new javafx.scene.chart.XYChart.Data<>(label, cgpa));
        }
        gpaChart.getData().addAll(semesterSeries, cumulativeSeries);
    }

    /** Fills the attendance pie chart with present/late/absent slices. */
    private void updateAttendanceChart(AttendanceService.Overall overall) {
        attendanceChart.getData().clear();
        boolean empty = overall.total() == 0;
        attendanceChart.setVisible(!empty);
        attendanceChart.setManaged(!empty);
        attendanceEmpty.setVisible(empty);
        attendanceEmpty.setManaged(empty);
        if (empty) {
            return;
        }
        attendanceChart.getData().addAll(
                new PieChart.Data("Present", overall.present()),
                new PieChart.Data("Late", overall.late()),
                new PieChart.Data("Absent", overall.absent())
        );
    }

    /** Renders per-course attendance progress rows. */
    private void updateCourseAttendance(List<AttendanceSummary> summaries) {
        courseAttendanceBox.getChildren().clear();
        if (summaries.isEmpty()) {
            courseAttendanceBox.getChildren().add(emptyLabel("Register courses to start tracking attendance."));
            return;
        }
        int shown = 0;
        for (AttendanceSummary summary : summaries) {
            if (shown++ >= 4) {
                break;
            }
            Label code = new Label(summary.courseCode());
            code.getStyleClass().add("stat-label");
            Label title = new Label(summary.courseTitle());
            title.getStyleClass().add("muted");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label percent = new Label(summary.percentageLabel());
            percent.getStyleClass().add("stat-label");
            if (summary.percentage() < 75) {
                percent.setStyle("-fx-text-fill: #B45309;");
            } else {
                percent.setStyle("-fx-text-fill: #047857;");
            }
            HBox top = new HBox(8, code, title, spacer, percent);
            top.setAlignment(Pos.CENTER_LEFT);
            ProgressBar bar = new ProgressBar(summary.percentage() / 100.0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().addAll("progress-" + barVariant(summary.percentage()));
            Label meta = new Label(summary.attended() + " / " + summary.total() + " classes");
            meta.getStyleClass().add("muted");
            VBox box = new VBox(6, top, bar, meta);
            courseAttendanceBox.getChildren().add(box);
        }
    }

    /** Renders the latest notifications, or an empty state. */
    private void updateNotices(List<Notification> notifications) {
        noticesBox.getChildren().clear();
        if (notifications.isEmpty()) {
            noticesBox.getChildren().add(emptyLabel("No notices yet."));
            return;
        }
        for (Notification notification : notifications) {
            Label dot = new Label("●");
            dot.getStyleClass().addAll("notification-dot", switch (notification.type()) {
                case WARNING -> "notification-dot-warning";
                case SUCCESS -> "notification-dot-success";
                default -> "notification-dot-info";
            });
            Label title = new Label(notification.title());
            title.getStyleClass().add("notification-title");
            Label message = new Label(notification.message());
            message.getStyleClass().add("notification-message");
            message.setWrapText(true);
            message.setMaxWidth(280);
            VBox text = new VBox(3, title, message);
            HBox row = new HBox(8, dot, text);
            row.setAlignment(Pos.TOP_LEFT);
            row.getStyleClass().add("list-row");
            noticesBox.getChildren().add(row);
        }
    }

    /** Small red banner used to surface load failures without blocking the page. */
    private HBox errorBanner(String message) {
        HBox banner = new HBox(10, Icons.of(Icons.ALERT, 18));
        Label label = new Label(message);
        label.setWrapText(true);
        banner.getChildren().add(label);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("warning-banner");
        return banner;
    }

    /** Chooses the progress-bar colour band for an attendance percentage. */
    private String barVariant(double percentage) {
        if (percentage >= 75) {
            return "success";
        }
        if (percentage >= 50) {
            return "warning";
        }
        return "danger";
    }

    /** Shortens a long semester label for chart axis ticks. */
    private String shortSemester(String label) {
        String shortened = label.replace("20", "").replace(" · ", " ");
        return shortened;
    }

    /** Creates a consistent muted empty-state label. */
    private static Label emptyLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        label.setMaxWidth(340);
        label.setAlignment(Pos.CENTER);
        return label;
    }
}
