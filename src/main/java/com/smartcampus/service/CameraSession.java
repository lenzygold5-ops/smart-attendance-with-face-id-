package com.smartcampus.service;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;
import com.smartcampus.model.SubjectType;
import com.smartcampus.util.AppConfig;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.Point;
import org.bytedeco.opencv.opencv_core.Scalar;

import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.bytedeco.opencv.global.opencv_imgproc.FONT_HERSHEY_SIMPLEX;
import static org.bytedeco.opencv.global.opencv_imgproc.LINE_AA;
import static org.bytedeco.opencv.global.opencv_imgproc.putText;
import static org.bytedeco.opencv.global.opencv_imgproc.rectangle;

/**
 * Owns the webcam thread, draws the preview overlay and exposes snapshots for enrollment.
 */
public final class CameraSession implements AutoCloseable {

    /** What the camera session is being used for. */
    public enum Mode {
        ENROLLMENT,
        ATTENDANCE,
        LOGIN
    }

    /** One processed camera frame: preview image, face box and recognition label. */
    public record FrameUpdate(
            Image image,
            FaceRecognitionService.FaceBox box,
            String label,
            SubjectType subjectType,
            Integer subjectId,
            String subjectName,
            double confidence
    ) {
    }

    /** Snapshot of the detected face in grayscale plus its bounding box. */
    public record CapturedFace(Mat grayFace, FaceRecognitionService.FaceBox box) {
    }

    /** Callback contract for preview frames and camera errors. */
    public interface Listener {
        void onFrame(FrameUpdate update);

        void onError(String message);
    }

    private final int cameraIndex;
    private final Mode mode;
    private final Listener listener;
    private final double threshold;
    private final Object frameLock = new Object();

    private volatile boolean running;
    private volatile Thread thread;
    private OpenCVFrameGrabber grabber;
    private Mat latestFrame;
    private Map<Integer, Student> students = Map.of();
    private Map<Integer, Admin> admins = Map.of();

    /** Convenience constructor that maps a recognise flag to a mode. */
    public CameraSession(int cameraIndex, boolean recognize, Listener listener) {
        this(cameraIndex, recognize ? Mode.ATTENDANCE : Mode.ENROLLMENT, listener);
    }

    /** Creates a session for a specific mode and reads the confidence threshold. */
    public CameraSession(int cameraIndex, Mode mode, Listener listener) {
        this.cameraIndex = cameraIndex;
        this.mode = mode;
        this.listener = listener;
        this.threshold = AppConfig.getDouble("face.confidence.threshold", 78);
    }

    /** Starts the daemon camera thread (idempotent). */
    public void start() {
        if (thread != null) {
            return;
        }
        running = true;
        thread = new Thread(this::run, "smart-campus-camera");
        thread.setDaemon(true);
        thread.start();
    }

    /** True while the capture thread is active. */
    public boolean isRunning() {
        return running;
    }

    /** Main capture loop: grabs frames, detects/recognises faces and notifies the listener. */
    private void run() {
        Java2DFrameConverter toImage = new Java2DFrameConverter();
        try {
            OpenCVFrameConverter.ToMat toMat = new OpenCVFrameConverter.ToMat();
            FaceRecognitionService.ensureReady();
            if (mode == Mode.ATTENDANCE) {
                students = loadStudentRoster();
                FaceRecognitionService.ensureRecognizer();
            } else if (mode == Mode.LOGIN) {
                students = loadStudentRoster();
                admins = loadAdminRoster();
                if (!FaceRecognitionService.modelExists() && !FaceRecognitionService.adminModelExists()) {
                    throw new FaceRecognitionException(
                            "No face is enrolled yet. Sign in with your password, then register your face.");
                }
            }
            grabber = new OpenCVFrameGrabber(cameraIndex);
            grabber.setImageWidth(640);
            grabber.setImageHeight(480);
            grabber.start();

            while (running) {
                Frame frame = grabber.grab();
                if (frame == null) {
                    Thread.sleep(30);
                    continue;
                }
                Mat mat = toMat.convert(frame);
                if (mat == null || mat.empty()) {
                    continue;
                }

                Mat display = mat.clone();
                FaceRecognitionService.FaceBox box = null;
                String label = "No face detected";
                FaceRecognitionService.Identity identity = null;

                FaceRecognitionService.Detection detection = FaceRecognitionService.detect(mat);
                if (detection != null) {
                    box = detection.box();
                    boolean attempted = false;
                    if (mode != Mode.ENROLLMENT) {
                        try {
                            identity = recognize(detection.grayFace());
                            attempted = true;
                        } catch (FaceRecognitionException e) {
                            label = "Model unavailable";
                        }
                    }
                    detection.grayFace().close();

                    if (identity != null) {
                        String name = resolveName(identity);
                        label = name + String.format("  (%.0f%%)", 100 - identity.confidence());
                    } else if (mode != Mode.ENROLLMENT) {
                        label = "Unknown face";
                    } else {
                        label = "Face detected";
                    }
                    if (mode != Mode.ENROLLMENT && attempted && identity == null) {
                        FaceRecognitionService.registerUnknownRecognition();
                    }

                    boolean match = identity != null;
                    Scalar color = match ? new Scalar(80, 210, 120, 0) : new Scalar(60, 170, 245, 0);
                    try (Point start = new Point(box.x(), box.y());
                         Point end = new Point(box.x() + box.width(), box.y() + box.height())) {
                        rectangle(display, start, end, color, 2, LINE_AA, 0);
                    }
                    try (Point textPoint = new Point(box.x(), Math.max(22, box.y() - 10))) {
                        putText(display, label, textPoint, FONT_HERSHEY_SIMPLEX, 0.6, color, 1, LINE_AA, false);
                    }
                }

                synchronized (frameLock) {
                    if (latestFrame != null) {
                        latestFrame.close();
                    }
                    latestFrame = mat.clone();
                }

                Frame annotated = toMat.convert(display);
                BufferedImage buffered = toImage.convert(annotated);
                if (buffered != null) {
                    Image fxImage = SwingFXUtils.toFXImage(buffered, null);
                    FrameUpdate update = new FrameUpdate(fxImage, box, label,
                            identity == null ? null : identity.type(),
                            identity == null ? null : identity.id(),
                            identity == null ? null : resolveName(identity),
                            identity == null ? 0 : identity.confidence());
                    Platform.runLater(() -> listener.onFrame(update));
                }
                display.close();
                Thread.sleep(35);
            }
        } catch (Throwable t) {
            if (running) {
                String message = cameraMessage(t);
                Platform.runLater(() -> listener.onError(message));
            }
        } finally {
            running = false;
            stopGrabber();
        }
    }

    /** Matches a face against the student, staff or combined recognizers. */
    private FaceRecognitionService.Identity recognize(Mat grayFace) throws FaceRecognitionException {
        if (mode == Mode.LOGIN) {
            return FaceRecognitionService.recognizeIdentity(grayFace);
        }
        FaceRecognitionService.Prediction prediction = FaceRecognitionService.predictStudent(grayFace);
        if (prediction == null || prediction.confidence() > threshold) {
            return null;
        }
        return new FaceRecognitionService.Identity(SubjectType.STUDENT, prediction.studentId(),
                prediction.confidence());
    }

    /** Looks up the display name for a recognised identity. */
    private String resolveName(FaceRecognitionService.Identity identity) {
        if (identity.type() == SubjectType.ADMIN) {
            Admin admin = admins.get(identity.id());
            return admin == null ? "Staff #" + identity.id() : admin.fullname();
        }
        Student student = students.get(identity.id());
        return student == null ? "Student #" + identity.id() : student.fullname();
    }

    /** Loads id-to-student mappings for on-screen labels. */
    private Map<Integer, Student> loadStudentRoster() {
        try {
            List<Student> roster = new StudentDAO().findAll(null);
            Map<Integer, Student> map = new HashMap<>();
            for (Student student : roster) {
                map.put(student.id(), student);
            }
            return map;
        } catch (SQLException e) {
            return Map.of();
        }
    }

    /** Loads id-to-admin mappings for on-screen labels. */
    private Map<Integer, Admin> loadAdminRoster() {
        try {
            List<Admin> roster = new AdminDAO().findAll();
            Map<Integer, Admin> map = new HashMap<>();
            for (Admin admin : roster) {
                map.put(admin.id(), admin);
            }
            return map;
        } catch (SQLException e) {
            return Map.of();
        }
    }

    /**
     * Grabs the current frame and returns a prepared face crop. Caller must close the Mat.
     */
    /** Returns a copy of the latest detected face for enrollment capture. */
    public CapturedFace capture() throws FaceRecognitionException {
        synchronized (frameLock) {
            if (latestFrame == null || latestFrame.empty()) {
                throw new FaceRecognitionException("The camera is still starting. Wait a moment and try again.");
            }
            FaceRecognitionService.Detection detection = FaceRecognitionService.detect(latestFrame);
            if (detection == null) {
                throw new FaceRecognitionException("No face is visible. Look straight at the camera and try again.");
            }
            if (detection.box().width() < 100) {
                detection.grayFace().close();
                throw new FaceRecognitionException("Move closer to the camera and try again.");
            }
            return new CapturedFace(detection.grayFace(), detection.box());
        }
    }

    @Override
    /** Stops the thread and releases the camera and native buffers. */
    public void close() {
        running = false;
        Thread worker = thread;
        thread = null;
        if (worker != null && worker != Thread.currentThread()) {
            try {
                worker.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        stopGrabber();
        synchronized (frameLock) {
            if (latestFrame != null) {
                latestFrame.close();
                latestFrame = null;
            }
        }
    }

    /** Stops the native frame grabber, ignoring shutdown errors. */
    private void stopGrabber() {
        OpenCVFrameGrabber current = grabber;
        grabber = null;
        if (current != null) {
            try {
                current.stop();
                current.close();
            } catch (Exception ignored) {
                // Camera already stopped.
            }
        }
    }

    /** Converts a camera exception into a friendly user message. */
    private String cameraMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
        String lower = message.toLowerCase();
        if (lower.contains("could not find") || lower.contains("no camera")
                || lower.contains("camera") || lower.contains("video")) {
            return "No webcam could be opened. Connect a camera, close other apps using it, and try again. ("
                    + message + ")";
        }
        if (lower.contains("permission") || lower.contains("access")) {
            return "Windows denied camera access. Allow camera access for Java/IntelliJ in Settings > "
                    + "Privacy & security > Camera, then retry.";
        }
        return "Camera error: " + message;
    }
}
