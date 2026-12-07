package com.smartcampus.ui.admin;

import com.smartcampus.dao.AttendanceDAO;
import com.smartcampus.dao.GradeDAO;
import com.smartcampus.dao.RegistrationDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.AttendanceRecord;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.GradeRecord;
import com.smartcampus.model.Student;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.GpaService;
import com.smartcampus.service.ReportService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.Ui;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * PDF report centre: transcript, attendance report and student summary.
 */
public class ReportsView extends VBox {

    private final AppShell shell;
    private final ReportService reportService = new ReportService();
    private final StudentDAO studentDAO = new StudentDAO();
    private final GradeDAO gradeDAO = new GradeDAO();
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();
    private final RegistrationDAO registrationDAO = new RegistrationDAO();

    private final ComboBox<Student> studentBox = new ComboBox<>();
    private final VBox previewBox = new VBox(10);
    private final TableView<Path> filesTable = new TableView<>();
    private final Label filesBadge = Ui.badge("0 PDFs", "badge-muted");
    private final Label outputPath = Ui.muted("");

    private Button transcriptButton;
    private Button attendanceButton;
    private Button summaryButton;
    private Button openButton;
    private boolean busy;

    /** Builds the reports page and loads students/PDF history. */
    public ReportsView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildContent());
        configureTable();
        loadStudents();
        refreshFiles();
    }

    /** Page title with refresh and open-folder actions. */
    private HBox buildHeader() {
        Label title = new Label("Reports & exports");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Generate official PDF transcripts, attendance reports and summaries.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button folder = Ui.secondary("Open reports folder", Icons.FILE);
        folder.setOnAction(event -> openFolder());
        HBox header = new HBox(12, text, spacer, folder);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Left-hand generator/actions and right-hand recent files table. */
    private HBox buildContent() {
        VBox generator = Ui.card(14,
                header("Generate a report", "Pick a student, then choose the document.", Icons.FILE),
                field("Student", studentBox),
                previewBox,
                buildActions(),
                outputPath);
        generator.setPrefWidth(480);
        generator.setMinWidth(420);
        HBox.setHgrow(generator, Priority.NEVER);

        VBox filesCard = Ui.card(12,
                filesHeader(),
                filesTable);
        VBox.setVgrow(filesTable, Priority.ALWAYS);
        filesTable.setPrefHeight(520);
        HBox.setHgrow(filesCard, Priority.ALWAYS);
        filesCard.setMaxWidth(Double.MAX_VALUE);

        HBox content = new HBox(20, generator, filesCard);
        content.setAlignment(Pos.TOP_LEFT);
        return content;
    }

    /** Header row above the recent files table. */
    private HBox filesHeader() {
        Label title = Ui.sectionTitle("Recent reports");
        Label subtitle = new Label("Double-click a file to open it.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        openButton = Ui.secondary("Open selected", Icons.DOWNLOAD);
        openButton.setDisable(true);
        openButton.setOnAction(event -> openSelected());
        Button refresh = Ui.iconButton(Icons.REFRESH, "Refresh report list");
        refresh.setOnAction(event -> refreshFiles());
        HBox header = new HBox(10, text, spacer, filesBadge, refresh, openButton);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Student selector, report types and output path card. */
    private VBox buildActions() {
        transcriptButton = Ui.primary("Transcript PDF", Icons.DOWNLOAD);
        attendanceButton = Ui.secondary("Attendance PDF", Icons.CALENDAR);
        summaryButton = Ui.secondary("Student summary PDF", Icons.FILE);
        for (Button button : List.of(transcriptButton, attendanceButton, summaryButton)) {
            button.setMaxWidth(Double.MAX_VALUE);
        }
        transcriptButton.setOnAction(event -> generate("transcript"));
        attendanceButton.setOnAction(event -> generate("attendance"));
        summaryButton.setOnAction(event -> generate("summary"));
        Label heading = new Label("EXPORT");
        heading.getStyleClass().add("stat-label");
        return new VBox(9, heading, transcriptButton, attendanceButton, summaryButton);
    }

    /** Loads the student selector choices. */
    private void loadStudents() {
        try {
            List<Student> students = studentDAO.findAll(null);
            studentBox.getItems().setAll(students);
            studentBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(Student student) {
                    return student == null ? "" : student.fullname() + " · " + student.matricNo();
                }

                @Override
                public Student fromString(String string) {
                    return null;
                }
            });
            studentBox.getStyleClass().add("form-combo");
            studentBox.setMaxWidth(Double.MAX_VALUE);
            studentBox.setPromptText("Choose a student");
            if (!students.isEmpty()) {
                studentBox.setValue(students.get(0));
            }
            studentBox.valueProperty().addListener((obs, oldValue, newValue) -> updatePreview());
            updatePreview();
        } catch (Exception e) {
            shell.toastError("Could not load students: " + e.getMessage());
        }
    }

    /** Shows a quick preview of the selected student's data. */
    private void updatePreview() {
        Student student = studentBox.getValue();
        boolean disabled = student == null || busy;
        transcriptButton.setDisable(disabled);
        attendanceButton.setDisable(disabled);
        summaryButton.setDisable(disabled);
        previewBox.getChildren().clear();
        if (student == null) {
            previewBox.getChildren().add(Ui.muted("No student selected."));
            return;
        }
        try {
            List<GradeRecord> grades = gradeDAO.findByStudent(student.id());
            List<AttendanceSummary> summaries = attendanceDAO.summariesForStudent(student.id());
            GpaService.GpaResult cgpa = GpaService.calculate(grades);
            AttendanceService.Overall overall = AttendanceService.overall(summaries);
            int courses = registrationDAO.countForStudent(student.id());
            int units = registrationDAO.registeredUnits(student.id());

            Label name = new Label(student.fullname());
            name.getStyleClass().add("section-title");
            Label meta = new Label(student.matricNo() + " · " + student.department() + " · "
                    + student.levelLabel());
            meta.getStyleClass().add("muted");
            meta.setWrapText(true);
            HBox stats = new HBox(8,
                    miniStat("CGPA", cgpa.hasGrades() ? cgpa.gpaLabel() : "—"),
                    miniStat("Attendance", overall.total() > 0 ? overall.percentageLabel() : "—"),
                    miniStat("Courses", String.valueOf(courses)),
                    miniStat("Units", String.valueOf(units))
            );
            previewBox.getChildren().addAll(name, meta, stats);
        } catch (Exception e) {
            previewBox.getChildren().add(new Label("Could not load this student: " + e.getMessage()));
        }
    }

    /** Generates the chosen report type for the selected student. */
    private void generate(String type) {
        Student student = studentBox.getValue();
        if (student == null || busy) {
            return;
        }
        setBusy(true);
        Task<Path> task = new Task<>() {
            @Override
            protected Path call() throws Exception {
                return switch (type) {
                    case "transcript" -> reportService.transcript(student,
                            gradeDAO.findByStudent(student.id()));
                    case "attendance" -> reportService.attendanceReport(student,
                            attendanceDAO.summariesForStudent(student.id()),
                            attendanceDAO.findByStudent(student.id(), null));
                    case "summary" -> reportService.studentSummary(student,
                            registrationDAO.countForStudent(student.id()),
                            registrationDAO.registeredUnits(student.id()),
                            gradeDAO.findByStudent(student.id()),
                            attendanceDAO.summariesForStudent(student.id()));
                    default -> throw new IllegalArgumentException("Unknown report type: " + type);
                };
            }
        };
        task.setOnSucceeded(event -> {
            setBusy(false);
            Path path = task.getValue();
            shell.toast("Report generated: " + path.getFileName());
            refreshFiles();
            filesTable.getSelectionModel().select(path);
            if (filesTable.getItems().contains(path)) {
                filesTable.scrollTo(path);
            }
            outputPath.setText("Saved to " + path.getFileName());
        });
        task.setOnFailed(event -> {
            setBusy(false);
            Throwable error = task.getException();
            while (error.getCause() != null && error.getCause() != error) {
                error = error.getCause();
            }
            shell.toastError("Could not generate the report: "
                    + (error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage()));
        });
        Thread thread = new Thread(task, "report-generation");
        thread.setDaemon(true);
        thread.start();
    }

    /** Toggles the busy state while a report is generated. */
    private void setBusy(boolean busy) {
        this.busy = busy;
        boolean disabled = busy || studentBox.getValue() == null;
        transcriptButton.setDisable(disabled);
        attendanceButton.setDisable(disabled);
        summaryButton.setDisable(disabled);
        if (busy) {
            outputPath.setText("Generating PDF…");
        }
    }

    /** Defines the PDF history table columns. */
    private void configureTable() {
        filesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        filesTable.setPlaceholder(new Label("No reports have been generated yet."));

        TableColumn<Path, String> file = new TableColumn<>("FILE");
        file.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().getFileName().toString()));
        file.setMinWidth(250);

        TableColumn<Path, String> generated = new TableColumn<>("GENERATED");
        generated.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                modifiedLabel(data.getValue())));
        generated.setMinWidth(140);
        generated.setMaxWidth(190);

        TableColumn<Path, String> size = new TableColumn<>("SIZE");
        size.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(sizeLabel(data.getValue())));
        size.setMinWidth(70);
        size.setMaxWidth(95);

        filesTable.getColumns().addAll(file, generated, size);
        filesTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldValue, newValue) -> openButton.setDisable(newValue == null));
        filesTable.setRowFactory(ignored -> {
            TableRow<Path> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    open(row.getItem());
                }
            });
            return row;
        });
    }

    /** Rescans the reports directory and updates the file list. */
    private void refreshFiles() {
        try (Stream<Path> stream = Files.list(reportService.reportsDirectory())) {
            List<Path> files = stream
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".pdf"))
                    .sorted(Comparator.comparingLong(this::lastModified).reversed())
                    .limit(50)
                    .toList();
            filesTable.setItems(FXCollections.observableArrayList(files));
            filesBadge.setText(files.size() + (files.size() == 1 ? " PDF" : " PDFs"));
            outputPath.setText("Reports folder: " + reportService.reportsDirectory());
        } catch (Exception e) {
            shell.toastError("Could not read the reports folder: " + e.getMessage());
        }
    }

    /** Opens the selected PDF in the system viewer. */
    private void openSelected() {
        Path selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            shell.toastInfo("Choose a report to open first.");
            return;
        }
        open(selected);
    }

    /** Opens a file using the desktop handler, reporting failures. */
    private void open(Path path) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(path.toFile());
            } else {
                shell.toastInfo("Report saved at " + path.toAbsolutePath());
            }
        } catch (Exception e) {
            shell.toastError("Could not open the report: " + e.getMessage());
        }
    }

    /** Opens the reports directory in Explorer/Finder. */
    private void openFolder() {
        try {
            Path directory = reportService.reportsDirectory();
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(directory.toFile());
            } else {
                shell.toastInfo("Reports are stored in " + directory.toAbsolutePath());
            }
        } catch (Exception e) {
            shell.toastError("Could not open the reports folder: " + e.getMessage());
        }
    }

    /** Card header with title, subtitle and icon. */
    private VBox header(String title, String subtitle, String icon) {
        javafx.scene.layout.StackPane iconBox = new javafx.scene.layout.StackPane(Icons.of(icon, 17));
        iconBox.getStyleClass().add("stat-icon");
        Label titleLabel = Ui.sectionTitle(title);
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("section-sub");
        VBox text = new VBox(2, titleLabel, subtitleLabel);
        HBox row = new HBox(10, iconBox, text);
        row.setAlignment(Pos.CENTER_LEFT);
        return new VBox(row);
    }

    /** Builds a labelled form field. */
    private VBox field(String label, javafx.scene.control.Control control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, fieldLabel, control);
    }

    /** Small labelled stat used in the preview card. */
    private VBox miniStat(String label, String value) {
        Label labelNode = new Label(label.toUpperCase());
        labelNode.getStyleClass().add("stat-label");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("section-title");
        VBox box = new VBox(2, labelNode, valueNode);
        box.getStyleClass().add("hint-box");
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    /** Formats a file's last-modified timestamp. */
    private String modifiedLabel(Path path) {
        try {
            LocalDateTime time = LocalDateTime.ofInstant(
                    Files.getLastModifiedTime(path).toInstant(), java.time.ZoneId.systemDefault());
            return time.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"));
        } catch (Exception e) {
            return "—";
        }
    }

    /** Formats a file size in KB/MB. */
    private String sizeLabel(Path path) {
        try {
            long bytes = Files.size(path);
            if (bytes < 1024) {
                return bytes + " B";
            }
            if (bytes < 1024 * 1024) {
                return String.format("%.1f KB", bytes / 1024.0);
            }
            return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        } catch (Exception e) {
            return "—";
        }
    }

    /** Returns a file's last-modified time, or 0 when unavailable. */
    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (Exception e) {
            return 0;
        }
    }
}
