package com.smartcampus.ui;

import com.smartcampus.dao.AdminFaceDAO;
import com.smartcampus.dao.FaceDAO;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.CameraSession;
import com.smartcampus.service.FaceRecognitionException;
import com.smartcampus.service.FaceRecognitionService;
import com.smartcampus.util.AppConfig;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.sql.SQLException;

/**
 * Reusable webcam enrollment dialog for students and staff. Samples are saved as
 * they are captured, and the matching model is retrained in the background.
 */
public class FaceEnrollmentDialog extends Dialog<Void> {

    private final SubjectType type;
    private final int subjectId;
    private final String subjectName;
    private final int targetSamples;
    private final FaceDAO faceDAO = new FaceDAO();
    private final AdminFaceDAO adminFaceDAO = new AdminFaceDAO();
    private final int cameraIndex = AppConfig.getInt("face.camera.index", 0);

    private final ImageView preview = new ImageView();
    private final StackPane previewStack = new StackPane();
    private final Label status = new Label("Starting the camera…");
    private final Label countLabel = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final Button captureButton = Ui.secondary("Capture sample", Icons.CAMERA);
    private final ButtonType finishType = new ButtonType("Save & finish", ButtonBar.ButtonData.OK_DONE);

    private CameraSession session;
    private boolean busy;
    private int sampleCount;

    /**
     * Opens the enrollment dialog for a student or staff member.
     * Captures the required samples, trains the model and closes on success.
     */
    public FaceEnrollmentDialog(Window owner, SubjectType type, int subjectId,
                                String subjectName, int targetSamples) {
        this.type = type;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.targetSamples = Math.max(2, targetSamples);
        setTitle("Register Face ID");
        initOwner(owner);
        setResizable(false);
        getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, finishType);
        Ui.styleDialog(this);

        Label title = new Label("Register Face ID for " + subjectName);
        title.getStyleClass().add("section-title");
        Label copy = new Label("Capture at least two clear samples. Your face is used for "
                + (type == SubjectType.ADMIN
                ? "staff sign-in. It is never used to mark attendance."
                : "face sign-in and in-class attendance. You still cannot mark yourself present."));
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);

        preview.setPreserveRatio(true);
        preview.setFitWidth(480);
        preview.setFitHeight(330);
        preview.setVisible(false);

        previewStack.getStyleClass().add("camera-frame");
        previewStack.setPrefSize(480, 330);
        previewStack.setMinSize(480, 330);
        VBox placeholder = new VBox(8, Icons.of(Icons.CAMERA, 40),
                new Label("Camera preview will appear here"));
        placeholder.setAlignment(Pos.CENTER);
        placeholder.getChildren().get(1).getStyleClass().add("muted");
        previewStack.getChildren().addAll(preview, placeholder);
        previewStack.getProperties().put("placeholder", placeholder);

        countLabel.getStyleClass().add("stat-label");
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("progress-success");
        status.getStyleClass().add("muted");
        status.setWrapText(true);

        captureButton.setMaxWidth(Double.MAX_VALUE);
        captureButton.setOnAction(event -> captureSample());
        Button stop = Ui.link("Stop camera");
        stop.setOnAction(event -> stopCamera());
        HBox controls = new HBox(10, captureButton, stop);
        controls.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(captureButton, javafx.scene.layout.Priority.ALWAYS);

        VBox content = new VBox(10, title, copy, previewStack, countLabel, progress,
                controls, status);
        content.setPadding(new Insets(4, 2, 2, 2));
        content.setPrefWidth(500);
        getDialogPane().setContent(content);
        getDialogPane().setPrefWidth(540);

        Button finish = (Button) getDialogPane().lookupButton(finishType);
        finish.addEventFilter(ActionEvent.ACTION, event -> {
            if (sampleCount < 2) {
                event.consume();
                showStatus("Capture at least two samples before finishing.", "#B91C1C");
            } else if (busy) {
                event.consume();
                showStatus("Saving your samples. Wait a moment…", "#1D4ED8");
            }
        });

        setOnShown(event -> startCamera());
        setOnHidden(event -> stopCamera());
        refreshCount();
    }

    /** Starts the camera thread and pushes frames into the preview. */
    private void startCamera() {
        stopCamera();
        session = new CameraSession(cameraIndex, CameraSession.Mode.ENROLLMENT,
                new CameraSession.Listener() {
                    @Override
                    public void onFrame(CameraSession.FrameUpdate update) {
                        preview.setImage(update.image());
                        preview.setVisible(true);
                        hidePlaceholder();
                    }

                    @Override
                    public void onError(String message) {
                        showStatus(message, "#B91C1C");
                        stopCamera();
                    }
                });
        session.start();
        showStatus("Look straight at the camera, then capture a sample.", "#64748B");
        updateButtons();
    }

    /** Saves the current face as a sample and reports progress. */
    private void captureSample() {
        if (session == null) {
            showStatus("Start the camera before capturing a sample.", "#B91C1C");
            return;
        }
        if (sampleCount >= targetSamples) {
            showStatus("You already have enough samples. Choose Save & finish.", "#B45309");
            return;
        }
        captureButton.setDisable(true);
        try {
            CameraSession.CapturedFace captured = session.capture();
            try {
                String path = FaceRecognitionService.saveFaceImage(type, subjectId, captured.grayFace());
                if (type == SubjectType.ADMIN) {
                    adminFaceDAO.add(subjectId, path);
                } else {
                    faceDAO.add(subjectId, path);
                }
            } finally {
                captured.grayFace().close();
            }
            refreshCount();
            showStatus("Sample saved. Turn your head slightly and capture again.", "#047857");
            trainModel();
        } catch (FaceRecognitionException e) {
            showStatus(e.getMessage(), "#B91C1C");
        } catch (SQLException e) {
            showStatus("Could not save the face sample: " + e.getMessage(), "#B91C1C");
        } finally {
            updateButtons();
        }
    }

    /** Retrains the appropriate recognizer once enough samples exist. */
    private void trainModel() {
        if (sampleCount < 2) {
            updateButtons();
            return;
        }
        busy = true;
        updateButtons();
        Task<FaceRecognitionService.TrainingResult> task = new Task<>() {
            @Override
            protected FaceRecognitionService.TrainingResult call() throws Exception {
                return type == SubjectType.ADMIN
                        ? FaceRecognitionService.trainAdminModel()
                        : FaceRecognitionService.trainModel();
            }
        };
        task.setOnSucceeded(event -> {
            busy = false;
            FaceRecognitionService.TrainingResult result = task.getValue();
            showStatus("Face model updated with " + result.images() + " images. You can finish now.",
                    "#047857");
            updateButtons();
        });
        task.setOnFailed(event -> {
            busy = false;
            Throwable error = task.getException();
            while (error.getCause() != null && error.getCause() != error) {
                error = error.getCause();
            }
            showStatus(error.getMessage() == null ? "Could not update the face model." : error.getMessage(),
                    "#B91C1C");
            updateButtons();
        });
        Thread thread = new Thread(task, "face-enrollment-training");
        thread.setDaemon(true);
        thread.start();
    }

    /** Updates the "x of y samples" counter and progress bar. */
    private void refreshCount() {
        try {
            sampleCount = type == SubjectType.ADMIN
                    ? adminFaceDAO.countByAdmin(subjectId)
                    : faceDAO.countByStudent(subjectId);
        } catch (SQLException e) {
            sampleCount = 0;
        }
        countLabel.setText(sampleCount + " / " + targetSamples + " samples saved");
        progress.setProgress(Math.min(1, sampleCount / (double) targetSamples));
        updateButtons();
    }

    /** Enables/disables capture and finish based on sample count and camera state. */
    private void updateButtons() {
        captureButton.setDisable(busy || session == null || sampleCount >= targetSamples);
        Button finish = (Button) getDialogPane().lookupButton(finishType);
        if (finish != null) {
            finish.setDisable(busy || sampleCount < 2);
        }
    }

    /** Stops and releases the camera session. */
    private void stopCamera() {
        if (session != null) {
            session.close();
            session = null;
        }
        preview.setVisible(false);
        showPlaceholder();
        updateButtons();
    }

    /** Shows a status line in the supplied CSS colour. */
    private void showStatus(String message, String color) {
        status.setText(message);
        status.setStyle("-fx-text-fill: " + color + ";");
    }

    /** Paints the "camera starting" placeholder over the preview. */
    private void showPlaceholder() {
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
