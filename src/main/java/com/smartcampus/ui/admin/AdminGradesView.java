package com.smartcampus.ui.admin;

import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AdminGradeRow;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.service.GpaService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.Ui;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.List;

/**
 * Grade administration: inspect every recorded result, correct scores and add
 * results for registered students.
 */
public class AdminGradesView extends VBox {

    private final AppShell shell;
    private final GradeDAO gradeDAO = new GradeDAO();
    private final StudentDAO studentDAO = new StudentDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();

    private final TableView<AdminGradeRow> table = new TableView<>();
    private final TextField searchField = Ui.searchField("Search student, matric number or course code…");
    private final Label countBadge = Ui.badge("0 results", "badge-info");

    /** Builds the admin grade book page. */
    public AdminGradesView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildTableCard());
        configureTable();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadData());
        loadData();
    }

    /** Page title with record-grade and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label("Grade records");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Every score, grade point and CGPA component on campus.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button record = Ui.primary("Record result", Icons.PLUS);
        record.setOnAction(event -> openRecordDialog());
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(10, text, spacer, countBadge, refresh, record);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Search toolbar and grade table card. */
    private VBox buildTableCard() {
        HBox toolbar = new HBox(10, searchField);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        searchField.setPrefWidth(380);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        toolbar.getStyleClass().add("table-toolbar");
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPrefHeight(560);
        VBox card = Ui.card(12, toolbar, table);
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    /** Defines grade columns and row actions. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No results match this search."));

        TableColumn<AdminGradeRow, String> student = new TableColumn<>("STUDENT");
        student.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().studentName()));
        student.setMinWidth(150);

        TableColumn<AdminGradeRow, String> matric = new TableColumn<>("MATRIC NO");
        matric.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().matricNo()));
        matric.setMinWidth(100);

        TableColumn<AdminGradeRow, String> course = new TableColumn<>("COURSE");
        course.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().courseCode() + " · " + data.getValue().courseTitle()));
        course.setMinWidth(190);

        TableColumn<AdminGradeRow, String> session = new TableColumn<>("SESSION");
        session.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().semesterLabel()));
        session.setMinWidth(120);

        TableColumn<AdminGradeRow, String> units = new TableColumn<>("UNITS");
        units.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().creditUnit())));
        units.setMinWidth(50);
        units.setMaxWidth(64);

        TableColumn<AdminGradeRow, String> score = new TableColumn<>("SCORE");
        score.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                scoreLabel(data.getValue().score())));
        score.setMinWidth(56);
        score.setMaxWidth(70);

        TableColumn<AdminGradeRow, String> grade = new TableColumn<>("GRADE");
        grade.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().grade()));
        grade.setMinWidth(58);
        grade.setMaxWidth(72);
        grade.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty || value == null ? null : Ui.badge(value, switch (value) {
                    case "A" -> "badge-success";
                    case "B" -> "badge-info";
                    case "C" -> "badge-muted";
                    case "D", "E" -> "badge-warning";
                    default -> "badge-danger";
                }));
            }
        });

        TableColumn<AdminGradeRow, String> points = new TableColumn<>("POINTS");
        points.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().gradePoint())));
        points.setMinWidth(56);
        points.setMaxWidth(70);

        TableColumn<AdminGradeRow, AdminGradeRow> actions = new TableColumn<>("ACTIONS");
        actions.setSortable(false);
        actions.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actions.setCellFactory(column -> new TableCell<>() {
            private final Button edit = Ui.link("Edit");
            private final Button delete = Ui.link("Delete");
            private final HBox box = new HBox(12, edit, delete);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                delete.setStyle("-fx-text-fill: #B91C1C;");
                edit.setOnAction(event -> {
                    AdminGradeRow row = getItem();
                    if (row != null) {
                        openEditDialog(row);
                    }
                });
                delete.setOnAction(event -> {
                    AdminGradeRow row = getItem();
                    if (row != null) {
                        deleteGrade(row);
                    }
                });
            }

            @Override
            protected void updateItem(AdminGradeRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : box);
            }
        });
        actions.setMinWidth(106);
        actions.setMaxWidth(132);

        table.getColumns().addAll(student, matric, course, session, units, score, grade, points, actions);
    }

    /** Reloads grades using the current search text. */
    private void loadData() {
        try {
            List<AdminGradeRow> rows = gradeDAO.findAll(searchField.getText());
            table.setItems(FXCollections.observableArrayList(rows));
            countBadge.setText(rows.size() + (rows.size() == 1 ? " result" : " results"));
        } catch (Exception e) {
            shell.toastError("Could not load grades: " + e.getMessage());
        }
    }

    /** Opens the edit dialog for an existing grade row. */
    private void openEditDialog(AdminGradeRow row) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Update result");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Save result", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        Label student = new Label(row.studentName() + " · " + row.matricNo());
        student.getStyleClass().add("section-title");
        Label course = new Label(row.courseCode() + " · " + row.courseTitle());
        course.getStyleClass().add("muted");
        course.setWrapText(true);

        TextField scoreField = new TextField(scoreLabel(row.score()));
        scoreField.getStyleClass().add("form-input");
        scoreField.setPromptText("0 – 100");
        Label preview = new Label();
        preview.getStyleClass().add("muted");
        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(10, student, course,
                new Label("Score (0 – 100)"), scoreField, preview, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(430);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        Runnable validate = () -> {
            String text = scoreField.getText() == null ? "" : scoreField.getText().trim();
            if (text.isEmpty()) {
                preview.setText("Enter a score between 0 and 100.");
                saveButton.setDisable(true);
                return;
            }
            try {
                double score = Double.parseDouble(text);
                if (score < 0 || score > 100) {
                    throw new NumberFormatException();
                }
                String grade = GpaService.gradeFor(score);
                int points = GpaService.gradePointFor(score);
                preview.setText("Grade " + grade + " · " + points + " grade points");
                saveButton.setDisable(false);
            } catch (NumberFormatException e) {
                preview.setText("Scores must be numbers from 0 to 100.");
                saveButton.setDisable(true);
            }
        };
        scoreField.textProperty().addListener((obs, oldValue, newValue) -> validate.run());
        validate.run();

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                double score = Double.parseDouble(scoreField.getText().trim());
                String grade = GpaService.gradeFor(score);
                int points = GpaService.gradePointFor(score);
                gradeDAO.update(row.gradeId(), score, grade, points);
                shell.toast("Result updated: " + row.courseCode() + " · " + grade + " (" + points + ").");
                loadData();
            } catch (Exception e) {
                error.setText("Could not update the result: " + e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Opens the dialog for recording a new grade. */
    private void openRecordDialog() {
        List<Student> students;
        List<Course> courses;
        try {
            students = studentDAO.findAll(null);
            courses = courseDAO.findAll();
        } catch (Exception e) {
            shell.toastError("Could not load students and courses: " + e.getMessage());
            return;
        }
        if (students.isEmpty()) {
            shell.toastError("No students are registered yet.");
            return;
        }
        if (courses.isEmpty()) {
            shell.toastError("Create courses before recording results.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Record a result");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Save result", ButtonBar.ButtonData.OK_DONE);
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

        TextField scoreField = new TextField();
        scoreField.setPromptText("0 – 100");
        scoreField.getStyleClass().add("form-input");
        Label preview = new Label("Enter a score between 0 and 100.");
        preview.getStyleClass().add("muted");
        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(12,
                fieldBox("Student", studentBox),
                fieldBox("Course", courseBox),
                fieldBox("Score (0 – 100)", scoreField),
                preview, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(500);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        Runnable validate = () -> {
            String text = scoreField.getText() == null ? "" : scoreField.getText().trim();
            if (text.isEmpty()) {
                preview.setText("Enter a score between 0 and 100.");
                saveButton.setDisable(true);
                return;
            }
            try {
                double score = Double.parseDouble(text);
                if (score < 0 || score > 100) {
                    throw new NumberFormatException();
                }
                preview.setText("Grade " + GpaService.gradeFor(score) + " · "
                        + GpaService.gradePointFor(score) + " grade points");
                saveButton.setDisable(false);
            } catch (NumberFormatException e) {
                preview.setText("Scores must be numbers from 0 to 100.");
                saveButton.setDisable(true);
            }
        };
        scoreField.textProperty().addListener((obs, oldValue, newValue) -> validate.run());
        validate.run();

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            Student student = studentBox.getValue();
            Course course = courseBox.getValue();
            if (student == null || course == null) {
                error.setText("Choose a student and a course.");
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
                return;
            }
            try {
                if (!registrationDAO.isRegistered(student.id(), course.id())) {
                    error.setText(student.fullname() + " is not registered for " + course.courseCode()
                            + ". Register the course before recording a result.");
                    error.setVisible(true);
                    error.setManaged(true);
                    event.consume();
                    return;
                }
                double score = Double.parseDouble(scoreField.getText().trim());
                String grade = GpaService.gradeFor(score);
                int points = GpaService.gradePointFor(score);
                gradeDAO.save(student.id(), course.id(), score, grade, points);
                shell.toast("Result saved: " + student.fullname() + " · " + course.courseCode()
                        + " · " + grade + ".");
                loadData();
            } catch (Exception e) {
                error.setText("Could not save the result: " + e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Builds a labelled form field. */
    private VBox fieldBox(String label, Node control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        VBox box = new VBox(6, fieldLabel, control);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Deletes a grade after confirmation. */
    private void deleteGrade(AdminGradeRow row) {
        boolean confirmed = Ui.confirm(shell.window(), "Delete this result?",
                row.studentName() + " · " + row.courseCode() + " · " + row.grade()
                        + " (" + scoreLabel(row.score()) + "). This cannot be undone.",
                "Delete result");
        if (!confirmed) {
            return;
        }
        try {
            gradeDAO.delete(row.gradeId());
            shell.toast("Result deleted.");
            loadData();
        } catch (Exception e) {
            shell.toastError("Could not delete the result: " + e.getMessage());
        }
    }

    /** Formats a numeric score without a trailing {@code .0}. */
    private String scoreLabel(double score) {
        if (score == Math.rint(score)) {
            return String.valueOf((int) score);
        }
        return String.format("%.1f", score);
    }
}
