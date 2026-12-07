package com.smartcampus.ui;

import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.util.Session;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Student course registration page.
 * Browse/search the catalogue, register or drop courses and enforce the
 * per-semester credit-unit limit.
 */
public class CoursesView extends VBox {

    private static final int MAX_UNITS = 24;

    private final AppShell shell;
    private final Student student;
    private final CourseDAO courseDAO = new CourseDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();
    private final GradeDAO gradeDAO = new GradeDAO();

    private final TableView<Course> availableTable = new TableView<>();
    private final TableView<Course> registeredTable = new TableView<>();
    private final TextField searchField = Ui.searchField("Search course code or title…");
    private final ComboBox<String> departmentFilter = new ComboBox<>();
    private final Label unitsValue = new Label("0 / 24 units");
    private final ProgressBar unitsBar = new ProgressBar(0);
    private final Label registeredCount = new Label();
    private final Label availableCount = new Label();

    private List<Course> allCourses = List.of();
    private List<Course> availableCourses = List.of();
    private int currentUnits;

    /** Builds the course registration page for the signed-in student. */
    public CoursesView(AppShell shell) {
        this.shell = shell;
        this.student = Session.student();
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildUnitCard(), buildTables());
        configureTables();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> filterCourses());
        departmentFilter.valueProperty().addListener((obs, oldValue, newValue) -> filterCourses());
        loadData();
    }

    /** Page title and refresh action. */
    private HBox buildHeader() {
        Label title = new Label("Plan your semester");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Courses are filtered for " + student.levelLabel()
                + " · First Semester. You can register up to " + MAX_UNITS + " units.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, refresh);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Credit-unit progress card with the 24-unit cap. */
    private VBox buildUnitCard() {
        Label label = new Label("COURSE LOAD");
        label.getStyleClass().add("stat-label");
        unitsValue.getStyleClass().add("section-title");
        Label hint = new Label("Units are counted from your registered courses.");
        hint.getStyleClass().add("muted");
        VBox left = new VBox(3, label, unitsValue, hint);

        unitsBar.setPrefWidth(240);
        unitsBar.setMaxWidth(240);
        unitsBar.getStyleClass().add("progress-success");
        unitsBar.setProgress(0);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label max = new Label("Maximum " + MAX_UNITS + " units");
        max.getStyleClass().add("muted");
        VBox right = new VBox(6, max, unitsBar);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox content = new HBox(16, left, spacer, right);
        content.setAlignment(Pos.CENTER_LEFT);
        return Ui.card(content);
    }

    /** Side-by-side available and registered course tables. */
    private HBox buildTables() {
        VBox availableCard = new VBox(12);
        availableCard.getStyleClass().add("card");
        HBox availableHeader = new HBox(10);
        Label availableTitle = Ui.sectionTitle("Available courses");
        availableCount.getStyleClass().add("badge");
        availableCount.getStyleClass().add("badge-muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        availableHeader.getChildren().addAll(availableTitle, availableCount, spacer, searchField);
        availableHeader.setAlignment(Pos.CENTER_LEFT);
        searchField.setPrefWidth(240);

        departmentFilter.getStyleClass().add("form-combo");
        departmentFilter.setPrefWidth(170);
        departmentFilter.setPromptText("All departments");
        HBox filters = new HBox(8, departmentFilter);
        filters.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(availableTable, Priority.ALWAYS);
        availableTable.setPrefHeight(480);
        availableCard.getChildren().addAll(availableHeader, filters, availableTable);
        HBox.setHgrow(availableCard, Priority.ALWAYS);
        availableCard.setMaxWidth(Double.MAX_VALUE);

        VBox registeredCard = new VBox(12);
        registeredCard.getStyleClass().add("card");
        Label registeredTitle = Ui.sectionTitle("My registered courses");
        registeredCount.getStyleClass().addAll("badge", "badge-info");
        HBox regHeader = new HBox(8, registeredTitle, registeredCount);
        regHeader.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(registeredTable, Priority.ALWAYS);
        registeredTable.setPrefHeight(480);
        registeredCard.getChildren().addAll(regHeader, registeredTable);
        registeredCard.setPrefWidth(390);
        registeredCard.setMinWidth(340);

        HBox columns = new HBox(20, availableCard, registeredCard);
        return columns;
    }

    /** Configures columns and action buttons for both tables. */
    private void configureTables() {
        availableTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        registeredTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        availableTable.setPlaceholder(new Label("No courses match this level or filter."));
        registeredTable.setPlaceholder(new Label("You have not registered any courses yet."));

        TableColumn<Course, String> code = new TableColumn<>("CODE");
        code.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseCode()));
        code.setMinWidth(74);
        TableColumn<Course, String> title = new TableColumn<>("COURSE TITLE");
        title.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseTitle()));
        title.setMinWidth(160);
        TableColumn<Course, String> units = new TableColumn<>("UNITS");
        units.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(String.valueOf(data.getValue().creditUnit())));
        units.setMinWidth(52);
        units.setMaxWidth(70);
        TableColumn<Course, String> semester = new TableColumn<>("SEMESTER");
        semester.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().semester()));
        semester.setMinWidth(80);
        semester.setMaxWidth(120);
        TableColumn<Course, Course> action = actionColumn("Register", this::registerCourse, false);
        action.setMinWidth(88);
        action.setMaxWidth(100);
        availableTable.getColumns().addAll(code, title, units, semester, action);

        TableColumn<Course, String> regCode = new TableColumn<>("CODE");
        regCode.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseCode()));
        regCode.setMinWidth(66);
        TableColumn<Course, String> regTitle = new TableColumn<>("COURSE");
        regTitle.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseTitle()));
        regTitle.setMinWidth(130);
        TableColumn<Course, String> regUnits = new TableColumn<>("UNITS");
        regUnits.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(String.valueOf(data.getValue().creditUnit())));
        regUnits.setMinWidth(48);
        regUnits.setMaxWidth(62);
        TableColumn<Course, Course> drop = actionColumn("Drop", this::dropCourse, true);
        drop.setMinWidth(70);
        drop.setMaxWidth(84);
        registeredTable.getColumns().addAll(regCode, regTitle, regUnits, drop);
    }

    /** Builds a table column whose cells contain a single action button. */
    private TableColumn<Course, Course> actionColumn(String label, java.util.function.Consumer<Course> action,
                                                      boolean danger) {
        TableColumn<Course, Course> column = new TableColumn<>("");
        column.setSortable(false);
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Button button = new Button(label);

            {
                button.getStyleClass().add("link-button");
                if (danger) {
                    button.setStyle("-fx-text-fill: #B91C1C;");
                }
                button.setOnAction(event -> {
                    Course course = getItem();
                    if (course != null) {
                        action.accept(course);
                    }
                });
            }

            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                setGraphic(empty || course == null ? null : button);
            }
        });
        return column;
    }

    /** Loads the catalogue, registrations and graded-course set. */
    private void loadData() {
        try {
            List<Course> registered = courseDAO.findRegistered(student.id());
            Set<Integer> registeredIds = new LinkedHashSet<>();
            for (Course course : registered) {
                registeredIds.add(course.id());
            }
            allCourses = courseDAO.findByLevel(student.level()).stream()
                    .filter(course -> !registeredIds.contains(course.id()))
                    .sorted(Comparator.comparing(Course::courseCode))
                    .toList();
            availableCourses = allCourses;
            currentUnits = registrationDAO.registeredUnits(student.id());

            registeredTable.setItems(FXCollections.observableArrayList(registered));
            registeredCount.setText(String.valueOf(registered.size()));
            rebuildDepartmentFilter();
            filterCourses();
            updateUnits();
        } catch (Exception e) {
            shell.toastError("Could not load courses: " + e.getMessage());
        }
    }

    /** Rebuilds the department filter from the catalogue. */
    private void rebuildDepartmentFilter() {
        String selected = departmentFilter.getValue();
        Set<String> departments = new LinkedHashSet<>();
        departments.add("All departments");
        allCourses.stream().map(Course::department).sorted().forEach(departments::add);
        departmentFilter.setItems(FXCollections.observableArrayList(departments));
        if (selected != null && departments.contains(selected)) {
            departmentFilter.setValue(selected);
        } else {
            departmentFilter.setValue("All departments");
        }
    }

    /** Splits courses into available/registered lists using the filters. */
    private void filterCourses() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String department = departmentFilter.getValue();
        List<Course> filtered = new ArrayList<>();
        for (Course course : allCourses) {
            boolean matchesQuery = query.isEmpty()
                    || course.courseCode().toLowerCase().contains(query)
                    || course.courseTitle().toLowerCase().contains(query);
            boolean matchesDepartment = department == null || "All departments".equals(department)
                    || course.department().equals(department);
            if (matchesQuery && matchesDepartment) {
                filtered.add(course);
            }
        }
        availableTable.setItems(FXCollections.observableArrayList(filtered));
        availableCount.setText(String.valueOf(filtered.size()));
    }

    /** Refreshes the credit-unit progress bar and counts. */
    private void updateUnits() {
        unitsValue.setText(currentUnits + " / " + MAX_UNITS + " units");
        unitsBar.setProgress(Math.min(1, currentUnits / (double) MAX_UNITS));
        unitsBar.getStyleClass().removeAll("progress-success", "progress-warning", "progress-danger");
        unitsBar.getStyleClass().add(currentUnits >= MAX_UNITS ? "progress-warning" : "progress-success");
    }

    /** Registers the student, enforcing the unit cap and duplicate rules. */
    private void registerCourse(Course course) {
        try {
            if (currentUnits + course.creditUnit() > MAX_UNITS) {
                shell.toastError("Adding " + course.courseCode() + " would exceed the " + MAX_UNITS
                        + "-unit semester limit.");
                return;
            }
            registrationDAO.register(student.id(), course.id());
            shell.toast("Registered " + course.courseCode() + " (" + course.creditUnit() + " units).");
            loadData();
        } catch (SQLException e) {
            shell.toastError("Could not register for " + course.courseCode() + ": " + e.getMessage());
        }
    }

    /** Drops a course after confirmation. */
    private void dropCourse(Course course) {
        try {
            if (gradeDAO.exists(student.id(), course.id())) {
                shell.toastError(course.courseCode()
                        + " already has a recorded score. Ask an administrator to remove it first.");
                return;
            }
            if (!Ui.confirm(shell.window(), "Drop " + course.courseCode() + "?",
                    "This removes " + course.courseTitle() + " from your registered courses. "
                            + "Any attendance already recorded stays in the system.",
                    "Drop course")) {
                return;
            }
            registrationDAO.drop(student.id(), course.id());
            shell.toast(course.courseCode() + " dropped.");
            loadData();
        } catch (SQLException e) {
            shell.toastError("Could not drop " + course.courseCode() + ": " + e.getMessage());
        }
    }
}
