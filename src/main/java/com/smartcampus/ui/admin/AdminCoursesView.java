package com.smartcampus.ui.admin;

import com.smartcampus.dao.CourseDAO;
import com.smartcampus.model.Course;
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
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/**
 * Course catalogue management: create, edit, search and delete courses.
 */
public class AdminCoursesView extends VBox {

    private final AppShell shell;
    private final CourseDAO courseDAO = new CourseDAO();

    private final TableView<Course> table = new TableView<>();
    private final TextField searchField = Ui.searchField("Search course code, title or department…");
    private final Label countBadge = Ui.badge("0 courses", "badge-info");

    /** Builds the course management page. */
    public AdminCoursesView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildTableCard());
        configureTable();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadData());
        loadData();
    }

    /** Page title with add-course and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label("Course catalogue");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Create courses, update credit units and keep semesters organised.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button create = Ui.primary("New course", Icons.PLUS);
        create.setOnAction(event -> openCourseDialog(null));
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, countBadge, refresh, create);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Search toolbar and course table card. */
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

    /** Defines course columns and row actions. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No courses match this search."));

        TableColumn<Course, String> code = new TableColumn<>("CODE");
        code.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseCode()));
        code.setMinWidth(80);

        TableColumn<Course, String> title = new TableColumn<>("COURSE TITLE");
        title.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseTitle()));
        title.setMinWidth(210);

        TableColumn<Course, String> units = new TableColumn<>("UNITS");
        units.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().creditUnit())));
        units.setMinWidth(58);
        units.setMaxWidth(72);

        TableColumn<Course, String> department = new TableColumn<>("DEPARTMENT");
        department.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().department()));
        department.setMinWidth(140);

        TableColumn<Course, String> level = new TableColumn<>("LEVEL");
        level.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().levelLabel()));
        level.setMinWidth(76);
        level.setMaxWidth(96);

        TableColumn<Course, String> semester = new TableColumn<>("SEMESTER");
        semester.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().semester() + " · " + data.getValue().academicSession()));
        semester.setMinWidth(130);

        TableColumn<Course, Course> actions = new TableColumn<>("ACTIONS");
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
                    Course course = getItem();
                    if (course != null) {
                        openCourseDialog(course);
                    }
                });
                delete.setOnAction(event -> {
                    Course course = getItem();
                    if (course != null) {
                        deleteCourse(course);
                    }
                });
            }

            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                setGraphic(empty || course == null ? null : box);
            }
        });
        actions.setMinWidth(110);
        actions.setMaxWidth(136);

        table.getColumns().addAll(code, title, units, department, level, semester, actions);
    }

    /** Reloads the catalogue using the current search text. */
    private void loadData() {
        try {
            List<Course> courses = courseDAO.findAll(searchField.getText());
            table.setItems(FXCollections.observableArrayList(courses));
            countBadge.setText(courses.size() + (courses.size() == 1 ? " course" : " courses"));
        } catch (Exception e) {
            shell.toastError("Could not load courses: " + e.getMessage());
        }
    }

    /** Opens the add/edit course form; {@code existing} is null when adding. */
    private void openCourseDialog(Course existing) {
        boolean editing = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit course" : "Create course");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType(editing ? "Save changes" : "Create course",
                ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        TextField codeField = new TextField(editing ? existing.courseCode() : "");
        codeField.setPromptText("e.g. CSC201");
        TextField titleField = new TextField(editing ? existing.courseTitle() : "");
        titleField.setPromptText("e.g. Object-Oriented Programming");

        ComboBox<Integer> unitsBox = new ComboBox<>();
        unitsBox.getItems().setAll(1, 2, 3, 4, 5, 6);
        unitsBox.setValue(editing ? existing.creditUnit() : 3);
        unitsBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> departmentBox = new ComboBox<>();
        departmentBox.setEditable(true);
        departmentBox.getItems().setAll("Computer Science", "Software Engineering", "Cyber Security",
                "Mathematics", "Statistics", "Physics", "General Studies");
        departmentBox.setValue(editing ? existing.department() : "Computer Science");
        departmentBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Integer> levelBox = new ComboBox<>();
        levelBox.getItems().setAll(100, 200, 300, 400, 500);
        levelBox.setValue(editing ? existing.level() : 100);
        levelBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> semesterBox = new ComboBox<>();
        semesterBox.getItems().setAll("First", "Second");
        semesterBox.setValue(editing ? existing.semester() : "First");
        semesterBox.setMaxWidth(Double.MAX_VALUE);

        TextField sessionField = new TextField(
                editing ? existing.academicSession() : "2025/2026");
        sessionField.setPromptText("e.g. 2025/2026");

        for (TextField field : List.of(codeField, titleField, sessionField)) {
            field.getStyleClass().add("form-input");
        }
        for (ComboBox<?> box : List.<ComboBox<?>>of(unitsBox, departmentBox, levelBox, semesterBox)) {
            box.getStyleClass().add("form-combo");
        }

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        HBox codeRow = new HBox(12, fieldBox("Course code", codeField),
                fieldBox("Credit units", unitsBox));
        HBox titleRow = new HBox(12, fieldBox("Course title", titleField));
        HBox departmentRow = new HBox(12, fieldBox("Department", departmentBox),
                fieldBox("Level", levelBox));
        HBox semesterRow = new HBox(12, fieldBox("Semester", semesterBox),
                fieldBox("Academic session", sessionField));

        VBox content = new VBox(12, codeRow, titleRow, departmentRow, semesterRow, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(560);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            String code = codeField.getText() == null ? "" : codeField.getText().trim().toUpperCase();
            String title = titleField.getText() == null ? "" : titleField.getText().trim();
            String department = departmentBox.getEditor().getText();
            if (department == null || department.isBlank()) {
                department = departmentBox.getValue();
            }
            Integer units = unitsBox.getValue();
            Integer level = levelBox.getValue();
            String semester = semesterBox.getValue();
            String session = sessionField.getText() == null ? "" : sessionField.getText().trim();

            String validation = validate(code, title, department, units, level, semester, session);
            if (validation != null) {
                error.setText(validation);
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
                return;
            }
            try {
                Optional<Course> clash = courseDAO.findByCode(code);
                if (clash.isPresent() && (!editing || clash.get().id() != existing.id())) {
                    error.setText("A course with the code " + code + " already exists.");
                    error.setVisible(true);
                    error.setManaged(true);
                    event.consume();
                    return;
                }
                Course course = new Course(editing ? existing.id() : 0, code, title, units,
                        department, level, semester, session);
                if (editing) {
                    courseDAO.update(course);
                    shell.toast(code + " updated.");
                } else {
                    courseDAO.create(course);
                    shell.toast(code + " added to the catalogue.");
                }
                loadData();
            } catch (Exception e) {
                error.setText("Could not save the course: " + e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Validates the course form and returns an error message, or null when valid. */
    private String validate(String code, String title, String department, Integer units,
                            Integer level, String semester, String session) {
        if (!code.matches("[A-Z0-9-]{3,16}")) {
            return "Course code must be 3-16 letters, digits or hyphens (for example CSC201).";
        }
        if (title.length() < 3) {
            return "Enter the course title (at least 3 characters).";
        }
        if (units == null || units < 1 || units > 6) {
            return "Credit units must be between 1 and 6.";
        }
        if (department == null || department.isBlank()) {
            return "Choose or type a department.";
        }
        if (level == null || level < 100 || level > 500 || level % 100 != 0) {
            return "Choose a valid level.";
        }
        if (semester == null || semester.isBlank()) {
            return "Choose the semester.";
        }
        if (!session.matches("\\d{4}/\\d{4}")) {
            return "Academic session must look like 2025/2026.";
        }
        return null;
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

    /** Deletes a course after confirmation. */
    private void deleteCourse(Course course) {
        boolean confirmed = Ui.confirm(shell.window(), "Delete " + course.courseCode() + "?",
                "This removes the course and every registration, grade and attendance record linked "
                        + "to it. This cannot be undone.",
                "Delete course");
        if (!confirmed) {
            return;
        }
        try {
            courseDAO.delete(course.id());
            shell.toast(course.courseCode() + " deleted.");
            loadData();
        } catch (Exception e) {
            shell.toastError("Could not delete the course: " + e.getMessage());
        }
    }
}
