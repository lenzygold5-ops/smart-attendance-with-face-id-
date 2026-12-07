package com.smartcampus.ui;

import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.model.Course;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.Student;
import com.smartcampus.service.GpaService;
import com.smartcampus.util.Session;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Student results page.
 * <p>
 * Read-only by design: students can review recorded scores, GPA/CGPA and the
 * degree classification, but only staff can add or edit results through the
 * administrator grades page.
 */
public class GradesView extends VBox {

    private record CourseRow(Course course, GradeRecord grade) {
    }

    private final AppShell shell;
    private final Student student;
    private final CourseDAO courseDAO = new CourseDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();

    private final StatCard cgpaCard = new StatCard("CGPA", "—", "No results yet", "accent-indigo", Icons.CHART);
    private final StatCard currentCard = new StatCard("Current GPA", "—", "This semester", "accent-sky", Icons.BOOK);
    private final StatCard unitsCard = new StatCard("Graded Units", "0", "Across all semesters", "accent-amber", Icons.GRADUATION);
    private final StatCard standingCard = new StatCard("Standing", "—", "Degree classification", "accent-emerald", Icons.CHECK);

    private final TableView<CourseRow> currentTable = new TableView<>();
    private final TableView<GradeRecord> historyTable = new TableView<>();

    /** Builds the results page for the signed-in student. */
    public GradesView(AppShell shell) {
        this.shell = shell;
        this.student = Session.student();
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildStats(), buildScaleNote(), buildCurrentCard(), buildHistoryCard());
        configureTables();
        loadData();
    }

    /** Page title with transcript export and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label("Your results, decoded");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Scores are recorded by the examinations office. "
                + "Grades and grade points are calculated automatically.");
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

    /** Lays out the CGPA, current GPA, units and standing cards. */
    private HBox buildStats() {
        HBox row = new HBox(16, cgpaCard, currentCard, unitsCard, standingCard);
        for (Node child : row.getChildren()) {
            HBox.setHgrow(child, Priority.ALWAYS);
        }
        return row;
    }

    /** Explains the five-point grading scale used for letter grades. */
    private HBox buildScaleNote() {
        HBox note = new HBox(10, Icons.of(Icons.CHART, 18));
        Label text = new Label("5-point scale:  A 70-100 = 5   ·   B 60-69 = 4   ·   "
                + "C 50-59 = 3   ·   D 45-49 = 2   ·   E 40-44 = 1   ·   F below 40 = 0");
        text.setWrapText(true);
        text.getStyleClass().addAll("muted");
        note.getChildren().add(text);
        note.setAlignment(Pos.CENTER_LEFT);
        note.getStyleClass().add("info-banner");
        return note;
    }

    /** Card holding the current-semester course/grade table. */
    private VBox buildCurrentCard() {
        Label title = Ui.sectionTitle("This semester");
        Label subtitle = new Label("Only registered courses are listed here.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, text, spacer);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox card = Ui.card(12, header, currentTable);
        currentTable.setPrefHeight(260);
        return card;
    }

    /** Card holding the full grade history table. */
    private VBox buildHistoryCard() {
        Label title = Ui.sectionTitle("Result history");
        Label subtitle = new Label("Every recorded score, grouped by academic session.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        VBox card = Ui.card(12, text, historyTable);
        historyTable.setPrefHeight(330);
        return card;
    }

    /** Defines columns and read-only cell factories for both tables. */
    private void configureTables() {
        currentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        currentTable.setPlaceholder(new Label("Register for courses to see your results."));
        historyTable.setPlaceholder(new Label("Your graded courses will appear here."));

        TableColumn<CourseRow, String> code = new TableColumn<>("CODE");
        code.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().course().courseCode()));
        code.setMinWidth(72);
        TableColumn<CourseRow, String> title = new TableColumn<>("COURSE TITLE");
        title.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().course().courseTitle()));
        title.setMinWidth(160);
        TableColumn<CourseRow, String> units = new TableColumn<>("UNITS");
        units.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().course().creditUnit())));
        units.setMinWidth(50);
        units.setMaxWidth(66);
        TableColumn<CourseRow, String> score = new TableColumn<>("SCORE");
        score.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().grade() == null ? "—" : data.getValue().grade().scoreLabel()));
        score.setMinWidth(58);
        score.setMaxWidth(74);
        TableColumn<CourseRow, String> grade = new TableColumn<>("GRADE");
        grade.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().grade() == null ? "—" : data.getValue().grade().grade()));
        grade.setMinWidth(60);
        grade.setMaxWidth(76);
        grade.setCellFactory(column -> gradeCell());
        TableColumn<CourseRow, String> points = new TableColumn<>("POINTS");
        points.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().grade() == null ? "—" : String.valueOf(data.getValue().grade().gradePoint())));
        points.setMinWidth(60);
        points.setMaxWidth(78);
        currentTable.getColumns().addAll(code, title, units, score, grade, points);

        TableColumn<GradeRecord, String> session = new TableColumn<>("SESSION");
        session.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().semesterLabel()));
        session.setMinWidth(120);
        TableColumn<GradeRecord, String> hCode = new TableColumn<>("CODE");
        hCode.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseCode()));
        hCode.setMinWidth(70);
        TableColumn<GradeRecord, String> hTitle = new TableColumn<>("COURSE TITLE");
        hTitle.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().courseTitle()));
        hTitle.setMinWidth(180);
        TableColumn<GradeRecord, String> hUnits = new TableColumn<>("UNITS");
        hUnits.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().creditUnit())));
        hUnits.setMinWidth(50);
        hUnits.setMaxWidth(64);
        TableColumn<GradeRecord, String> hScore = new TableColumn<>("SCORE");
        hScore.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().scoreLabel()));
        hScore.setMinWidth(58);
        hScore.setMaxWidth(72);
        TableColumn<GradeRecord, String> hGrade = new TableColumn<>("GRADE");
        hGrade.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().grade()));
        hGrade.setMinWidth(58);
        hGrade.setMaxWidth(72);
        hGrade.setCellFactory(column -> gradeCell());
        TableColumn<GradeRecord, String> hPoints = new TableColumn<>("POINTS");
        hPoints.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                String.valueOf(data.getValue().gradePoint())));
        hPoints.setMinWidth(58);
        hPoints.setMaxWidth(72);
        historyTable.getColumns().addAll(session, hCode, hTitle, hUnits, hScore, hGrade, hPoints);
    }

    /** Creates a colour-coded grade cell (A green through F red). */
    private <T> TableCell<T, String> gradeCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String grade, boolean empty) {
                super.updateItem(grade, empty);
                if (empty || grade == null) {
                    setGraphic(null);
                    return;
                }
                setGraphic(Ui.badge(grade, switch (grade) {
                    case "A" -> "badge-success";
                    case "B" -> "badge-info";
                    case "C" -> "badge-muted";
                    case "D", "E" -> "badge-warning";
                    default -> "badge-danger";
                }));
            }
        };
    }

    /** Loads current courses/history and recomputes GPA statistics. */
    private void loadData() {
        try {
            List<Course> registered = courseDAO.findRegistered(student.id());
            List<GradeRecord> allGrades = gradeDAO.findByStudent(student.id());
            Map<Integer, GradeRecord> byCourse = new HashMap<>();
            for (GradeRecord grade : allGrades) {
                byCourse.put(grade.courseId(), grade);
            }
            List<CourseRow> rows = registered.stream()
                    .sorted(java.util.Comparator.comparing(Course::courseCode))
                    .map(course -> new CourseRow(course, byCourse.get(course.id())))
                    .toList();

            currentTable.setItems(FXCollections.observableArrayList(rows));
            historyTable.setItems(FXCollections.observableArrayList(allGrades));

            GpaService.GpaResult cgpa = GpaService.calculate(allGrades);
            List<GradeRecord> currentGrades = rows.stream()
                    .map(CourseRow::grade)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            GpaService.GpaResult currentGpa = GpaService.calculate(currentGrades);
            int registeredUnits = registrationDAO.registeredUnits(student.id());

            cgpaCard.setValue(cgpa.hasGrades() ? cgpa.gpaLabel() : "—");
            cgpaCard.setHint(cgpa.hasGrades() ? cgpa.classification() : "No results yet");
            currentCard.setValue(currentGpa.hasGrades() ? currentGpa.gpaLabel() : "—");
            currentCard.setHint(registeredUnits + " registered units · " + currentGrades.size() + " graded");
            unitsCard.setValue(String.valueOf(cgpa.units()));
            unitsCard.setHint("credits used for CGPA");
            standingCard.setValue(cgpa.hasGrades() ? cgpa.classification() : "—");
            standingCard.setHint("based on a 5.00 scale");
        } catch (Exception e) {
            shell.toastError("Could not load results: " + e.getMessage());
        }
    }
}
