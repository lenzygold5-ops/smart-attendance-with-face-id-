package com.smartcampus.ui;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.CameraSession;
import com.smartcampus.util.AppConfig;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.sql.SQLException;
import java.util.function.Consumer;

/**
 * Camera dialog that recognizes either a student or a staff member and signs them in.
 */
public class FaceLoginDialog extends Dialog<Void> {

    /** Successful sign-in identity (exactly one of the fields is non-null). */
    public record Result(Student student, Admin admin) {
    }

    private static final int MATCH_STREAK = 3;

    private final Consumer<Result> onSuccess;
    private final int cameraIndex = AppConfig.getInt("face.camera.index", 0);
    private final ImageView preview = new ImageView();
    private final StackPane previewStack = new StackPane();
    private final Label status = new Label("Starting the camera…");

    private CameraSession session;
    private boolean completed;
    private int consecutiveMatches;
    private SubjectType streakType;
    private Integer streakId;

    /** Opens the Face ID sign-in dialog and invokes the callback on a match. */
    public FaceLoginDialog(Window owner, Consumer<Result> onSuccess) {
        this.onSuccess = onSuccess;
        setTitle("Sign in with Face ID");
        initOwner(owner);
        setResizable(false);
        getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        Ui.styleDialog(this);

        Label title = new Label("Look at the camera to sign in");
        title.getStyleClass().add("section-title");
        Label copy = new Label("Registered students and staff can sign in here. Hold still until "
                + "your name appears.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);

        preview.setPreserveRatio(true);
        preview.setFitWidth(480);
        preview.setFitHeight(330);
        preview.setVisible(false);

        previewStack.getStyleClass().add("camera-frame");
        previewStack.setPrefSize(480, 330);
        previewStack.setMinSize(480, 330);
        VBox placeholder = new VBox(8, Icons.of(Icons.FACE, 40),
                new Label("Camera preview will appear here"));
        placeholder.setAlignment(Pos.CENTER);
        placeholder.getChildren().get(1).getStyleClass().add("muted");
        previewStack.getChildren().addAll(preview, placeholder);
        previewStack.getProperties().put("placeholder", placeholder);

        status.getStyleClass().add("muted");
        status.setWrapText(true);
        Button retry = Ui.link("Restart camera");
        retry.setOnAction(event -> startCamera());

        VBox content = new VBox(10, title, copy, previewStack, status, retry);
        content.setPadding(new Insets(4, 2, 2, 2));
        content.setPrefWidth(500);
        getDialogPane().setContent(content);
        getDialogPane().setPrefWidth(540);

        setOnShown(event -> startCamera());
        setOnHidden(event -> stopCamera());
    }

    /** Starts the camera in login mode with the admin model checked first. */
    private void startCamera() {
        if (completed) {
            return;
        }
        stopCamera();
        consecutiveMatches = 0;
        streakType = null;
        streakId = null;
        showStatus("Looking for a registered face…", "#64748B");
        session = new CameraSession(cameraIndex, CameraSession.Mode.LOGIN,
                new CameraSession.Listener() {
                    @Override
                    public void onFrame(CameraSession.FrameUpdate update) {
                        preview.setImage(update.image());
                        preview.setVisible(true);
                        hidePlaceholder();
                        handleMatch(update);
                    }

                    @Override
                    public void onError(String message) {
                        showStatus(message, "#B91C1C");
                        stopCamera();
                    }
                });
        session.start();
    }

    /** Reacts to a confident recognition and completes sign-in. */
    private void handleMatch(CameraSession.FrameUpdate update) {
        if (completed || update.subjectId() == null || update.subjectType() == null) {
            consecutiveMatches = 0;
            streakType = null;
            streakId = null;
            if (!completed) {
                showStatus("No registered face recognized yet. Keep your face in view.", "#64748B");
            }
            return;
        }
        if (update.subjectType() == streakType && update.subjectId().equals(streakId)) {
            consecutiveMatches++;
        } else {
            streakType = update.subjectType();
            streakId = update.subjectId();
            consecutiveMatches = 1;
        }
        showStatus("Recognizing " + update.subjectName() + "…", "#1D4ED8");
        if (consecutiveMatches < MATCH_STREAK) {
            return;
        }
        complete(update.subjectType(), update.subjectId());
    }

    /** Loads the matched subject and passes the result to the callback. */
    private void complete(SubjectType type, int id) {
        completed = true;
        stopCamera();
        try {
            Result result;
            if (type == SubjectType.ADMIN) {
                Admin admin = new AdminDAO().findById(id).orElse(null);
                if (admin == null) {
                    completed = false;
                    showStatus("That staff account no longer exists.", "#B91C1C");
                    return;
                }
                result = new Result(null, admin);
            } else {
                Student student = new StudentDAO().findById(id).orElse(null);
                if (student == null) {
                    completed = false;
                    showStatus("That student account no longer exists.", "#B91C1C");
                    return;
                }
                result = new Result(student, null);
            }
            close();
            Platform.runLater(() -> onSuccess.accept(result));
        } catch (SQLException e) {
            completed = false;
            showStatus("Could not load the signed-in account: " + e.getMessage(), "#B91C1C");
        }
    }

    /** Shows a status line in the supplied CSS colour. */
    private void showStatus(String message, String color) {
        status.setText(message);
        status.setStyle("-fx-text-fill: " + color + ";");
    }

    /** Stops and releases the camera session. */
    private void stopCamera() {
        if (session != null) {
            session.close();
            session = null;
        }
        preview.setVisible(false);
        Object placeholder = previewStack.getProperties().get("placeholder");
        if (placeholder instanceof VBox box) {
            box.setVisible(true);
            box.setManaged(true);
        }
    }

    /** Removes the preview placeholder once frames arrive. */
    private void hidePlaceholder() {
        Object placeholder = previewStack.getProperties().get("placeholder");
        if (placeholder instanceof VBox box) {
            box.setVisible(false);
            box.setManaged(false);
        }
    }
}
