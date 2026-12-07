package com.smartcampus.ui;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.CourseDAO;
import com.smartcampus.model.AttendanceRecord;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.QrService;
import com.smartcampus.util.Session;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Student attendance page.
 * Shows per-course percentages, a filterable history table and the signed
 * QR check-in pass for offline verification.
 */
public class AttendanceView extends VBox {

    private final AppShell shell;
    private final Student student;
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final CourseDAO courseDAO = new CourseDAO();

    private final StatCard overallCard = new StatCard("Overall attendance", "—", "No classes yet", "accent-emerald", Icons.CALENDAR);
    private final StatCard classesCard = new StatCard("Classes held", "0", "Across your courses", "accent-sky", Icons.BOOK);
    private final StatCard attendedCard = new StatCard("Attended", "0", "Present and late", "accent-indigo", Icons.CHECK);
    private final StatCard absentCard = new StatCard("Absences", "0", "Classes missed", "accent-rose", Icons.ALERT);

    private final VBox warningSlot = new VBox();
    private final VBox breakdownBox = new VBox(14);
    private final TableView<AttendanceRecord> recordsTable = new TableView<>();
    private final ComboBox<String> courseFilter = new ComboBox<>();
    private List<AttendanceRecord> allRecords = List.of();
    private List<AttendanceSummary> summaries = List.of();

    /** Builds the attendance page for the signed-in student. */
    public AttendanceView(AppShell shell) {
        this.shell = shell;
        this.student = Session.student();
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildStats(), warningSlot, buildContent());
        configureTable();
        courseFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilter());
        loadData();
    }

    /** Page title, QR action and refresh control. */
    private HBox buildHeader() {
        Label title = new Label("Show up. Stay on track.");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Attendance is marked by your lecturer in class. Late arrivals count "
                + "as attended; you need 75% to stay clear of warnings.");
        subtitle.getStyleClass().add("welcome-subtitle");
        subtitle.setWrapText(true);
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button qr = Ui.secondary("QR backup pass", Icons.QR);
        qr.setOnAction(event -> openQrDialog());
        Button face = Ui.secondary("Register Face ID", Icons.FACE);
        face.setOnAction(event -> shell.navigate("face"));
        HBox header = new HBox(12, text, spacer, qr, face);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Lays out the four attendance KPI cards. */
    private HBox buildStats() {
        HBox row = new HBox(16, overallCard, classesCard, attendedCard, absentCard);
        for (Node child : row.getChildren()) {
            HBox.setHgrow(child, Priority.ALWAYS);
        }
        return row;
    }

    /** Builds the per-course breakdown and history table columns. */
    private HBox buildContent() {
        VBox recordsCard = new VBox(12);
        recordsCard.getStyleClass().add("card");
        Label title = Ui.sectionTitle("Attendance log");
        Label subtitle = new Label("Most recent classes first.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        courseFilter.setPrefWidth(230);
        courseFilter.getStyleClass().add("form-combo");
        HBox header = new HBox(10, text, spacer, courseFilter);
        header.setAlignment(Pos.CENTER_LEFT);
        recordsTable.setPrefHeight(500);
        VBox.setVgrow(recordsTable, Priority.ALWAYS);
        recordsCard.getChildren().addAll(header, recordsTable);
        HBox.setHgrow(recordsCard, Priority.ALWAYS);
        recordsCard.setMaxWidth(Double.MAX_VALUE);

        VBox breakdownCard = new VBox(14);
        breakdownCard.getStyleClass().add("card");
        Label breakdownTitle = Ui.sectionTitle("Course breakdown");
        Label breakdownSub = new Label("Present + late are counted as attended.");
        breakdownSub.getStyleClass().add("section-sub");
        breakdownCard.getChildren().addAll(breakdownTitle, breakdownSub, breakdownBox);
        breakdownCard.setPrefWidth(380);
        breakdownCard.setMinWidth(340);

        HBox content = new HBox(20, recordsCard, breakdownCard);
        content.setAlignment(Pos.TOP_LEFT);
        return content;
    }

    /** Defines the history table columns and status styling. */
    private void configureTable() {
        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        recordsTable.setPlaceholder(new Label("No attendance records yet."));

        TableColumn<AttendanceRecord, String> date = new TableColumn<>("DATE");
        date.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().date().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))));
        date.setMinWidth(120);
        TableColumn<AttendanceRecord, String> course = new TableColumn<>("COURSE");
        course.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().courseCode() + " · " + data.getValue().courseTitle()));
        course.setMinWidth(180);
        TableColumn<AttendanceRecord, String> status = new TableColumn<>("STATUS");
        status.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().status().label()));
        status.setMinWidth(80);
        status.setMaxWidth(100);
        status.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty || value == null ? null : Ui.statusBadge(value));
            }
        });
        TableColumn<AttendanceRecord, String> marked = new TableColumn<>("MARKED BY");
        marked.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().markedBy()));
        marked.setMinWidth(90);
        marked.setMaxWidth(120);
        recordsTable.getColumns().addAll(date, course, status, marked);
    }

    /** Reloads history and summaries from the database. */
    private void loadData() {
        try {
            summaries = attendanceDAO.summariesForStudent(student.id());
            AttendanceService.Overall overall = AttendanceService.overall(summaries);
            allRecords = attendanceDAO.findByStudent(student.id(), null);

            overallCard.setValue(overall.total() > 0 ? overall.percentageLabel() : "—");
            overallCard.setHint(overall.total() > 0
                    ? (overall.percentage() >= 75 ? "Above the 75% requirement" : "Below the 75% requirement")
                    : "No classes yet");
            classesCard.setValue(String.valueOf(overall.total()));
            classesCard.setHint(summaries.size() + " registered courses");
            attendedCard.setValue(String.valueOf(overall.attended()));
            attendedCard.setHint(overall.present() + " present · " + overall.late() + " late");
            absentCard.setValue(String.valueOf(overall.absent()));
            absentCard.setHint("classes missed");

            updateWarning(overall);
            updateBreakdown();
            updateFilterOptions();
            applyFilter();
        } catch (Exception e) {
            shell.toastError("Could not load attendance: " + e.getMessage());
        }
    }

    /** Shows or hides the low-attendance warning banner. */
    private void updateWarning(AttendanceService.Overall overall) {
        warningSlot.getChildren().clear();
        if (overall.total() == 0) {
            return;
        }
        List<String> lowCourses = summaries.stream()
                .filter(summary -> summary.isBelow(75))
                .map(summary -> summary.courseCode() + " (" + summary.percentageLabel() + ")")
                .toList();
        if (!lowCourses.isEmpty()) {
            HBox banner = new HBox(10, Icons.of(Icons.ALERT, 18));
            Label label = new Label("Low attendance: " + String.join(", ", lowCourses)
                    + ". Aim for 75% or higher in every course.");
            label.setWrapText(true);
            banner.getChildren().add(label);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.getStyleClass().add("warning-banner");
            warningSlot.getChildren().add(banner);
        }
    }

    /** Renders one progress row per registered course. */
    private void updateBreakdown() {
        breakdownBox.getChildren().clear();
        if (summaries.isEmpty()) {
            breakdownBox.getChildren().add(Ui.muted("Register courses to track attendance."));
            return;
        }
        for (AttendanceSummary summary : summaries) {
            Label code = new Label(summary.courseCode());
            code.getStyleClass().add("stat-label");
            Label percent = new Label(summary.percentageLabel());
            percent.getStyleClass().add("stat-label");
            percent.setStyle("-fx-text-fill: " + (summary.percentage() >= 75 ? "#047857" : "#B45309") + ";");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox top = new HBox(8, code, spacer, percent);
            top.setAlignment(Pos.CENTER_LEFT);
            ProgressBar bar = new ProgressBar(summary.percentage() / 100.0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("progress-" + (summary.percentage() >= 75 ? "success"
                    : summary.percentage() >= 50 ? "warning" : "danger"));
            Label meta = new Label(summary.attended() + " / " + summary.total()
                    + " classes · " + summary.absent() + " absent");
            meta.getStyleClass().add("muted");
            breakdownBox.getChildren().add(new VBox(6, top, bar, meta));
        }
    }

    /** Rebuilds the course filter choices from the loaded history. */
    private void updateFilterOptions() {
        String selected = courseFilter.getValue();
        java.util.List<String> options = new java.util.ArrayList<>();
        options.add("All courses");
        summaries.stream().map(AttendanceSummary::courseCode).distinct().sorted().forEach(options::add);
        courseFilter.setItems(FXCollections.observableArrayList(options));
        if (selected != null && options.contains(selected)) {
            courseFilter.setValue(selected);
        } else {
            courseFilter.setValue("All courses");
        }
    }

    /** Applies the selected course filter to the history table. */
    private void applyFilter() {
        String selected = courseFilter.getValue();
        if (selected == null || selected.equals("All courses")) {
            recordsTable.setItems(FXCollections.observableArrayList(allRecords));
        } else {
            recordsTable.setItems(FXCollections.observableArrayList(allRecords.stream()
                    .filter(record -> record.courseCode().equals(selected))
                    .toList()));
        }
    }

    /** Opens the signed QR pass dialog for offline check-in. */
    private void openQrDialog() {
        List<Course> courses;
        try {
            courses = courseDAO.findRegistered(student.id());
        } catch (Exception e) {
            shell.toastError("Could not load courses: " + e.getMessage());
            return;
        }
        if (courses.isEmpty()) {
            shell.toastError("Register for a course before generating a QR pass.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("QR attendance backup");
        dialog.initOwner(shell.window());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Ui.styleDialog(dialog);

        Label title = new Label("Generate today's backup pass");
        title.getStyleClass().add("section-title");
        Label copy = new Label("Show this code to an administrator, or copy the token into the admin "
                + "QR check-in. Passes expire at the end of today.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);
        copy.setMaxWidth(420);

        ComboBox<Course> courseBox = new ComboBox<>();
        courseBox.getItems().setAll(courses);
        courseBox.setPromptText("Choose a course");
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.getStyleClass().add("form-combo");

        ImageView qrView = new ImageView();
        qrView.setFitWidth(240);
        qrView.setFitHeight(240);
        qrView.setPreserveRatio(true);
        StackPane placeholder = new StackPane();
        placeholder.getStyleClass().add("camera-frame");
        placeholder.setPrefSize(260, 260);
        placeholder.setMinSize(260, 260);
        Label placeholderText = new Label("Select a course to generate");
        placeholderText.getStyleClass().add("muted");
        VBox placeholderContent = new VBox(10, Icons.of(Icons.QR, 46), placeholderText);
        placeholderContent.setAlignment(Pos.CENTER);
        placeholder.getChildren().add(placeholderContent);

        TextArea tokenArea = new TextArea();
        tokenArea.setEditable(false);
        tokenArea.setWrapText(true);
        tokenArea.setPrefRowCount(3);
        tokenArea.setPromptText("Your one-day token will appear here.");
        Button generate = Ui.primary("Generate pass", Icons.QR);
        Button copyToken = Ui.secondary("Copy token");
        copyToken.setDisable(true);

        generate.setOnAction(event -> {
            Course course = courseBox.getValue();
            if (course == null) {
                shell.toastError("Choose a course first.");
                return;
            }
            QrService.QrPass pass = QrService.generate(student, course);
            qrView.setImage(QrService.toFxImage(pass.png()));
            placeholder.getChildren().setAll(qrView);
            tokenArea.setText(pass.token());
            copyToken.setDisable(false);
            copyToken.setOnAction(e -> {
                ClipboardContent clipboardContent = new ClipboardContent();
                clipboardContent.putString(pass.token());
                Clipboard.getSystemClipboard().setContent(clipboardContent);
                shell.toast("QR token copied to the clipboard.");
            });
        });

        courseBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            tokenArea.clear();
            copyToken.setDisable(true);
            placeholder.getChildren().setAll(placeholderContent);
        });

        VBox right = new VBox(10, new Label("Course"), courseBox, generate, tokenArea, copyToken);
        HBox.setHgrow(right, Priority.ALWAYS);
        right.setMaxWidth(Double.MAX_VALUE);
        VBox qrBox = new VBox(8, placeholder, Ui.muted("Each pass is signed and valid only for today."));
        qrBox.setAlignment(Pos.TOP_CENTER);
        HBox body = new HBox(18, qrBox, right);
        body.setAlignment(Pos.TOP_LEFT);
        body.setPadding(new Insets(8, 0, 0, 0));
        VBox content = new VBox(10, title, copy, body);
        content.setPrefWidth(600);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }
}
