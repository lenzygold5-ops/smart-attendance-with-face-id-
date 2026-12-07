package com.smartcampus.ui;

import com.smartcampus.App;
import com.smartcampus.model.Student;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.AuthService;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.List;

/**
 * Student self-registration form.
 * Validates profile fields, creates the account and optionally opens the
 * face-enrollment flow when the user opts in.
 */
public class RegisterView extends HBox {

    private final App app;
    private final AuthService authService = new AuthService();

    private final TextField fullnameField = new TextField();
    private final TextField matricField = new TextField();
    private final TextField emailField = new TextField();
    private final ComboBox<String> departmentBox = new ComboBox<>();
    private final ComboBox<Integer> levelBox = new ComboBox<>();
    private final PasswordField passwordField = new PasswordField();
    private final PasswordField confirmField = new PasswordField();
    private final CheckBox faceSetupBox = new CheckBox("Set up Face ID after creating my account");
    private final Label errorLabel = new Label();
    private final Button createButton = Ui.primary("Create my account", Icons.ARROW_RIGHT);

    /** Builds the registration screen with the hero/step panel and form. */
    public RegisterView(App app) {
        this.app = app;
        getStyleClass().add("login-page");
        setFillHeight(true);

        StackPane hero = buildHero();
        HBox.setHgrow(hero, Priority.ALWAYS);
        VBox side = buildForm();
        getChildren().addAll(hero, side);
        Platform.runLater(fullnameField::requestFocus);
    }

    /** Left-hand panel explaining the three registration steps. */
    private StackPane buildHero() {
        StackPane hero = new StackPane();
        hero.getStyleClass().add("login-hero");
        hero.setMinWidth(430);
        Circle orb = new Circle(170);
        orb.getStyleClass().add("hero-orb");
        StackPane.setAlignment(orb, Pos.TOP_RIGHT);
        orb.setTranslateX(95);
        orb.setTranslateY(-110);

        StackPane mark = new StackPane(new Label("SC"));
        mark.getStyleClass().add("hero-logo");
        Label name = new Label("Smart Campus");
        name.getStyleClass().add("hero-brand-name");
        Label sub = new Label("ASSISTANT");
        sub.getStyleClass().add("hero-brand-sub");
        VBox brandText = new VBox(0, name, sub);
        HBox brand = new HBox(11, mark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("Back to sign in");
        back.setGraphic(Icons.of(Icons.ARROW_RIGHT, 14));
        back.getStyleClass().add("hero-back");
        back.setOnAction(event -> app.showLogin());

        Label headline = new Label("Start your\ncampus story.");
        headline.getStyleClass().add("hero-headline");
        Label copy = new Label("Create your student profile to register courses, track your GPA "
                + "and sign in with Face ID.");
        copy.getStyleClass().add("hero-copy");
        copy.setWrapText(true);
        copy.setMaxWidth(360);

        VBox steps = new VBox(16,
                step("01", "Create your profile", "Use the details on your admission letter."),
                step("02", "Register your courses", "Build your semester load in a few clicks."),
                step("03", "Add Face ID", "Quick sign-in and in-class attendance verification.")
        );

        Region spacerTop = new Region();
        VBox.setVgrow(spacerTop, Priority.ALWAYS);
        Region spacerBottom = new Region();
        VBox.setVgrow(spacerBottom, Priority.ALWAYS);

        VBox content = new VBox(0, brand, gap(34), back, spacerTop, headline, copy, gap(28), steps,
                spacerBottom, new Label("Your data stays on your campus network."));
        content.getStyleClass().add("hero-register");
        content.setMaxWidth(460);
        content.setMaxHeight(Double.MAX_VALUE);
        content.setPadding(new Insets(44, 48, 38, 48));
        StackPane.setAlignment(content, Pos.CENTER_LEFT);
        hero.getChildren().addAll(orb, content);
        return hero;
    }

    /** One numbered step row in the hero panel. */
    private HBox step(String number, String title, String description) {
        Label numberLabel = new Label(number);
        numberLabel.getStyleClass().add("step-number");
        StackPane numberBox = new StackPane(numberLabel);
        numberBox.getStyleClass().add("step-box");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("hero-feature-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("hero-feature-copy");
        VBox text = new VBox(2, titleLabel, descriptionLabel);
        HBox row = new HBox(12, numberBox, text);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Scrollable registration form with all profile fields. */
    private VBox buildForm() {
        VBox wrapper = new VBox();
        wrapper.getStyleClass().add("login-form-side");
        wrapper.setAlignment(Pos.CENTER);
        wrapper.setPadding(new Insets(26, 40, 26, 40));
        wrapper.setMinWidth(640);
        wrapper.setPrefWidth(700);
        wrapper.setMaxWidth(760);

        Label eyebrow = new Label("NEW STUDENT");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Create your portal account");
        title.getStyleClass().add("auth-title");
        Label subtitle = new Label("It takes less than a minute. Your matric number must be unique.");
        subtitle.getStyleClass().add("auth-subtitle");
        subtitle.setWrapText(true);

        VBox form = new VBox(0);
        form.setMaxWidth(560);
        faceSetupBox.setSelected(true);

        form.getChildren().addAll(
                field("Full name", fullnameField, "e.g. Amina Bello"),
                gap(13),
                twoColumns(
                        fieldBox("Matric number", matricField, "e.g. CSC/2024/001"),
                        fieldBox("Email address", emailField, "you@campus.edu")
                ),
                gap(13),
                twoColumns(
                        comboBox("Department", departmentBox,
                                List.of("Computer Science", "Software Engineering", "Cyber Security",
                                        "Mathematics", "Statistics", "Physics", "General Studies")),
                        levelBox("Level", levelBox)
                ),
                gap(13),
                twoColumns(
                        fieldBox("Password", passwordField, "At least 6 characters"),
                        fieldBox("Confirm password", confirmField, "Repeat your password")
                ),
                gap(8),
                Ui.muted("Passwords are hashed with BCrypt before they are saved."),
                gap(10),
                faceSetupBox,
                gap(12),
                errorLabel,
                gap(18),
                createButton,
                gap(14),
                signInRow()
        );
        errorLabel.getStyleClass().add("form-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        createButton.setMaxWidth(Double.MAX_VALUE);
        createButton.setPrefHeight(46);
        createButton.setOnAction(event -> register());

        ScrollPane scroll = new ScrollPane(new VBox(form));
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("form-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        scroll.setMaxHeight(Double.MAX_VALUE);

        StackPane crown = new StackPane(Icons.of(Icons.GRADUATION, 26));
        crown.getStyleClass().add("form-icon");

        VBox header = new VBox(0,
                new HBox(12, crown, new VBox(2, eyebrow, title)),
                gap(8),
                subtitle,
                gap(24)
        );
        header.setMaxWidth(560);

        wrapper.getChildren().addAll(header, scroll);
        return wrapper;
    }

    /** Footer link back to the sign-in screen. */
    private HBox signInRow() {
        Label text = new Label("Already have an account?");
        text.getStyleClass().add("muted");
        Button signIn = Ui.link("Sign in");
        signIn.setOnAction(event -> app.showLogin());
        HBox row = new HBox(5, text, signIn);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Labelled text-field wrapper (delegates to {@link #fieldBox}). */
    private VBox field(String label, TextField field, String prompt) {
        return fieldBox(label, field, prompt);
    }

    /** Builds a label above a text field with a prompt. */
    private VBox fieldBox(String label, TextField field, String prompt) {
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        field.setPromptText(prompt);
        field.getStyleClass().add("form-input");
        field.setPrefHeight(42);
        VBox box = new VBox(6, fieldLabel, field);
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    /** Builds a labelled string combo box. */
    private VBox comboBox(String label, ComboBox<String> box, List<String> values) {
        box.getItems().setAll(values);
        box.setEditable(true);
        box.setPromptText("Select or type");
        box.getStyleClass().add("form-combo");
        box.setMaxWidth(Double.MAX_VALUE);
        box.setPrefHeight(42);
        box.setVisibleRowCount(7);
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        VBox wrapper = new VBox(6, fieldLabel, box);
        wrapper.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    /** Builds the labelled level combo box. */
    private VBox levelBox(String label, ComboBox<Integer> box) {
        box.getItems().setAll(100, 200, 300, 400, 500);
        box.getSelectionModel().select(Integer.valueOf(100));
        box.getStyleClass().add("form-combo");
        box.setMaxWidth(Double.MAX_VALUE);
        box.setPrefHeight(42);
        Label fieldLabel = new Label(label);
        fieldLabel.getStyleClass().add("form-label");
        VBox wrapper = new VBox(6, fieldLabel, box);
        wrapper.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    /** Puts two form fields side by side at equal width. */
    private HBox twoColumns(VBox left, VBox right) {
        HBox row = new HBox(12, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);
        right.setMaxWidth(Double.MAX_VALUE);
        return row;
    }

    /** Validates the form, creates the account and optionally starts face setup. */
    private void register() {
        hideError();
        if (confirmationMismatch()) {
            showError("Passwords do not match.");
            return;
        }
        String department = departmentBox.getEditor().getText();
        if (department == null || department.isBlank()) {
            department = departmentBox.getValue();
        }
        Integer level = levelBox.getValue();
        if (level == null) {
            showError("Select your level.");
            return;
        }

        createButton.setDisable(true);
        createButton.setText("Creating account…");
        String finalDepartment = department;
        Task<Student> task = new Task<>() {
            @Override
            protected Student call() throws Exception {
                return authService.register(
                        fullnameField.getText(),
                        matricField.getText(),
                        emailField.getText(),
                        finalDepartment,
                        level,
                        passwordField.getText(),
                        confirmField.getText()
                );
            }
        };
        task.setOnSucceeded(event -> {
            createButton.setDisable(false);
            createButton.setText("Create my account");
            Student student = task.getValue();
            if (faceSetupBox.isSelected()) {
                new FaceEnrollmentDialog(getScene() == null ? null : getScene().getWindow(),
                        SubjectType.STUDENT, student.id(), student.fullname(), 5).showAndWait();
            }
            Ui.info(getScene() == null ? null : getScene().getWindow(), "Account created",
                    "Welcome to Smart Campus, " + student.firstName()
                            + ". Sign in with your email, password or registered face to continue.");
            app.showLogin();
        });
        task.setOnFailed(event -> {
            createButton.setDisable(false);
            createButton.setText("Create my account");
            Throwable error = task.getException();
            while (error.getCause() != null && error.getCause() != error) {
                error = error.getCause();
            }
            showError(error.getMessage() == null ? "Registration failed. Please try again." : error.getMessage());
        });
        Thread thread = new Thread(task, "register");
        thread.setDaemon(true);
        thread.start();
    }

    /** Convenience check for mismatched password confirmation. */
    private boolean confirmationMismatch() {
        return passwordField.getText() != null && confirmField.getText() != null
                && !passwordField.getText().equals(confirmField.getText());
    }

    /** Shows an inline registration error. */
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
}
