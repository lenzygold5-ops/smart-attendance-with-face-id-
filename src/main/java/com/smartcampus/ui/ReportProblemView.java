package com.smartcampus.ui;

import com.smartcampus.model.ProblemReport;
import com.smartcampus.model.ReportCategory;
import com.smartcampus.model.ReportStatus;
import com.smartcampus.model.Student;
import com.smartcampus.service.ProblemReportService;
import com.smartcampus.util.Session;
import com.smartcampus.util.ValidationException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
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

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Student support page.
 * <p>
 * Students submit a problem report, track its status and read the staff
 * response. They can never change the status or write the response themselves;
 * that happens only in the administrator support inbox.
 */
public class ReportProblemView extends VBox {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final AppShell shell;
    private final Student student;
    private final ProblemReportService reportService = new ProblemReportService();

    private final StatCard openCard = new StatCard("Open", "0", "Waiting for support",
            "accent-amber", Icons.ALERT);
    private final StatCard progressCard = new StatCard("In progress", "0", "Being investigated",
            "accent-sky", Icons.REFRESH);
    private final StatCard resolvedCard = new StatCard("Resolved", "0", "Answered by staff",
            "accent-emerald", Icons.CHECK);

    private final ComboBox<ReportCategory> categoryBox = new ComboBox<>();
    private final TextField subjectField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final Label formError = new Label();
    private final TableView<ProblemReport> table = new TableView<>();

    /** Builds the student support page and loads the student's reports. */
    public ReportProblemView(AppShell shell) {
        this.shell = shell;
        this.student = Session.student();
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildStats(), buildFormCard(), buildReportsCard());
        configureTable();
        loadData();
    }

    /** Page title with a refresh action. */
    private HBox buildHeader() {
        Label title = new Label("Need help? Tell us what's wrong.");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Report a problem with your courses, attendance, account or Face ID. "
                + "Support replies here and in your notifications.");
        subtitle.getStyleClass().add("welcome-subtitle");
        subtitle.setWrapText(true);
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, refresh);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Summary cards for open, in-progress and resolved reports. */
    private HBox buildStats() {
        HBox row = new HBox(16, openCard, progressCard, resolvedCard);
        for (Node child : row.getChildren()) {
            HBox.setHgrow(child, Priority.ALWAYS);
        }
        return row;
    }

    /** Form card where the student describes a new problem. */
    private VBox buildFormCard() {
        Label title = Ui.sectionTitle("Submit a report");
        Label subtitle = new Label("Include course codes, dates and any error message so support can "
                + "investigate quickly.");
        subtitle.getStyleClass().add("section-sub");
        subtitle.setWrapText(true);
        VBox text = new VBox(2, title, subtitle);

        categoryBox.getItems().setAll(ReportCategory.values());
        categoryBox.setPromptText("Choose a category");
        categoryBox.getStyleClass().add("form-combo");
        categoryBox.setPrefWidth(230);
        categoryBox.setMaxWidth(Double.MAX_VALUE);

        subjectField.setPromptText("e.g. Attendance missing for CSC202");
        subjectField.getStyleClass().add("form-input");

        descriptionArea.setPromptText("What happened? Include the course, date and what you expected "
                + "to see.");
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(5);
        descriptionArea.getStyleClass().add("form-input");

        formError.getStyleClass().add("form-error");
        formError.setVisible(false);
        formError.setManaged(false);
        formError.setWrapText(true);

        HBox fields = new HBox(12, fieldBox("Category", categoryBox), fieldBox("Subject", subjectField));
        HBox.setHgrow(fields.getChildren().get(1), Priority.ALWAYS);

        Label hint = Ui.muted("Reports are private to you and the support team.");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button submit = Ui.primary("Submit report", Icons.ARROW_RIGHT);
        submit.setOnAction(event -> submitReport());
        HBox footer = new HBox(12, hint, spacer, submit);
        footer.setAlignment(Pos.CENTER_LEFT);

        return Ui.card(12, text, fields, fieldBox("Description", descriptionArea), formError, footer);
    }

    /** Card listing the student's previous reports. */
    private VBox buildReportsCard() {
        Label title = Ui.sectionTitle("My reports");
        Label subtitle = new Label("Newest first. Open a report to read the full support response.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        table.setPrefHeight(320);
        return Ui.card(12, text, table);
    }

    /** Builds a labelled form field that grows with the dialog/page. */
    private VBox fieldBox(String label, Control control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, fieldLabel, control);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Defines the report history columns and the view action. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No reports yet. Submit your first report above."));

        TableColumn<ProblemReport, String> reference = new TableColumn<>("REFERENCE");
        reference.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().reference()));
        reference.setMinWidth(88);
        reference.setMaxWidth(104);

        TableColumn<ProblemReport, String> submitted = new TableColumn<>("SUBMITTED");
        submitted.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().createdAt().format(DATE_FORMAT)));
        submitted.setMinWidth(94);
        submitted.setMaxWidth(112);

        TableColumn<ProblemReport, String> category = new TableColumn<>("CATEGORY");
        category.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().category().label()));
        category.setMinWidth(120);

        TableColumn<ProblemReport, String> subject = new TableColumn<>("SUBJECT");
        subject.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().subject()));
        subject.setMinWidth(220);

        TableColumn<ProblemReport, String> status = new TableColumn<>("STATUS");
        status.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().status().label()));
        status.setMinWidth(90);
        status.setMaxWidth(116);
        status.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty || value == null ? null : Ui.statusBadge(value));
            }
        });

        TableColumn<ProblemReport, ProblemReport> action = new TableColumn<>("");
        action.setSortable(false);
        action.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        action.setCellFactory(column -> new TableCell<>() {
            private final Button view = Ui.link("View");

            {
                view.setOnAction(event -> {
                    ProblemReport report = getItem();
                    if (report != null) {
                        openDetail(report);
                    }
                });
            }

            @Override
            protected void updateItem(ProblemReport report, boolean empty) {
                super.updateItem(report, empty);
                setGraphic(empty || report == null ? null : view);
            }
        });
        action.setMinWidth(58);
        action.setMaxWidth(72);

        table.getColumns().addAll(reference, submitted, category, subject, status, action);
    }

    /** Loads reports and refreshes the status counters. */
    private void loadData() {
        try {
            List<ProblemReport> reports = reportService.forStudent(student.id());
            table.setItems(FXCollections.observableArrayList(reports));
            openCard.setValue(String.valueOf(count(reports, ReportStatus.OPEN)));
            progressCard.setValue(String.valueOf(count(reports, ReportStatus.IN_PROGRESS)));
            resolvedCard.setValue(String.valueOf(count(reports, ReportStatus.RESOLVED)));
        } catch (Exception e) {
            shell.toastError("Could not load your reports: " + e.getMessage());
        }
    }

    /** Counts reports in one status for the KPI cards. */
    private long count(List<ProblemReport> reports, ReportStatus status) {
        return reports.stream().filter(report -> report.status() == status).count();
    }

    /** Validates and submits the form, then clears it on success. */
    private void submitReport() {
        hideError();
        try {
            ProblemReport report = reportService.submit(student.id(), categoryBox.getValue(),
                    subjectField.getText(), descriptionArea.getText());
            categoryBox.setValue(null);
            subjectField.clear();
            descriptionArea.clear();
            shell.toast("Report submitted · " + report.reference() + ". Support will reply soon.");
            shell.refreshNotificationBadge();
            loadData();
        } catch (ValidationException e) {
            showError(e.getMessage());
        } catch (Exception e) {
            shell.toastError("Could not submit the report: " + e.getMessage());
        }
    }

    /** Shows a form-level validation message. */
    private void showError(String message) {
        formError.setText(message);
        formError.setVisible(true);
        formError.setManaged(true);
    }

    /** Hides the form-level validation message. */
    private void hideError() {
        formError.setVisible(false);
        formError.setManaged(false);
    }

    /** Opens a read-only detail dialog for one report. */
    private void openDetail(ProblemReport report) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Report " + report.reference());
        dialog.initOwner(shell.window());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Ui.styleDialog(dialog);

        Label subject = new Label(report.subject());
        subject.getStyleClass().add("section-title");
        subject.setWrapText(true);
        Label meta = new Label(report.category().label() + " · submitted "
                + report.createdAt().format(DATE_FORMAT) + " · updated "
                + report.updatedAt().format(DATE_FORMAT));
        meta.getStyleClass().add("muted");
        HBox heading = new HBox(10, subject, Ui.spacer(), Ui.statusBadge(report.status().label()));
        heading.setAlignment(Pos.CENTER_LEFT);

        Label descriptionTitle = new Label("What you reported");
        descriptionTitle.getStyleClass().add("form-label");
        TextArea description = new TextArea(report.description());
        description.setEditable(false);
        description.setWrapText(true);
        description.setPrefRowCount(5);
        description.getStyleClass().add("form-input");

        Label responseTitle = new Label("Support response");
        responseTitle.getStyleClass().add("form-label");
        Node response;
        if (report.hasResponse()) {
            TextArea answer = new TextArea(report.adminResponse());
            answer.setEditable(false);
            answer.setWrapText(true);
            answer.setPrefRowCount(4);
            answer.getStyleClass().add("form-input");
            response = answer;
        } else {
            response = Ui.muted("No response yet. You will get a notification when support replies.");
        }

        VBox content = new VBox(10, heading, meta, descriptionTitle, description,
                responseTitle, response);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(560);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }
}
