package com.smartcampus.ui.admin;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AdminAttendanceRow;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.QrService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.Ui;
import com.smartcampus.util.ValidationException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Attendance administration: filter the records, add manual entries, consume
 * signed QR backup passes and remove incorrect records.
 */
public class AdminAttendanceView extends VBox {

    private final AppShell shell;
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final StudentDAO studentDAO = new StudentDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final AttendanceService attendanceService = new AttendanceService();

    private final TableView<AdminAttendanceRow> table = new TableView<>();
    private final TextField searchField = Ui.searchField("Search student name or matric number…");
    private final ComboBox<String> courseFilter = new ComboBox<>();
    private final DatePicker dateFilter = new DatePicker();
    private final Label countBadge = Ui.badge("0 records", "badge-info");
    private final Label filterSummary = Ui.muted("Showing every attendance record.");
    private List<Course> courses = List.of();

    /** Builds the admin attendance report page. */
    public AdminAttendanceView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildFilters(), buildTableCard());
        configureTable();
        loadCourses();
        courseFilter.valueProperty().addListener((obs, oldValue, newValue) -> loadData());
        dateFilter.valueProperty().addListener((obs, oldValue, newValue) -> loadData());
        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadData());
        loadData();
    }

    /** Page title with manual-entry, QR and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label("Attendance records");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Review check-ins, correct mistakes and mark attendance manually.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button qr = Ui.secondary("QR check-in", Icons.QR);
        qr.setOnAction(event -> openQrDialog());
        Button manual = Ui.primary("Manual entry", Icons.PLUS);
        manual.setOnAction(event -> openManualDialog());
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> {
            loadCourses();
            loadData();
        });
        HBox header = new HBox(10, text, spacer, countBadge, refresh, qr, manual);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Search, course and date filters. */
    private VBox buildFilters() {
        courseFilter.setPrefWidth(190);
        courseFilter.getStyleClass().add("form-combo");
        courseFilter.setPromptText("All courses");
        dateFilter.setPrefWidth(160);
        dateFilter.getStyleClass().add("form-combo");
        Button clearDate = Ui.secondary("Clear date");
        clearDate.setOnAction(event -> {
            dateFilter.setValue(null);
            loadData();
        });
        searchField.setPrefWidth(300);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        HBox filters = new HBox(10, courseFilter, dateFilter, clearDate, searchField);
        filters.setAlignment(Pos.CENTER_LEFT);
        Label heading = new Label("FILTERS");
        heading.getStyleClass().add("stat-label");
        return Ui.card(10, heading, filters, filterSummary);
    }

    /** Table card with count and filter summary. */
    private VBox buildTableCard() {
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPrefHeight(520);
        VBox card = Ui.card(0, table);
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    /** Defines attendance columns and delete actions. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No attendance records match these filters."));

        TableColumn<AdminAttendanceRow, String> date = new TableColumn<>("DATE");
        date.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().date().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))));
        date.setMinWidth(125);

        TableColumn<AdminAttendanceRow, String> student = new TableColumn<>("STUDENT");
        student.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().studentName()));
        student.setMinWidth(160);

        TableColumn<AdminAttendanceRow, String> matric = new TableColumn<>("MATRIC NO");
        matric.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().matricNo()));
        matric.setMinWidth(105);

        TableColumn<AdminAttendanceRow, String> course = new TableColumn<>("COURSE");
        course.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().courseCode() + " · " + data.getValue().courseTitle()));
        course.setMinWidth(180);

        TableColumn<AdminAttendanceRow, String> status = new TableColumn<>("STATUS");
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

        TableColumn<AdminAttendanceRow, String> marked = new TableColumn<>("MARKED BY");
        marked.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().markedBy()));
        marked.setMinWidth(90);
        marked.setMaxWidth(120);

        TableColumn<AdminAttendanceRow, AdminAttendanceRow> action = new TableColumn<>("");
        action.setSortable(false);
        action.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        action.setCellFactory(column -> new TableCell<>() {
            private final Button delete = Ui.link("Remove");

            {
                delete.setStyle("-fx-text-fill: #B91C1C;");
                delete.setOnAction(event -> {
                    AdminAttendanceRow row = getItem();
                    if (row != null) {
                        removeRecord(row);
                    }
                });
            }

            @Override
            protected void updateItem(AdminAttendanceRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : delete);
            }
        });
        action.setMinWidth(74);
        action.setMaxWidth(92);

        table.getColumns().addAll(date, student, matric, course, status, marked, action);
    }

    /** Loads the course filter choices. */
    private void loadCourses() {
        try {
            courses = courseDAO.findAll();
            String selected = courseFilter.getValue();
            List<String> values = new ArrayList<>();
            values.add("All courses");
            courses.stream().map(Course::courseCode).sorted().forEach(values::add);
            courseFilter.setItems(FXCollections.observableArrayList(values));
            if (selected != null && values.contains(selected)) {
                courseFilter.setValue(selected);
            } else {
                courseFilter.setValue("All courses");
            }
        } catch (Exception e) {
            shell.toastError("Could not load courses: " + e.getMessage());
        }
    }

    /** Reloads the report using all active filters. */
    private void loadData() {
        try {
            String courseCode = courseFilter.getValue();
            if (courseCode == null || "All courses".equals(courseCode)) {
                courseCode = null;
            }
            LocalDate date = dateFilter.getValue();
            List<AdminAttendanceRow> rows = attendanceDAO.findAll(courseCode, date, searchField.getText());
            table.setItems(FXCollections.observableArrayList(rows));
            countBadge.setText(rows.size() + (rows.size() == 1 ? " record" : " records"));
            String courseLabel = courseCode == null ? "all courses" : courseCode;
            String dateLabel = date == null ? "all dates" : "on " + date;
            filterSummary.setText("Showing " + rows.size() + " record" + (rows.size() == 1 ? "" : "s")
                    + " for " + courseLabel + " · " + dateLabel + ".");
        } catch (Exception e) {
            shell.toastError("Could not load attendance: " + e.getMessage());
        }
    }

    /** Opens the manual attendance entry dialog. */
    private void openManualDialog() {
        List<Student> students;
        try {
            students = studentDAO.findAll(null);
        } catch (Exception e) {
            shell.toastError("Could not load students: " + e.getMessage());
            return;
        }
        if (students.isEmpty()) {
            shell.toastError("No students are registered yet.");
            return;
        }
        if (courses.isEmpty()) {
            shell.toastError("Create courses before marking attendance.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Manual attendance entry");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Save record", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        ComboBox<Student> studentBox = new ComboBox<>();
        studentBox.getItems().setAll(students);
        studentBox.setValue(students.get(0));
        studentBox.setMaxWidth(Double.MAX_VALUE);
        studentBox.getStyleClass().add("form-combo");
        studentBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student value) {
                return value == null ? "" : value.fullname() + " · " + value.matricNo();
            }

            @Override
            public Student fromString(String string) {
                return null;
            }
        });

        ComboBox<Course> courseBox = new ComboBox<>();
        courseBox.getItems().setAll(courses);
        courseBox.setValue(courses.get(0));
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.getStyleClass().add("form-combo");
        courseBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Course value) {
                return value == null ? "" : value.courseCode() + " · " + value.courseTitle();
            }

            @Override
            public Course fromString(String string) {
                return null;
            }
        });

        DatePicker datePicker = new DatePicker(LocalDate.now());
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.getStyleClass().add("form-combo");

        ComboBox<AttendanceStatus> statusBox = new ComboBox<>();
        statusBox.getItems().setAll(AttendanceStatus.values());
        statusBox.setValue(AttendanceStatus.PRESENT);
        statusBox.setMaxWidth(Double.MAX_VALUE);
        statusBox.getStyleClass().add("form-combo");

        Label hint = Ui.muted("Attendance can only be recorded for students registered in the selected course.");
        hint.setWrapText(true);
        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(12,
                fieldBox("Student", studentBox),
                fieldBox("Course", courseBox),
                new HBox(12, fieldBox("Date", datePicker), fieldBox("Status", statusBox)),
                hint, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(520);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            Student student = studentBox.getValue();
            Course course = courseBox.getValue();
            LocalDate date = datePicker.getValue();
            AttendanceStatus status = statusBox.getValue();
            if (student == null || course == null || date == null || status == null) {
                showError(error, "Choose a student, course, date and status.");
                event.consume();
                return;
            }
            try {
                boolean changed = attendanceService.mark(student.id(), course.id(), date, status, "Admin");
                if (changed) {
                    shell.toast("Attendance saved for " + student.fullname() + " · " + course.courseCode() + ".");
                } else {
                    shell.toastInfo(student.fullname() + " already has that status for this date.");
                }
                loadData();
            } catch (ValidationException e) {
                showError(error, e.getMessage());
                event.consume();
            } catch (Exception e) {
                showError(error, "Could not save attendance: " + e.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Opens the QR check-in dialog for scanning student passes. */
    private void openQrDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("QR backup check-in");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Mark present", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        Label title = new Label("Validate a student's QR pass");
        title.getStyleClass().add("section-title");
        Label copy = new Label("Paste the token from a student's QR backup pass. Passes are signed and "
                + "valid only for today.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);

        TextArea tokenArea = new TextArea();
        tokenArea.setWrapText(true);
        tokenArea.setPrefRowCount(3);
        tokenArea.setPromptText("SCA1|studentId|courseId|date|nonce|signature");
        tokenArea.getStyleClass().add("form-input");

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(10, title, copy, tokenArea, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(540);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                QrService.QrPayload payload = QrService.validate(tokenArea.getText());
                Optional<Student> student = studentDAO.findById(payload.studentId());
                Optional<Course> course = courseDAO.findById(payload.courseId());
                if (student.isEmpty() || course.isEmpty()) {
                    showError(error, "The student or course on this pass no longer exists.");
                    event.consume();
                    return;
                }
                boolean changed = attendanceService.mark(student.get().id(), course.get().id(),
                        payload.date(), AttendanceStatus.PRESENT, "QR Backup");
                if (changed) {
                    shell.toast(student.get().fullname() + " marked present for "
                            + course.get().courseCode() + " via QR.");
                } else {
                    shell.toastInfo(student.get().fullname() + " is already marked for that class.");
                }
                loadData();
            } catch (ValidationException e) {
                showError(error, e.getMessage());
                event.consume();
            } catch (Exception e) {
                showError(error, "Could not process the QR pass: " + e.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Builds a labelled filter/form field. */
    private VBox fieldBox(String label, javafx.scene.control.Control control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, fieldLabel, control);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Shows an inline dialog error. */
    private void showError(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }

    /** Deletes an attendance record after confirmation. */
    private void removeRecord(AdminAttendanceRow row) {
        boolean confirmed = Ui.confirm(shell.window(), "Remove this attendance record?",
                row.studentName() + " · " + row.courseCode() + " · " + row.date()
                        + ". This only deletes the attendance entry and cannot be undone.",
                "Remove record");
        if (!confirmed) {
            return;
        }
        try {
            attendanceDAO.delete(row.attendanceId());
            shell.toast("Attendance record removed.");
            loadData();
        } catch (Exception e) {
            shell.toastError("Could not remove the record: " + e.getMessage());
        }
    }
}
