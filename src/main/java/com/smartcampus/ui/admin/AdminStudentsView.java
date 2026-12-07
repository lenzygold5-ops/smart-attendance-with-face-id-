package com.smartcampus.ui.admin;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.FaceDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.FaceData;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.Student;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.AuthService;
import com.smartcampus.service.GpaService;
import com.smartcampus.util.PasswordUtil;
import com.smartcampus.ui.FaceEnrollmentDialog;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.Ui;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.io.File;

/**
 * Administrator student directory with search, profile preview and deletion.
 */
public class AdminStudentsView extends VBox {

    private final AppShell shell;
    private final StudentDAO studentDAO = new StudentDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();
    private final AuthService authService = new AuthService();

    private final TableView<Student> table = new TableView<>();
    private final TextField searchField = Ui.searchField("Search name, matric number, email or department…");
    private final Label countBadge = Ui.badge("0 students", "badge-info");

    /** Builds the student management page. */
    public AdminStudentsView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildTableCard());
        configureTable();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadData());
        loadData();
    }

    /** Page title with add-student and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label("Student directory");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Every registered student, with a quick academic profile.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        Button create = Ui.primary("New student", Icons.PLUS);
        create.setOnAction(event -> openStudentDialog(null));
        HBox header = new HBox(12, text, spacer, countBadge, refresh, create);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Search toolbar and student table card. */
    private VBox buildTableCard() {
        HBox toolbar = new HBox(10, searchField);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        searchField.setPrefWidth(360);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        toolbar.getStyleClass().add("table-toolbar");
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPrefHeight(560);
        VBox card = Ui.card(12, toolbar, table);
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    /** Defines student columns and row action buttons. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No students match this search."));

        TableColumn<Student, String> matric = new TableColumn<>("MATRIC NO");
        matric.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().matricNo()));
        matric.setMinWidth(110);

        TableColumn<Student, String> name = new TableColumn<>("FULL NAME");
        name.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().fullname()));
        name.setMinWidth(170);

        TableColumn<Student, String> email = new TableColumn<>("EMAIL");
        email.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().email()));
        email.setMinWidth(190);

        TableColumn<Student, String> department = new TableColumn<>("DEPARTMENT");
        department.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().department()));
        department.setMinWidth(150);

        TableColumn<Student, String> level = new TableColumn<>("LEVEL");
        level.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().levelLabel()));
        level.setMinWidth(80);
        level.setMaxWidth(100);

        TableColumn<Student, String> joined = new TableColumn<>("JOINED");
        joined.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().createdAt() == null ? "—"
                        : data.getValue().createdAt().format(DateTimeFormatter.ofPattern("d MMM yyyy"))));
        joined.setMinWidth(100);
        joined.setMaxWidth(130);

        TableColumn<Student, Student> actions = new TableColumn<>("ACTIONS");
        actions.setSortable(false);
        actions.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actions.setCellFactory(column -> new TableCell<>() {
            private final Button edit = Ui.link("Edit");
            private final Button view = Ui.link("View");
            private final Button delete = Ui.link("Delete");
            private final HBox box = new HBox(12, edit, view, delete);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                delete.setStyle("-fx-text-fill: #B91C1C;");
                edit.setOnAction(event -> {
                    Student student = getItem();
                    if (student != null) {
                        openStudentDialog(student);
                    }
                });
                view.setOnAction(event -> {
                    Student student = getItem();
                    if (student != null) {
                        openProfile(student);
                    }
                });
                delete.setOnAction(event -> {
                    Student student = getItem();
                    if (student != null) {
                        deleteStudent(student);
                    }
                });
            }

            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                setGraphic(empty || student == null ? null : box);
            }
        });
        actions.setMinWidth(180);
        actions.setMaxWidth(220);

        table.getColumns().addAll(matric, name, email, department, level, joined, actions);
        table.setRowFactory(ignored -> {
            TableRow<Student> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openProfile(row.getItem());
                }
            });
            return row;
        });
    }

    /** Reloads students using the current search text. */
    private void loadData() {
        try {
            List<Student> students = studentDAO.findAll(searchField.getText());
            table.setItems(FXCollections.observableArrayList(students));
            countBadge.setText(students.size() + (students.size() == 1 ? " student" : " students"));
        } catch (Exception e) {
            shell.toastError("Could not load students: " + e.getMessage());
        }
    }

    /** Opens the student profile with grades, attendance and photo. */
    private void openProfile(Student student) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Student profile");
        dialog.initOwner(shell.window());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Ui.styleDialog(dialog);

        Label name = new Label(student.fullname());
        name.getStyleClass().add("section-title");
        name.setStyle("-fx-font-size: 19px;");
        Label meta = new Label(student.matricNo() + "  ·  " + student.department() + "  ·  "
                + student.levelLabel() + "  ·  " + student.email());
        meta.getStyleClass().add("muted");
        meta.setWrapText(true);
        VBox heading = new VBox(4, name, meta);

        Label loading = Ui.muted("Loading academic profile…");
        VBox body = new VBox(14, heading, loading);
        body.setPadding(new Insets(10, 4, 4, 4));
        body.setPrefWidth(620);

        ImageView photo = new ImageView();
        photo.setPreserveRatio(true);
        photo.setFitWidth(150);
        photo.setFitHeight(200);
        photo.setSmooth(true);
        photo.setVisible(false);

        dialog.getDialogPane().setContent(body);

        FaceDAO faceDAO = new FaceDAO();
        try {
            List<FaceData> faces = faceDAO.findByStudent(student.id());
            if (faces != null && !faces.isEmpty() && faces.get(0).imagePath() != null) {
                Image image = new Image(new File(faces.get(0).imagePath()).toURI().toString());
                photo.setImage(image);
                photo.setVisible(true);
            }
        } catch (Exception ignored) {
            // Face images are optional in the profile view.
        }

        VBox content = new VBox(14, photo, heading, loading);
        content.setPadding(new Insets(10, 4, 4, 4));
        content.setPrefWidth(620);
        dialog.getDialogPane().setContent(content);
        dialog.show();

        try {
            List<GradeRecord> grades = gradeDAO.findByStudent(student.id());
            List<AttendanceSummary> summaries = attendanceDAO.summariesForStudent(student.id());
            GpaService.GpaResult cgpa = GpaService.calculate(grades);
            AttendanceService.Overall overall = AttendanceService.overall(summaries);
            int courses = registrationDAO.countForStudent(student.id());
            int units = registrationDAO.registeredUnits(student.id());

            HBox stats = new HBox(10,
                    miniStat("CGPA", cgpa.hasGrades() ? cgpa.gpaLabel() : "—",
                            cgpa.hasGrades() ? cgpa.classification() : "No results"),
                    miniStat("Attendance", overall.total() > 0 ? overall.percentageLabel() : "—",
                            overall.total() > 0 ? overall.attended() + " / " + overall.total() + " classes"
                                    : "No classes"),
                    miniStat("Registered", String.valueOf(courses), units + " credit units")
            );

            Label resultsTitle = Ui.sectionTitle("Results");
            VBox results = new VBox(0);
            if (grades.isEmpty()) {
                results.getChildren().add(Ui.muted("No results recorded yet."));
            } else {
                for (GradeRecord grade : grades) {
                    Label code = new Label(grade.courseCode());
                    code.getStyleClass().add("stat-label");
                    Label title = new Label(grade.courseTitle());
                    title.getStyleClass().add("muted");
                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    Label score = new Label(grade.scoreLabel() + " · ");
                    score.getStyleClass().add("muted");
                    HBox row = new HBox(8, code, title, spacer, score, Ui.badge(grade.grade(),
                            grade.grade().equals("A") ? "badge-success"
                                    : grade.grade().equals("F") ? "badge-danger" : "badge-info"));
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.getStyleClass().add("list-row");
                    results.getChildren().add(row);
                }
            }

            Label attendanceTitle = Ui.sectionTitle("Attendance");
            VBox attendance = new VBox(0);
            if (summaries.isEmpty()) {
                attendance.getChildren().add(Ui.muted("No attendance recorded yet."));
            } else {
                for (AttendanceSummary summary : summaries) {
                    Label code = new Label(summary.courseCode());
                    code.getStyleClass().add("stat-label");
                    Label detail = new Label(summary.attended() + " of " + summary.total() + " classes");
                    detail.getStyleClass().add("muted");
                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    Label percent = new Label(summary.percentageLabel());
                    percent.getStyleClass().add("stat-label");
                    percent.setStyle("-fx-text-fill: " + (summary.percentage() >= 75 ? "#047857" : "#B45309") + ";");
                    HBox row = new HBox(8, code, detail, spacer, percent);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.getStyleClass().add("list-row");
                    attendance.getChildren().add(row);
                }
            }

            content.getChildren().setAll(photo, heading, stats, resultsTitle, results, attendanceTitle, attendance);
        } catch (Exception e) {
            content.getChildren().setAll(photo, heading,
                    new Label("Could not load this profile: " + e.getMessage()));
        }
    }

    /** Small labelled stat used inside the profile dialog. */
    private VBox miniStat(String label, String value, String hint) {
        Label labelNode = new Label(label.toUpperCase());
        labelNode.getStyleClass().add("stat-label");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("section-title");
        valueNode.setStyle("-fx-font-size: 18px;");
        Label hintNode = new Label(hint);
        hintNode.getStyleClass().add("muted");
        VBox box = new VBox(3, labelNode, valueNode, hintNode);
        box.getStyleClass().add("hint-box");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    /** Opens the add/edit student form; {@code existing} is null when adding. */
    private void openStudentDialog(Student existing) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add student" : "Edit student");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType(existing == null ? "Create student" : "Save changes",
                ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        TextField fullNameField = new TextField(existing == null ? "" : existing.fullname());
        TextField matricField = new TextField(existing == null ? "" : existing.matricNo());
        TextField emailField = new TextField(existing == null ? "" : existing.email());
        TextField departmentField = new TextField(existing == null ? "Computer Science" : existing.department());
        ComboBox<Integer> levelBox = new ComboBox<>();
        levelBox.getItems().addAll(100, 200, 300, 400, 500);
        levelBox.setValue(existing == null ? 100 : existing.level());
        levelBox.getStyleClass().add("form-combo");
        levelBox.setMaxWidth(Double.MAX_VALUE);
        levelBox.setPrefHeight(42);

        PasswordField passwordField = new PasswordField();
        PasswordField confirmField = new PasswordField();
        passwordField.setPromptText(existing == null ? "At least 6 characters" : "Leave blank to keep current");
        confirmField.setPromptText(existing == null ? "Repeat the password" : "Leave blank to keep current");
        passwordField.setMaxWidth(Double.MAX_VALUE);
        confirmField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setPrefHeight(42);
        confirmField.setPrefHeight(42);

        for (TextField field : List.of(fullNameField, matricField, emailField, departmentField)) {
            field.getStyleClass().add("form-input");
        }
        for (PasswordField field : List.of(passwordField, confirmField)) {
            field.getStyleClass().add("form-input");
        }

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        HBox nameRow = new HBox(12, fieldBox("Full name", fullNameField), fieldBox("Matric number", matricField));
        HBox accountRow = new HBox(12, fieldBox("Email address", emailField),
                fieldBox("Department", departmentField));
        HBox levelRow = new HBox(12, fieldBox("Level", levelBox));
        HBox passwordRow = existing == null
                ? new HBox(12, fieldBox("Password", passwordField), fieldBox("Confirm password", confirmField))
                : new HBox();
        VBox content = new VBox(12, nameRow, accountRow, levelRow, passwordRow, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(620);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        final Student[] createdRef = new Student[1];
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                if (existing == null) {
                    createdRef[0] = authService.register(
                            fullNameField.getText(), matricField.getText(), emailField.getText(),
                            departmentField.getText(), levelBox.getValue(), passwordField.getText(),
                            confirmField.getText());
                } else {
                    if (fullNameField.getText().trim().length() < 3) {
                        throw new com.smartcampus.util.ValidationException("Enter the student's full name.");
                    }
                    if (!passwordField.getText().isBlank()) {
                        if (!passwordField.getText().equals(confirmField.getText())) {
                            throw new com.smartcampus.util.ValidationException("Passwords do not match.");
                        }
                        studentDAO.updatePassword(existing.id(), PasswordUtil.hash(passwordField.getText()));
                    }
                    studentDAO.updateProfile(existing.id(), fullNameField.getText().trim(),
                            emailField.getText().trim(), departmentField.getText().trim(), levelBox.getValue());
                }
            } catch (Exception e) {
                error.setText(e.getMessage() == null ? "Could not save the student." : e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
        if (createdRef[0] != null) {
            loadData();
            shell.toast("Student " + createdRef[0].fullname() + " was created.");
            new FaceEnrollmentDialog(shell.window(), SubjectType.STUDENT, createdRef[0].id(),
                    createdRef[0].fullname(), 5).showAndWait();
        } else if (existing != null) {
            loadData();
            shell.toast("Student " + existing.fullname() + " was updated.");
        }
    }

    /** Builds a labelled form field. */
    private VBox fieldBox(String label, javafx.scene.control.Control control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, fieldLabel, control);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Deletes a student and their dependent records after confirmation. */
    private void deleteStudent(Student student) {
        boolean confirmed = Ui.confirm(shell.window(), "Delete " + student.fullname() + "?",
                "This permanently removes the student and every related record — registrations, "
                        + "grades, attendance and face samples. This cannot be undone.",
                "Delete student");
        if (!confirmed) {
            return;
        }
        try {
            studentDAO.delete(student.id());
            shell.toast(student.fullname() + " was deleted.");
            loadData();
        } catch (Exception e) {
            shell.toastError("Could not delete the student: " + e.getMessage());
        }
    }
}
