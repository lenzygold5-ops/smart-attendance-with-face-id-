package com.smartcampus.ui;

import com.smartcampus.dao.CourseDAO;
import com.smartcampus.dao.FaceDAO;
import com.smartcampus.model.AttendanceStatus;
import com.smartcampus.model.Course;
import com.smartcampus.model.Student;
import com.smartcampus.model.SubjectType;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.CameraSession;
import com.smartcampus.service.FaceRecognitionException;
import com.smartcampus.service.FaceRecognitionService;
import com.smartcampus.util.AppConfig;
import com.smartcampus.util.Session;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Student face registration and the staff-only attendance kiosk.
 * Students can enrol their face but cannot mark their own attendance.
 */
public class FaceView extends VBox implements Disposable {

    private static final int TARGET_SAMPLES = 30;
    private static final int MATCH_STREAK = 3;

    private final AppShell shell;
    private final boolean kiosk;
    private final Student student;
    private final int cameraIndex = AppConfig.getInt("face.camera.index", 0);
    private final FaceDAO faceDAO = new FaceDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final AttendanceService attendanceService = new AttendanceService();

    private final ImageView preview = new ImageView();
    private final StackPane previewStack = new StackPane();
    private final Label cameraStatus = new Label("Camera is off.");
    private final Label engineBadge = new Label("Checking face engine…");
    private final Label modelBadge = new Label();
    private final Label sampleCountLabel = new Label();
    private final ProgressBar sampleProgress = new ProgressBar(0);
    private final CheckBox autoCaptureBox = new CheckBox("Capture automatically until the target is reached");
    private final ComboBox<Course> courseBox = new ComboBox<>();
    private final Button primaryActionButton = Ui.primary("Open enrollment camera", Icons.CAMERA);
    private final Button checkInButton = Ui.primary("Start kiosk", Icons.FACE);
    private final Button captureButton = Ui.secondary("Capture sample", Icons.CAMERA);
    private final Button stopButton = Ui.secondary("Stop camera");
    private final Button resetButton = Ui.danger("Reset enrollment", Icons.TRASH);
    private final Button retrainButton = Ui.link("Retrain model");
    private final Label kioskMarkedLabel = new Label();

    private CameraSession session;
    private boolean enrollmentMode;
    private boolean checkingEngine = true;
    private boolean busy;
    private boolean autoCapture = true;
    private long lastAutoCapture;
    private int consecutiveMatches;
    private Integer streakStudentId;
    private final Set<Integer> markedStudentIds = new HashSet<>();
    private int kioskMarkedCount;
    private int sampleCount;

    /** Builds the face enrollment/kiosk page; {@code kiosk} selects attendance mode. */
    public FaceView(AppShell shell, boolean kiosk) {
        this.shell = shell;
        this.kiosk = kiosk;
        this.student = kiosk ? null : Session.student();
        getStyleClass().add("page");
        setSpacing(20);

        preview.setPreserveRatio(true);
        preview.setSmooth(true);
        preview.setFitHeight(460);
        preview.setFitWidth(660);
        preview.setVisible(false);

        getChildren().addAll(buildHeader(), buildBody());
        configurePreview();
        checkEngine();
        updateModelState();
    }

    /** Page title with the face engine/model state badges. */
    private HBox buildHeader() {
        Label title = new Label(kiosk ? "Face check-in kiosk" : "Register your Face ID");
        title.getStyleClass().add("welcome-title");
        Label subtitle = new Label(kiosk
                ? "Students look at the camera and their attendance is marked automatically."
                : "Enrol your face once for faster sign-in. Your lecturer's in-class kiosk uses it to "
                        + "mark attendance — students cannot check themselves in.");
        subtitle.getStyleClass().add("welcome-subtitle");
        subtitle.setWrapText(true);
        VBox text = new VBox(3, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        styleEngineBadge();
        HBox header = new HBox(12, text, spacer, engineBadge);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Chooses the enrollment or kiosk layout. */
    private HBox buildBody() {
        VBox controls = new VBox(16);
        controls.setPrefWidth(370);
        controls.setMinWidth(340);
        if (kiosk) {
            controls.getChildren().addAll(buildKioskCard(), buildTipsCard());
        } else {
            controls.getChildren().addAll(buildEnrollmentCard(), buildAttendanceInfoCard(), buildTipsCard());
        }

        VBox cameraCard = new VBox(12);
        cameraCard.getStyleClass().add("card");
        Label title = Ui.sectionTitle("Live camera");
        Label subtitle = new Label("Keep one face in frame and look toward the light.");
        subtitle.getStyleClass().add("section-sub");
        VBox cameraText = new VBox(2, title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox cameraHeader = new HBox(10, cameraText, spacer, stopButton);
        cameraHeader.setAlignment(Pos.CENTER_LEFT);

        stopButton.setDisable(true);
        stopButton.setOnAction(event -> stopCamera());

        cameraStatus.setWrapText(true);
        cameraStatus.getStyleClass().add("muted");
        cameraStatus.setMaxWidth(680);

        cameraCard.getChildren().addAll(cameraHeader, previewStack, cameraStatus);
        HBox.setHgrow(cameraCard, Priority.ALWAYS);
        cameraCard.setMaxWidth(Double.MAX_VALUE);

        HBox body = new HBox(20, controls, cameraCard);
        body.setAlignment(Pos.TOP_LEFT);
        return body;
    }

    /** Card with the live preview, progress and capture/train controls. */
    private VBox buildEnrollmentCard() {
        Label title = Ui.sectionTitle("1 · Enrol your face");
        Label copy = new Label("Start the camera and capture " + TARGET_SAMPLES + " samples. Turn your head "
                + "slightly between captures so the model sees you from different angles. Your samples are "
                + "used for Face ID sign-in and in-class attendance.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);

        autoCaptureBox.getStyleClass().add("check-box");
        autoCaptureBox.setSelected(autoCapture);
        autoCaptureBox.selectedProperty().addListener((obs, oldValue, newValue) -> autoCapture = Boolean.TRUE.equals(newValue));

        sampleCountLabel.getStyleClass().add("stat-label");
        sampleProgress.setMaxWidth(Double.MAX_VALUE);
        sampleProgress.getStyleClass().add("progress-success");

        primaryActionButton.setMaxWidth(Double.MAX_VALUE);
        primaryActionButton.setOnAction(event -> startEnrollmentCamera());
        captureButton.setMaxWidth(Double.MAX_VALUE);
        captureButton.setDisable(true);
        captureButton.setOnAction(event -> captureSample());
        resetButton.setMaxWidth(Double.MAX_VALUE);
        resetButton.setOnAction(event -> resetEnrollment());

        HBox sampleHeader = new HBox(8, sampleCountLabel);
        sampleHeader.setAlignment(Pos.CENTER_LEFT);
        modelBadge.getStyleClass().add("badge");
        modelBadge.getStyleClass().add("badge-muted");
        HBox modelRow = new HBox(8, modelBadge, Ui.spacer(), retrainButton);
        modelRow.setAlignment(Pos.CENTER_LEFT);
        retrainButton.setOnAction(event -> trainModel(true));

        return Ui.card(11,
                title, copy, autoCaptureBox, sampleHeader, sampleProgress,
                primaryActionButton, captureButton,
                new HBox(8, modelRow),
                resetButton
        );
    }

    /** Side card explaining how kiosk attendance works. */
    private VBox buildAttendanceInfoCard() {
        Label title = Ui.sectionTitle("How attendance is marked");
        Label copy = new Label("This page only registers your face. Attendance is marked in class by a "
                + "lecturer using the Face Check-in Kiosk. Registering here never creates an attendance "
                + "record, so you cannot mark yourself present from home.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);
        Button open = Ui.secondary("View my attendance", Icons.CALENDAR);
        open.setMaxWidth(Double.MAX_VALUE);
        open.setOnAction(event -> shell.navigate("attendance"));
        return Ui.card(11, title, copy, open);
    }

    /** Card with course selection and the start/stop kiosk controls. */
    private VBox buildKioskCard() {
        Label title = Ui.sectionTitle("Kiosk check-in");
        Label copy = new Label("Select the course taking attendance. Recognized students are marked present "
                + "after a stable match.");
        copy.getStyleClass().add("muted");
        copy.setWrapText(true);
        configureCourseBox();
        checkInButton.setText("Start kiosk");
        checkInButton.setMaxWidth(Double.MAX_VALUE);
        checkInButton.setOnAction(event -> startRecognitionCamera());
        kioskMarkedLabel.getStyleClass().add("muted");
        kioskMarkedLabel.setText("0 students marked this session.");
        modelBadge.getStyleClass().addAll("badge", "badge-muted");
        retrainButton.setOnAction(event -> trainModel(true));
        HBox modelRow = new HBox(8, modelBadge, Ui.spacer(), retrainButton);
        modelRow.setAlignment(Pos.CENTER_LEFT);
        return Ui.card(11, title, copy, new Label("Course"), courseBox, checkInButton,
                modelRow, kioskMarkedLabel);
    }

    /** Tips card with lighting and framing guidance. */
    private VBox buildTipsCard() {
        Label title = Ui.sectionTitle("Tips for a good scan");
        VBox tips = new VBox(6,
                new Label("•  Face the camera directly with your whole face visible."),
                new Label("•  Use even lighting; avoid strong backlight."),
                new Label("•  Remove caps or masks that hide your features."),
                new Label(kiosk
                        ? "•  If a student cannot be recognized, mark them manually."
                        : "•  If the camera cannot see you in class, ask your lecturer to mark you manually.")
        );
        tips.getStyleClass().add("hint-box");
        for (Node node : tips.getChildren()) {
            ((Label) node).getStyleClass().add("muted");
            ((Label) node).setWrapText(true);
        }
        Button qr = Ui.link(kiosk
                ? "Open attendance records →"
                : "Need a backup? Open my attendance →");
        qr.setOnAction(event -> shell.navigate(kiosk ? "admin-attendance" : "attendance"));
        return Ui.card(10, title, tips, qr);
    }

    /** Configures the preview size, placeholder and overlay canvas. */
    private void configurePreview() {
        previewStack.getStyleClass().add("camera-frame");
        previewStack.setMinHeight(460);
        previewStack.setPrefHeight(460);
        previewStack.setMaxWidth(Double.MAX_VALUE);
        VBox placeholder = new VBox(10, Icons.of(Icons.CAMERA, 48),
                new Label("Camera preview will appear here"));
        placeholder.setAlignment(Pos.CENTER);
        placeholder.getStyleClass().add("camera-placeholder");
        placeholder.getChildren().get(1).getStyleClass().add("muted");
        previewStack.getChildren().addAll(preview, placeholder);
        previewStack.getProperties().put("placeholder", placeholder);
        preview.fitWidthProperty().bind(previewStack.widthProperty().subtract(2));
    }

    /** Loads the lecturer's courses and wires the selection handler. */
    private void configureCourseBox() {
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.getStyleClass().add("form-combo");
        courseBox.setPromptText("Choose a course");
        courseBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Course course) {
                if (course == null) {
                    return "";
                }
                return course.courseCode() + " · " + course.courseTitle()
                        + "  (" + course.levelLabel() + ")";
            }

            @Override
            public Course fromString(String string) {
                return null;
            }
        });
        try {
            List<Course> courses = courseDAO.findAll();
            courseBox.getItems().setAll(courses);
            if (!courses.isEmpty()) {
                courseBox.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            shell.toastError("Could not load courses: " + e.getMessage());
        }
        courseBox.valueProperty().addListener((obs, oldValue, newValue) -> updateButtons());
    }

    /** Checks OpenCV/model availability and updates the engine badges. */
    private void checkEngine() {
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() {
                return FaceRecognitionService.isAvailable();
            }
        };
        task.setOnSucceeded(event -> {
            checkingEngine = false;
            boolean ready = Boolean.TRUE.equals(task.getValue());
            if (ready) {
                engineBadge.setText("Face engine ready");
                engineBadge.getStyleClass().setAll("badge", "badge-success");
                engineBadge.setTooltip(null);
            } else {
                engineBadge.setText("Face engine unavailable");
                engineBadge.getStyleClass().setAll("badge", "badge-danger");
                engineBadge.setTooltip(new Tooltip(FaceRecognitionService.lastError()));
                setStatus(FaceRecognitionService.lastError(), "#B91C1C");
            }
            updateButtons();
        });
        task.setOnFailed(event -> {
            checkingEngine = false;
            engineBadge.setText("Face engine unavailable");
            engineBadge.getStyleClass().setAll("badge", "badge-danger");
            updateButtons();
        });
        Thread thread = new Thread(task, "opencv-check");
        thread.setDaemon(true);
        thread.start();
    }

    /** Colours the engine badge according to readiness. */
    private void styleEngineBadge() {
        engineBadge.getStyleClass().addAll("badge", "badge-muted");
    }

    /** Opens the camera in enrollment mode for the signed-in subject. */
    private void startEnrollmentCamera() {
        if (session != null) {
            stopCamera();
        }
        autoCapture = autoCaptureBox.isSelected();
        enrollmentMode = true;
        markedStudentIds.clear();
        consecutiveMatches = 0;
        streakStudentId = null;
        setStatus("Starting camera…");
        CameraSession camera = new CameraSession(cameraIndex, CameraSession.Mode.ENROLLMENT,
                new CameraSession.Listener() {
                    @Override
                    public void onFrame(CameraSession.FrameUpdate update) {
                        showFrame(update);
                    }

                    @Override
                    public void onError(String message) {
                        handleCameraError(message);
                    }
                });
        session = camera;
        camera.start();
        preview.setVisible(true);
        hidePlaceholder();
        primaryActionButton.setText("Restart enrollment camera");
        captureButton.setDisable(false);
        stopButton.setDisable(false);
        updateButtons();
    }

    /** Opens the camera in recognition mode for kiosk attendance. */
    private void startRecognitionCamera() {
        if (!kiosk) {
            shell.toastError("Attendance can only be marked from a lecturer kiosk.");
            return;
        }
        Course course = courseBox.getValue();
        if (course == null) {
            shell.toastError("Choose a course before starting the scan.");
            return;
        }
        if (session != null) {
            stopCamera();
        }
        if (!FaceRecognitionService.modelExists()) {
            shell.toastError("No trained face model exists yet. Ask students to enrol, then retrain the model.");
            return;
        }
        enrollmentMode = false;
        markedStudentIds.clear();
        consecutiveMatches = 0;
        streakStudentId = null;
        setStatus("Recognition is starting. Hold still and look at the camera.");
        CameraSession camera = new CameraSession(cameraIndex, CameraSession.Mode.ATTENDANCE,
                new CameraSession.Listener() {
                    @Override
                    public void onFrame(CameraSession.FrameUpdate update) {
                        showFrame(update);
                        if (!enrollmentMode) {
                            handleRecognition(update);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        handleCameraError(message);
                    }
                });
        session = camera;
        camera.start();
        preview.setVisible(true);
        hidePlaceholder();
        checkInButton.setText("Kiosk running…");
        stopButton.setDisable(false);
        updateButtons();
    }

    /** Displays a camera frame with its face box/status overlay. */
    private void showFrame(CameraSession.FrameUpdate update) {
        preview.setImage(update.image());
        preview.setVisible(true);
        hidePlaceholder();
        if (enrollmentMode && autoCapture && update.box() != null
                && sampleCount < TARGET_SAMPLES) {
            long now = System.nanoTime();
            if (now - lastAutoCapture > 700_000_000L) {
                lastAutoCapture = now;
                captureSample();
            }
        }
        if (!enrollmentMode && update.subjectId() == null && consecutiveMatches == 0) {
            setStatus("Looking for a face…");
        }
    }

    /** Marks attendance when a student is confidently recognized. */
    private void handleRecognition(CameraSession.FrameUpdate update) {
        Integer id = update.subjectId();
        if (id == null || update.subjectType() != SubjectType.STUDENT) {
            consecutiveMatches = 0;
            streakStudentId = null;
            return;
        }
        if (id.equals(streakStudentId)) {
            consecutiveMatches++;
        } else {
            streakStudentId = id;
            consecutiveMatches = 1;
        }

        if (consecutiveMatches < MATCH_STREAK) {
            setStatus("Verifying " + update.subjectName() + "…", "#1D4ED8");
            return;
        }
        if (markedStudentIds.contains(id)) {
            return;
        }
        Course course = courseBox.getValue();
        if (course == null) {
            return;
        }
        try {
            boolean changed = attendanceService.mark(id, course.id(), LocalDate.now(),
                    AttendanceStatus.PRESENT, "Face ID");
            markedStudentIds.add(id);
            if (changed) {
                kioskMarkedCount++;
                kioskMarkedLabel.setText(kioskMarkedCount + " student"
                        + (kioskMarkedCount == 1 ? "" : "s") + " marked this session.");
                shell.toast(update.subjectName() + " marked present for " + course.courseCode() + ".");
                setStatus("Marked " + update.subjectName() + " present for " + course.courseCode() + ".",
                        "#047857");
                consecutiveMatches = 0;
                streakStudentId = null;
            } else {
                setStatus(update.subjectName() + " is already marked for today.", "#B45309");
            }
        } catch (Exception e) {
            setStatus("Could not mark attendance: " + e.getMessage(), "#B91C1C");
        }
    }

    /** Saves one face sample for the signed-in subject. */
    private void captureSample() {
        if (session == null) {
            shell.toastError("Start the camera before capturing a sample.");
            return;
        }
        if (sampleCount >= TARGET_SAMPLES) {
            shell.toastInfo("You already have " + TARGET_SAMPLES + " samples. Reset enrollment to start again.");
            return;
        }
        captureButton.setDisable(true);
        try {
            CameraSession.CapturedFace captured = session.capture();
            try {
                String path = FaceRecognitionService.saveFaceImage(student.id(), captured.grayFace());
                faceDAO.add(student.id(), path);
            } finally {
                captured.grayFace().close();
            }
            sampleCount = faceDAO.countByStudent(student.id());
            updateSampleUi();
            setStatus("Sample captured — " + sampleCount + " of " + TARGET_SAMPLES
                    + ". Turn your head slightly for the next one.", "#047857");
            if (sampleCount >= TARGET_SAMPLES) {
                captureButton.setDisable(true);
                setStatus("All samples captured. Training your face model…", "#1D4ED8");
                trainModel(true);
            }
        } catch (FaceRecognitionException e) {
            setStatus(e.getMessage(), "#B91C1C");
            shell.toastError(e.getMessage());
        } catch (Exception e) {
            setStatus("Could not save the sample: " + e.getMessage(), "#B91C1C");
            shell.toastError("Could not save the face sample.");
        } finally {
            updateButtons();
        }
    }

    /** Trains the recognizer, optionally announcing completion via toast. */
    private void trainModel(boolean announce) {
        busy = true;
        updateButtons();
        setStatus("Training the face model…", "#1D4ED8");
        Task<FaceRecognitionService.TrainingResult> task = new Task<>() {
            @Override
            protected FaceRecognitionService.TrainingResult call() throws Exception {
                return FaceRecognitionService.trainModel();
            }
        };
        task.setOnSucceeded(event -> {
            busy = false;
            FaceRecognitionService.TrainingResult result = task.getValue();
            setStatus("Face model ready: " + result.images() + " images from " + result.students()
                    + " student" + (result.students() == 1 ? "" : "s") + ".", "#047857");
            if (announce) {
                shell.toast("Face model trained successfully.");
            }
            updateModelState();
            updateButtons();
        });
        task.setOnFailed(event -> {
            busy = false;
            Throwable error = task.getException();
            while (error.getCause() != null && error.getCause() != error) {
                error = error.getCause();
            }
            String message = error.getMessage() == null ? "Training failed." : error.getMessage();
            setStatus(message, "#B91C1C");
            shell.toastError(message);
            updateButtons();
        });
        Thread thread = new Thread(task, "face-training");
        thread.setDaemon(true);
        thread.start();
    }

    /** Deletes the signed-in subject's saved samples after confirmation. */
    private void resetEnrollment() {
        if (!Ui.confirm(shell.window(), "Reset your face enrollment?",
                "All captured samples and the trained model will be deleted. You can enrol again afterwards.",
                "Reset enrollment")) {
            return;
        }
        if (session != null) {
            stopCamera();
        }
        try {
            FaceRecognitionService.resetEnrollment(student.id());
            sampleCount = 0;
            updateSampleUi();
            updateModelState();
            setStatus("Face enrollment reset. Capture new samples whenever you're ready.");
            shell.toast("Face enrollment reset.");
        } catch (FaceRecognitionException e) {
            shell.toastError(e.getMessage());
        }
    }

    /** Shows camera errors in the status area and stops the session. */
    private void handleCameraError(String message) {
        setStatus(message, "#B91C1C");
        shell.toastError(message.length() > 160 ? message.substring(0, 157) + "…" : message);
        if (session != null) {
            session.close();
            session = null;
        }
        enrollmentMode = false;
        preview.setVisible(false);
        showPlaceholder("Camera unavailable — check permissions or use manual attendance.");
        primaryActionButton.setText("Open enrollment camera");
        if (kiosk) {
            checkInButton.setText("Start kiosk");
        }
        stopButton.setDisable(true);
        updateButtons();
    }

    /** Stops the camera and restores the idle controls. */
    private void stopCamera() {
        if (session != null) {
            session.close();
            session = null;
        }
        enrollmentMode = false;
        consecutiveMatches = 0;
        streakStudentId = null;
        preview.setVisible(false);
        preview.setImage(null);
        showPlaceholder("Camera is off.");
        primaryActionButton.setText("Open enrollment camera");
        if (kiosk) {
            checkInButton.setText("Start kiosk");
        }
        stopButton.setDisable(true);
        setStatus("Camera is off.");
        updateButtons();
    }

    /** Enables/disables buttons for the current mode and camera state. */
    private void updateButtons() {
        if (checkingEngine) {
            primaryActionButton.setDisable(true);
            checkInButton.setDisable(true);
            captureButton.setDisable(true);
            return;
        }
        primaryActionButton.setDisable(busy);
        if (kiosk) {
            checkInButton.setDisable(busy || courseBox.getValue() == null);
        }
        captureButton.setDisable(busy || session == null || !enrollmentMode
                || sampleCount >= TARGET_SAMPLES);
        resetButton.setDisable(busy || sampleCount == 0);
        retrainButton.setDisable(busy || sampleCount == 0);
        if (session != null) {
            stopButton.setDisable(false);
        }
    }

    /** Refreshes the sample counter and progress bar. */
    private void updateSampleUi() {
        sampleCountLabel.setText(sampleCount + " / " + TARGET_SAMPLES + " samples captured");
        sampleProgress.setProgress(Math.min(1, sampleCount / (double) TARGET_SAMPLES));
        captureButton.setDisable(busy || session == null || !enrollmentMode || sampleCount >= TARGET_SAMPLES);
    }

    /** Updates the trained-model badge and kiosk availability. */
    private void updateModelState() {
        int images;
        try {
            images = kiosk ? faceDAO.countAll() : faceDAO.countByStudent(student.id());
        } catch (SQLException e) {
            images = 0;
        }
        sampleCount = images;
        if (!kiosk) {
            updateSampleUi();
        }
        boolean trained = FaceRecognitionService.modelExists();
        modelBadge.setText(trained ? "Model trained" : "Model not trained");
        modelBadge.getStyleClass().setAll("badge", trained ? "badge-success" : "badge-muted");
        if (kiosk) {
            try {
                int students = new FaceDAO().allGroupedByStudent().size();
                modelBadge.setText((trained ? "Model trained" : "Model not trained")
                        + " · " + students + " student" + (students == 1 ? "" : "s"));
            } catch (SQLException ignored) {
                // Keep the simple label.
            }
        }
        updateButtons();
    }

    /** Sets a neutral status message. */
    private void setStatus(String message) {
        setStatus(message, "#64748B");
    }

    /** Sets a status message with an explicit colour. */
    private void setStatus(String message, String color) {
        cameraStatus.setText(message);
        cameraStatus.setStyle("-fx-text-fill: " + color + ";");
        cameraStatus.setWrapText(true);
    }

    /** Paints a placeholder message over the camera preview. */
    private void showPlaceholder(String message) {
        Node placeholder = (Node) previewStack.getProperties().get("placeholder");
        if (placeholder instanceof VBox box && box.getChildren().size() > 1) {
            ((Label) box.getChildren().get(1)).setText(message);
        }
        if (placeholder != null) {
            placeholder.setVisible(true);
            placeholder.setManaged(true);
        }
    }

    /** Removes the preview placeholder. */
    private void hidePlaceholder() {
        Node placeholder = (Node) previewStack.getProperties().get("placeholder");
        if (placeholder != null) {
            placeholder.setVisible(false);
            placeholder.setManaged(false);
        }
    }

    @Override
    /** Stops the camera when the page is navigated away from. */
    public void dispose() {
        if (session != null) {
            session.close();
            session = null;
        }
    }
}
