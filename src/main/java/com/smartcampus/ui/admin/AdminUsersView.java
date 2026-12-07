package com.smartcampus.ui.admin;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.AdminFaceDAO;
import com.smartcampus.model.Admin;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.AuthService;
import com.smartcampus.service.FaceRecognitionException;
import com.smartcampus.service.FaceRecognitionService;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.FaceEnrollmentDialog;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.Ui;
import com.smartcampus.util.Session;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Super-admin staff management and per-admin Face ID enrollment.
 */
public class AdminUsersView extends VBox {

    private final AppShell shell;
    private final Admin current = Session.admin();
    private final AdminDAO adminDAO = new AdminDAO();
    private final AdminFaceDAO adminFaceDAO = new AdminFaceDAO();
    private final AuthService authService = new AuthService();

    private final TableView<Admin> table = new TableView<>();
    private final Label countBadge = Ui.badge("0 staff", "badge-info");
    private final Label myFaceBadge = Ui.badge("Checking…", "badge-muted");
    private final Label myFaceHint = new Label();
    private final Map<Integer, Integer> faceCounts = new HashMap<>();

    /** Builds the staff management page. */
    public AdminUsersView(AppShell shell) {
        this.shell = shell;
        getStyleClass().add("page");
        setSpacing(20);

        getChildren().addAll(buildHeader(), buildMyFaceCard());
        if (current.isSuperAdmin()) {
            getChildren().add(buildTableCard());
        } else {
            getChildren().add(buildProfileCard());
        }
        configureTable();
        loadData();
    }

    /** Page title with add-staff and refresh actions. */
    private HBox buildHeader() {
        Label title = new Label(current.isSuperAdmin() ? "Administrators" : "My staff account");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label(current.isSuperAdmin()
                ? "Create sub-admins and manage staff Face ID sign-in."
                : "Your staff profile and Face ID sign-in.");
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = Ui.secondary("Refresh", Icons.REFRESH);
        refresh.setOnAction(event -> loadData());
        HBox header = new HBox(12, text, spacer, countBadge, refresh);
        header.setAlignment(Pos.CENTER_LEFT);
        if (current.isSuperAdmin()) {
            Button add = Ui.primary("Add sub-admin", Icons.PLUS);
            add.setOnAction(event -> openCreateDialog());
            header.getChildren().add(add);
        }
        return header;
    }

    /** Card showing the signed-in admin's own face enrollment state. */
    private VBox buildMyFaceCard() {
        Label title = Ui.sectionTitle("My Face ID");
        Label copy = new Label("Used for password-free sign-in on the login screen. "
                + "Staff faces are kept in a separate model and never mark student attendance.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);

        myFaceBadge.getStyleClass().setAll("badge", "badge-muted");
        myFaceHint.getStyleClass().add("muted");
        HBox statusRow = new HBox(10, myFaceBadge, myFaceHint);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        Button enroll = Ui.primary("Enroll / update face", Icons.FACE);
        enroll.setOnAction(event -> openFaceDialog(current));
        Button remove = Ui.danger("Remove my face", Icons.TRASH);
        remove.setOnAction(event -> removeFace(current));
        HBox actions = new HBox(10, enroll, remove);
        actions.setAlignment(Pos.CENTER_LEFT);

        return Ui.card(11, title, copy, statusRow, actions);
    }

    /** Side card with the signed-in admin's profile details. */
    private VBox buildProfileCard() {
        Label title = Ui.sectionTitle("Account details");
        VBox details = new VBox(8,
                detail("Full name", current.fullname()),
                detail("Username", current.username()),
                detail("Email", current.email()),
                detail("Access level", current.roleLabel())
        );
        return Ui.card(11, title, details);
    }

    /** One label/value row inside the profile card. */
    private HBox detail(String label, String value) {
        Label name = new Label(label);
        name.getStyleClass().add("stat-label");
        name.setMinWidth(110);
        Label content = new Label(value);
        content.getStyleClass().add("muted");
        HBox row = new HBox(12, name, content);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Staff table card with count badge. */
    private VBox buildTableCard() {
        Label title = Ui.sectionTitle("Staff accounts");
        Label subtitle = new Label("Super admins and sub-admins with their Face ID status.");
        subtitle.getStyleClass().add("section-sub");
        VBox text = new VBox(2, title, subtitle);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPrefHeight(430);
        return Ui.card(12, text, table);
    }

    /** Defines staff columns and face/delete actions. */
    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No staff accounts yet."));

        TableColumn<Admin, String> name = new TableColumn<>("FULL NAME");
        name.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().fullname()));
        name.setMinWidth(170);

        TableColumn<Admin, String> username = new TableColumn<>("USERNAME");
        username.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().username()));
        username.setMinWidth(110);

        TableColumn<Admin, String> email = new TableColumn<>("EMAIL");
        email.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().email()));
        email.setMinWidth(190);

        TableColumn<Admin, String> role = new TableColumn<>("ACCESS LEVEL");
        role.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().roleLabel()));
        role.setMinWidth(140);

        TableColumn<Admin, String> face = new TableColumn<>("FACE ID");
        face.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                faceLabel(faceCounts.getOrDefault(data.getValue().id(), 0))));
        face.setMinWidth(110);

        TableColumn<Admin, Admin> actions = new TableColumn<>("ACTIONS");
        actions.setSortable(false);
        actions.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        actions.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Admin admin, boolean empty) {
                super.updateItem(admin, empty);
                if (empty || admin == null) {
                    setGraphic(null);
                    return;
                }
                HBox box = new HBox(12);
                box.setAlignment(Pos.CENTER_LEFT);
                if (canManageFace(admin)) {
                    Button enroll = Ui.link("Enroll face");
                    enroll.setOnAction(event -> openFaceDialog(admin));
                    Button remove = Ui.link("Remove face");
                    remove.setStyle("-fx-text-fill: #B45309;");
                    remove.setOnAction(event -> removeFace(admin));
                    box.getChildren().addAll(enroll, remove);
                }
                if (current.isSuperAdmin() && !admin.isSuperAdmin() && admin.id() != current.id()) {
                    Button delete = Ui.link("Delete");
                    delete.setStyle("-fx-text-fill: #B91C1C;");
                    delete.setOnAction(event -> deleteAdmin(admin));
                    box.getChildren().add(delete);
                }
                setGraphic(box.getChildren().isEmpty() ? null : box);
            }
        });
        actions.setMinWidth(190);
        actions.setMaxWidth(230);

        table.getColumns().addAll(name, username, email, role, face, actions);
    }

    /** Reloads the staff list and per-admin face counts. */
    private void loadData() {
        try {
            List<Admin> admins = adminDAO.findAll();
            faceCounts.clear();
            for (Admin admin : admins) {
                faceCounts.put(admin.id(), adminFaceDAO.countByAdmin(admin.id()));
            }
            table.setItems(FXCollections.observableArrayList(admins));
            countBadge.setText(admins.size() + (admins.size() == 1 ? " staff account" : " staff accounts"));
            refreshMyFace();
        } catch (SQLException e) {
            shell.toastError("Could not load staff accounts: " + e.getMessage());
        }
    }

    /** Refreshes the signed-in admin's face badge. */
    private void refreshMyFace() {
        try {
            int count = adminFaceDAO.countByAdmin(current.id());
            if (count == 0) {
                myFaceBadge.setText("Not enrolled");
                myFaceBadge.getStyleClass().setAll("badge", "badge-muted");
                myFaceHint.setText("Enroll to use Face ID sign-in.");
            } else {
                myFaceBadge.setText("Face ID active");
                myFaceBadge.getStyleClass().setAll("badge", "badge-success");
                myFaceHint.setText(count + " sample" + (count == 1 ? "" : "s") + " saved.");
            }
        } catch (SQLException e) {
            myFaceBadge.setText("Unavailable");
            myFaceBadge.getStyleClass().setAll("badge", "badge-danger");
            myFaceHint.setText(e.getMessage());
        }
    }

    /** Opens the create-sub-admin dialog. */
    private void openCreateDialog() {
        if (!current.isSuperAdmin()) {
            shell.toastError("Only a super administrator can create sub-admins.");
            return;
        }
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Add sub-admin");
        dialog.initOwner(shell.window());
        ButtonType saveType = new ButtonType("Create sub-admin", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);
        Ui.styleDialog(dialog);

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Mrs. Grace Adeyemi");
        TextField usernameField = new TextField();
        usernameField.setPromptText("e.g. grace.adeyemi");
        TextField emailField = new TextField();
        emailField.setPromptText("e.g. grace@campus.edu");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("At least 6 characters");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Repeat the password");
        CheckBox faceBox = new CheckBox("Enroll this staff member's face now");
        faceBox.setSelected(true);

        for (TextField field : List.of(nameField, usernameField, emailField)) {
            field.getStyleClass().add("form-input");
        }
        for (PasswordField field : List.of(passwordField, confirmField)) {
            field.getStyleClass().add("form-input");
        }

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        HBox nameRow = new HBox(12, fieldBox("Full name", nameField));
        HBox accountRow = new HBox(12, fieldBox("Username", usernameField),
                fieldBox("Staff email", emailField));
        HBox passwordRow = new HBox(12, fieldBox("Password", passwordField),
                fieldBox("Confirm password", confirmField));
        VBox content = new VBox(12, nameRow, accountRow, passwordRow, faceBox, error);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(580);
        dialog.getDialogPane().setContent(content);

        Admin[] created = new Admin[1];
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            error.setVisible(false);
            error.setManaged(false);
            try {
                created[0] = authService.createSubAdmin(nameField.getText(), usernameField.getText(),
                        emailField.getText(), passwordField.getText(), confirmField.getText());
            } catch (Exception e) {
                error.setText(e.getMessage() == null ? "Could not create the sub-admin." : e.getMessage());
                error.setVisible(true);
                error.setManaged(true);
                event.consume();
            }
        });

        dialog.showAndWait();
        if (created[0] != null) {
            loadData();
            if (faceBox.isSelected()) {
                openFaceDialog(created[0]);
            }
            shell.toast(created[0].fullname() + " added as a sub-admin.");
        }
    }

    /** Opens face enrollment for a staff member. */
    private void openFaceDialog(Admin admin) {
        if (!canManageFace(admin)) {
            shell.toastError("You can only manage your own Face ID.");
            return;
        }
        new FaceEnrollmentDialog(shell.window(), SubjectType.ADMIN, admin.id(),
                admin.fullname(), 5).showAndWait();
        loadData();
    }

    /** Deletes a staff member's face samples after confirmation. */
    private void removeFace(Admin admin) {
        if (!canManageFace(admin)) {
            shell.toastError("You can only manage your own Face ID.");
            return;
        }
        if (!Ui.confirm(shell.window(), "Remove Face ID for " + admin.fullname() + "?",
                "The stored samples will be deleted and the staff model will be retrained. "
                        + "They can still sign in with a password.",
                "Remove Face ID")) {
            return;
        }
        try {
            FaceRecognitionService.resetAdminEnrollment(admin.id());
            shell.toast("Face ID removed for " + admin.fullname() + ".");
            loadData();
        } catch (FaceRecognitionException e) {
            shell.toastError(e.getMessage());
        }
    }

    /** Deletes a sub-admin account after confirmation. */
    private void deleteAdmin(Admin admin) {
        if (!current.isSuperAdmin() || admin.isSuperAdmin() || admin.id() == current.id()) {
            shell.toastError("Only sub-admins can be deleted.");
            return;
        }
        if (!Ui.confirm(shell.window(), "Delete " + admin.fullname() + "?",
                "The staff account and its Face ID samples will be removed. This cannot be undone.",
                "Delete sub-admin")) {
            return;
        }
        try {
            FaceRecognitionService.resetAdminEnrollment(admin.id());
            if (adminDAO.deleteSubAdmin(admin.id())) {
                shell.toast("Sub-admin deleted.");
            } else {
                shell.toastError("That account is not a sub-admin.");
            }
            loadData();
        } catch (Exception e) {
            shell.toastError("Could not delete the sub-admin: " + e.getMessage());
        }
    }

    /** True when the current admin may manage the target's face data. */
    private boolean canManageFace(Admin admin) {
        return current.isSuperAdmin() || admin.id() == current.id();
    }

    /** Formats a face-sample count for the table. */
    private String faceLabel(int count) {
        return count == 0 ? "Not enrolled" : count + " samples";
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
}
