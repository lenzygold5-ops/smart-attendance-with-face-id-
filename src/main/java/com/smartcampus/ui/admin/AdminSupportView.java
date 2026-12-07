package com.smartcampus.ui.admin;

import com.smartcampus.model.ProblemReport;
import com.smartcampus.model.ReportStatus;
import com.smartcampus.service.ProblemReportService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.StatCard;
import com.smartcampus.ui.Ui;
import com.smartcampus.util.ValidationException;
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
 * Administrator support inbox.
 * <p>
 * Staff read student problem reports, change their status and write a response.
 * Saving an update sends an in-app notification to the student who raised it.
 */
public class AdminSupportView extends VBox {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final AppShell shell;
    private final ProblemReportService reportService = new ProblemReportService();

    private final StatCard openCard = new StatCard("Open", "0", "Waiting for a first reply",
            "accent-amber", Icons.ALERT);
    private final StatCard progressCard = new StatCard("In progress", "0", "Being investigated",
            "accent-sky", Icons.REFRESH);
    private final StatCard resolvedCard = new StatCard("Resolved", "0", "Closed with a response",
            "accent-emerald", Icons.CHECK);

    private final TextField searchField = Ui.searchField("Search student, matric number or subject…");
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final Label countBadge = Ui.badge("0 reports", "badge-info");
    private final TableView<ProblemReport> table = new TableView<>();

    /** Builds the support inbox and loads every report. */
    public AdminSupportView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);
        getChildren().addAll(buildHeader(), buildStats(), buildTableCard());
        configureTable();
        searchField.textProperty().addListener((obs, oldValue, newValue) -> loadData());
        statusFilter.valueProperty().addListener((obs, oldValue, newValue) -> loadData());
        loadData();
    }

    /** Page title with a refresh action. */
    private HBox buildHeader() {
        Label title = new Label("Student support inbox");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label("Read problem reports, investigate them and send the student a "
                + "clear response.");
        subtitle.getStyleClass().add("welcome-subtitle");
        subtitle.setWrapText(true);
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, countBadge, refresh);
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

    /** Search/status toolbar and the report table. */
    private VBox buildTableCard() {
        statusFilter.getItems().setAll("All statuses", "Open", "In progress", "Resolved");
        statusFilter.setValue("All statuses");
        statusFilter.getStyleClass().add("form-combo");
        statusFilter.setPrefWidth(160);

        HBox toolbar = new HBox(10, searchField, statusFilter);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        searchField.setPrefWidth(380);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        toolbar.getStyleClass().add("table-toolbar");

        table.setPrefHeight(540);
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox card = Ui.card(12, toolbar, table);
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    /** Defines the inbox columns and the review action. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No reports match this filter."));

        TableColumn<ProblemReport, String> student = new TableColumn<>("STUDENT");
        student.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().studentName() + " · " + data.getValue().matricNo()));
        student.setMinWidth(220);

        TableColumn<ProblemReport, String> category = new TableColumn<>("CATEGORY");
        category.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().category().label()));
        category.setMinWidth(130);

        TableColumn<ProblemReport, String> subject = new TableColumn<>("SUBJECT");
        subject.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().subject()));
        subject.setMinWidth(250);

        TableColumn<ProblemReport, String> submitted = new TableColumn<>("SUBMITTED");
        submitted.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                data.getValue().createdAt().format(DATE_FORMAT)));
        submitted.setMinWidth(94);
        submitted.setMaxWidth(112);

        TableColumn<ProblemReport, String> status = new TableColumn<>("STATUS");
        status.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().status().label()));
        status.setMinWidth(92);
        status.setMaxWidth(118);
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
            private final Button review = Ui.link("Review");

            {
                review.setOnAction(event -> {
                    ProblemReport report = getItem();
                    if (report != null) {
                        openReviewDialog(report);
                    }
                });
            }

            @Override
            protected void updateItem(ProblemReport report, boolean empty) {
                super.updateItem(report, empty);
                setGraphic(empty || report == null ? null : review);
            }
        });
        action.setMinWidth(64);
        action.setMaxWidth(82);

        table.getColumns().addAll(student, category, subject, submitted, status, action);
    }

    /** Loads reports using the current search text and status filter. */
    private void loadData() {
        try {
            List<ProblemReport> reports = reportService.search(searchField.getText(), selectedStatus());
            table.setItems(FXCollections.observableArrayList(reports));
            countBadge.setText(reports.size() + (reports.size() == 1 ? " report" : " reports"));
            openCard.setValue(String.valueOf(count(reports, ReportStatus.OPEN)));
            progressCard.setValue(String.valueOf(count(reports, ReportStatus.IN_PROGRESS)));
            resolvedCard.setValue(String.valueOf(count(reports, ReportStatus.RESOLVED)));
        } catch (Exception e) {
            shell.toastError("Could not load reports: " + e.getMessage());
        }
    }

    /** Maps the friendly status filter back to an enum, or null for all. */
    private ReportStatus selectedStatus() {
        String value = statusFilter.getValue();
        if (value == null || value.equals("All statuses")) {
            return null;
        }
        return switch (value) {
            case "Open" -> ReportStatus.OPEN;
            case "In progress" -> ReportStatus.IN_PROGRESS;
            case "Resolved" -> ReportStatus.RESOLVED;
            default -> null;
        };
    }

    /** Counts reports in one status for the KPI cards. */
    private long count(List<ProblemReport> reports, ReportStatus status) {
        return reports.stream().filter(report -> report.status() == status).count();
    }

    /** Opens the review dialog where staff answer and re-status a report. */
    private void openReviewDialog(ProblemReport report) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Review " + report.reference());
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Save update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        Label subject = new Label(report.subject());
        subject.getStyleClass().add("section-title");
        subject.setWrapText(true);
        Label meta = new Label(report.studentName() + " · " + report.matricNo() + " · "
                + report.category().label() + " · submitted "
                + report.createdAt().format(DATE_FORMAT));
        meta.getStyleClass().add("muted");
        meta.setWrapText(true);
        HBox heading = new HBox(10, subject, Ui.spacer(), Ui.statusBadge(report.status().label()));
        heading.setAlignment(Pos.CENTER_LEFT);

        Label descriptionTitle = new Label("Student's description");
        descriptionTitle.getStyleClass().add("form-label");
        TextArea description = new TextArea(report.description());
        description.setEditable(false);
        description.setWrapText(true);
        description.setPrefRowCount(5);
        description.getStyleClass().add("form-input");

        ComboBox<ReportStatus> statusBox = new ComboBox<>();
        statusBox.getItems().setAll(ReportStatus.values());
        statusBox.setValue(report.status());
        statusBox.getStyleClass().add("form-combo");
        statusBox.setMaxWidth(Double.MAX_VALUE);

        TextArea responseArea = new TextArea(report.adminResponse() == null ? "" : report.adminResponse());
        responseArea.setPromptText("Explain what you found and what happens next.");
        responseArea.setWrapText(true);
        responseArea.setPrefRowCount(4);
        responseArea.getStyleClass().add("form-input");

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);
        error.setWrapText(true);

        VBox content = new VBox(10, heading, meta, descriptionTitle, description,
                fieldBox("New status", statusBox), fieldBox("Response to the student", responseArea), error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(600);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                reportService.respond(report, statusBox.getValue(), responseArea.getText());
                shell.toast("Report " + report.reference() + " updated. The student was notified.");
                loadData();
            } catch (ValidationException e) {
                error.setText(e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            } catch (Exception e) {
                error.setText("Could not update the report: " + e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    /** Builds a labelled form field that grows with the dialog. */
    private VBox fieldBox(String label, Control control) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, fieldLabel, control);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}
