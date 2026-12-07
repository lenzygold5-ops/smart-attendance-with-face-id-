package com.smartcampus.ui;

import com.smartcampus.App;
import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;
import com.smartcampus.service.AuthService;
import com.smartcampus.util.AppConfig;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/**
 * Login screen for students and staff.
 * Supports password sign-in, student self-registration and Face ID sign-in
 * against the separate staff/admin model.
 */
public class LoginView extends HBox {

    private final App app;
    private final AuthService authService = new AuthService();

    private final TextField identifierField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Label errorLabel = new Label();
    private final Label identifierLabel = new Label("Matric number or email");
    private final Button signInButton = Ui.primary("Sign in", Icons.ARROW_RIGHT);
    private HBox registerRow;
    private boolean adminMode;

    /** Builds the login screen with hero panel and credentials form. */
    public LoginView(App app) {
        this.app = app;
        getStyleClass().add("login-page");
        setFillHeight(true);

        StackPane hero = buildHero();
        HBox.setHgrow(hero, Priority.ALWAYS);

        VBox formSide = buildFormSide();

        getChildren().addAll(hero, formSide);
        Platform.runLater(identifierField::requestFocus);
    }

    /** Left-hand marketing panel with brand and feature highlights. */
    private StackPane buildHero() {
        StackPane hero = new StackPane();
        hero.getStyleClass().add("login-hero");
        hero.setMinWidth(470);

        Circle orbOne = new Circle(210);
        orbOne.getStyleClass().add("hero-orb");
        StackPane.setAlignment(orbOne, Pos.TOP_RIGHT);
        orbOne.setTranslateX(140);
        orbOne.setTranslateY(-160);
        Circle orbTwo = new Circle(130);
        orbTwo.getStyleClass().add("hero-orb");
        orbTwo.setOpacity(0.7);
        StackPane.setAlignment(orbTwo, Pos.BOTTOM_LEFT);
        orbTwo.setTranslateX(-70);
        orbTwo.setTranslateY(90);
        Circle orbThree = new Circle(60);
        orbThree.getStyleClass().add("hero-orb");
        orbThree.setOpacity(0.5);
        StackPane.setAlignment(orbThree, Pos.BOTTOM_RIGHT);
        orbThree.setTranslateX(-60);
        orbThree.setTranslateY(-90);

        HBox brand = buildBrand();
        Label headline = new Label("One campus.\nOne smart portal.");
        headline.getStyleClass().add("hero-headline");
        Label copy = new Label("Attendance, results and campus life in a single, "
                + "secure workspace built for the way you learn.");
        copy.getStyleClass().add("hero-copy");
        copy.setWrapText(true);
        copy.setMaxWidth(430);

        VBox features = new VBox(16,
                feature(Icons.FACE, "Face ID sign-in", "Students and staff can sign in with a glance."),
                feature(Icons.CHART, "GPA & analytics", "Track results, CGPA and semester trends."),
                feature(Icons.QR, "QR backup passes", "A safe fallback when the camera can't see you.")
        );

        Region spacerOne = new Region();
        VBox.setVgrow(spacerOne, Priority.ALWAYS);
        Region spacerTwo = new Region();
        VBox.setVgrow(spacerTwo, Priority.ALWAYS);

        Label footer = new Label("Built for students, teachers and administrators.");
        footer.getStyleClass().add("hero-footer");

        VBox content = new VBox(0, brand, spacerOne, headline, copy, gap(26), features, spacerTwo, footer);
        content.setMaxWidth(520);
        content.setPadding(new Insets(34, 44, 30, 44));
        StackPane.setAlignment(content, Pos.CENTER_LEFT);

        hero.getChildren().addAll(orbOne, orbTwo, orbThree, content);
        return hero;
    }

    /** Product mark and name shown in the hero panel. */
    private HBox buildBrand() {
        StackPane mark = new StackPane(new Label("SC"));
        mark.getStyleClass().add("hero-logo");
        Label name = new Label("Smart Campus");
        name.getStyleClass().add("hero-brand-name");
        Label sub = new Label("ASSISTANT");
        sub.getStyleClass().add("hero-brand-sub");
        VBox text = new VBox(0, name, sub);
        HBox brand = new HBox(11, mark, text);
        brand.setAlignment(Pos.CENTER_LEFT);
        return brand;
    }

    /** One icon/title/description row in the hero feature list. */
    private HBox feature(String icon, String title, String description) {
        StackPane iconBox = new StackPane(Icons.of(icon, 20));
        iconBox.getStyleClass().add("hero-feature-icon");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("hero-feature-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("hero-feature-copy");
        VBox text = new VBox(2, titleLabel, descriptionLabel);
        HBox row = new HBox(12, iconBox, text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Right-hand sign-in form, including role toggle and demo shortcuts. */
    private VBox buildFormSide() {
        VBox form = new VBox(0);
        form.setMaxWidth(430);
        form.setMinWidth(360);

        Label eyebrow = new Label("WELCOME BACK");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Sign in to your portal");
        title.getStyleClass().add("auth-title");
        Label subtitle = new Label("Use your campus credentials to continue.");
        subtitle.getStyleClass().add("auth-subtitle");

        ToggleGroup roleGroup = new ToggleGroup();
        ToggleButton studentTab = new ToggleButton("Student");
        ToggleButton adminTab = new ToggleButton("Administrator");
        studentTab.setToggleGroup(roleGroup);
        adminTab.setToggleGroup(roleGroup);
        studentTab.setSelected(true);
        studentTab.getStyleClass().add("role-toggle");
        adminTab.getStyleClass().add("role-toggle");
        HBox roleSwitch = new HBox(4, studentTab, adminTab);
        roleSwitch.getStyleClass().add("role-switch");
        HBox.setHgrow(studentTab, Priority.ALWAYS);
        HBox.setHgrow(adminTab, Priority.ALWAYS);
        studentTab.setMaxWidth(Double.MAX_VALUE);
        adminTab.setMaxWidth(Double.MAX_VALUE);

        identifierLabel.getStyleClass().add("form-label");
        identifierField.getStyleClass().add("form-input");
        identifierField.setPromptText("e.g. CSC/2024/001 or you@campus.edu");
        identifierField.setPrefHeight(44);

        Label passwordLabel = new Label("Password");
        passwordLabel.getStyleClass().add("form-label");
        passwordField.getStyleClass().add("form-input");
        passwordField.setPromptText("Enter your password");
        passwordField.setPrefHeight(44);

        errorLabel.getStyleClass().add("form-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        signInButton.setMaxWidth(Double.MAX_VALUE);
        signInButton.setPrefHeight(46);
        signInButton.setOnAction(event -> attemptLogin());

        Label faceIcon = new Label();
        faceIcon.setGraphic(Icons.of(Icons.FACE, 15));
        Button faceSignIn = Ui.link("Sign in with Face ID");
        faceSignIn.setOnAction(event -> openFaceLogin());
        HBox faceRow = new HBox(7, faceIcon, faceSignIn,
                new Label("· students and staff"));
        faceRow.setAlignment(Pos.CENTER_LEFT);
        ((Label) faceRow.getChildren().get(2)).getStyleClass().add("muted");

        Label newHere = new Label("New here?");
        newHere.getStyleClass().add("muted");
        Button create = Ui.link("Create a student account");
        create.setOnAction(event -> app.showRegister());
        registerRow = new HBox(5, newHere, create);
        registerRow.setId("registerRow");
        registerRow.setAlignment(Pos.CENTER_LEFT);

        VBox demo = buildDemoBox();

        HBox footer = new HBox(6, new Label("Protected by BCrypt password hashing."));
        footer.getStyleClass().add("auth-footer");

        roleGroup.selectedToggleProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue == null) {
                oldValue.setSelected(true);
                return;
            }
            adminMode = newValue == adminTab;
            identifierLabel.setText(adminMode ? "Username or email" : "Matric number or email");
            identifierField.setPromptText(adminMode
                    ? "e.g. admin or admin@campus.edu"
                    : "e.g. CSC/2024/001 or you@campus.edu");
            registerRow.setVisible(!adminMode);
            registerRow.setManaged(!adminMode);
        });

        form.getChildren().addAll(
                eyebrow,
                gap(8),
                title,
                gap(6),
                subtitle,
                gap(18),
                roleSwitch,
                gap(18),
                identifierLabel,
                gap(7),
                identifierField,
                gap(16),
                passwordLabel,
                gap(7),
                passwordField,
                gap(12),
                errorLabel,
                gap(16),
                signInButton,
                gap(11),
                faceRow,
                gap(14),
                registerRow,
                gap(14),
                demo,
                gap(14),
                footer
        );

        VBox wrapper = new VBox(form);
        wrapper.setAlignment(Pos.CENTER);
        wrapper.setPadding(new Insets(24));
        wrapper.setMinWidth(540);
        wrapper.setPrefWidth(560);
        wrapper.setMaxWidth(600);
        wrapper.getStyleClass().add("login-form-side");
        return wrapper;
    }

    /** Demo credentials box shown when demo mode is enabled. */
    private VBox buildDemoBox() {
        if (!AppConfig.getBoolean("demo.enabled", true)) {
            return new VBox();
        }
        Label heading = new Label("DEMO ACCESS");
        heading.getStyleClass().add("demo-heading");
        Button student = demoButton("Student", "student@campus.edu / student123", false);
        Button admin = demoButton("Admin", "admin / admin123", true);
        HBox buttons = new HBox(8, student, admin);
        Label hint = new Label("Click a card to fill the form instantly.");
        hint.getStyleClass().add("demo-hint");
        VBox box = new VBox(9, heading, buttons, hint);
        box.getStyleClass().add("demo-box");
        return box;
    }

    /** One-click demo login button for a role. */
    private Button demoButton(String role, String credentials, boolean admin) {
        Label roleLabel = new Label(role);
        roleLabel.getStyleClass().add("demo-role");
        Label creds = new Label(credentials);
        creds.getStyleClass().add("demo-credentials");
        VBox content = new VBox(2, roleLabel, creds);
        Button button = new Button();
        button.setGraphic(content);
        button.getStyleClass().add("demo-button");
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        button.setOnAction(event -> fillDemo(admin));
        return button;
    }

    /** Fills the form with the demo account for the chosen role. */
    private void fillDemo(boolean admin) {
        adminMode = admin;
        if (admin) {
            identifierField.setText("admin");
            passwordField.setText("admin123");
        } else {
            identifierField.setText("student@campus.edu");
            passwordField.setText("student123");
        }
        // Toggle the matching tab visually by selecting the button in the switch.
        HBox switchBox = (HBox) lookup(".role-switch");
        if (switchBox != null && switchBox.getChildren().size() == 2) {
            ((ToggleButton) switchBox.getChildren().get(admin ? 1 : 0)).setSelected(true);
        }
        identifierLabel.setText(admin ? "Username or email" : "Matric number or email");
        hideError();
    }

    /** Validates input, signs in off the FX thread and routes to the right home. */
    private void attemptLogin() {
        hideError();
        String identifier = identifierField.getText();
        String password = passwordField.getText();
        if (identifier == null || identifier.isBlank()) {
            showError(adminMode ? "Enter your administrator username or email."
                    : "Enter your matric number or email.");
            return;
        }
        if (password == null || password.isEmpty()) {
            showError("Enter your password.");
            return;
        }

        signInButton.setDisable(true);
        signInButton.setText("Signing in…");
        Task<Object> task = new Task<>() {
            @Override
            protected Object call() throws Exception {
                if (adminMode) {
                    return authService.loginAdmin(identifier, password);
                }
                return authService.loginStudent(identifier, password);
            }
        };
        task.setOnSucceeded(event -> {
            Object result = task.getValue();
            if (result instanceof Student student) {
                app.showStudentHome(student);
            } else if (result instanceof Admin admin) {
                app.showAdminHome(admin);
            }
        });
        task.setOnFailed(event -> {
            signInButton.setDisable(false);
            signInButton.setText("Sign in");
            Throwable error = task.getException();
            while (error.getCause() != null && error.getCause() != error) {
                error = error.getCause();
            }
            showError(error.getMessage() == null ? "Sign in failed. Please try again." : error.getMessage());
        });
        Thread thread = new Thread(task, "login");
        thread.setDaemon(true);
        thread.start();
    }

    /** Opens the camera dialog for Face ID sign-in. */
    private void openFaceLogin() {
        hideError();
        FaceLoginDialog dialog = new FaceLoginDialog(getScene() == null ? null : getScene().getWindow(),
                result -> {
                    if (result.student() != null) {
                        app.showStudentHome(result.student());
                    } else if (result.admin() != null) {
                        app.showAdminHome(result.admin());
                    }
                });
        dialog.showAndWait();
    }

    /** Shows an inline validation/login error. */
    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    /** Hides and clears the inline error label. */
    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    /** Creates a fixed-height vertical spacer. */
    private Region gap(double height) {
        Region region = new Region();
        region.setMinHeight(height);
        region.setPrefHeight(height);
        return region;
    }

    /** Keeps the hero/form split responsive as the window is resized. */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (registerRow != null) {
            // Keeps the form compact on the admin tab.
            registerRow.setVisible(!adminMode);
            registerRow.setManaged(!adminMode);
        }
    }
}
