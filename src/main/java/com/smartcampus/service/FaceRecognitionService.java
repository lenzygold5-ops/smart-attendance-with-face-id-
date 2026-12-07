package com.smartcampus.service;

import com.smartcampus.dao.AdminFaceDAO;
import com.smartcampus.dao.FaceDAO;
import com.smartcampus.model.AdminFaceData;
import com.smartcampus.model.FaceData;
import com.smartcampus.model.SubjectType;
import com.smartcampus.util.AppConfig;
import org.bytedeco.javacpp.IntPointer;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_core.RectVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_face.LBPHFaceRecognizer;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.bytedeco.opencv.global.opencv_core.CV_32SC1;
import static org.bytedeco.opencv.global.opencv_imgcodecs.IMREAD_GRAYSCALE;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imread;
import static org.bytedeco.opencv.global.opencv_imgcodecs.imwrite;
import static org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY;
import static org.bytedeco.opencv.global.opencv_imgproc.cvtColor;
import static org.bytedeco.opencv.global.opencv_imgproc.equalizeHist;
import static org.bytedeco.opencv.global.opencv_imgproc.resize;

/**
 * Thin, thread-safe wrapper around OpenCV's Haar detector and two LBPH recognizers:
 * one for student attendance, and one for staff face sign-in.
 */
public final class FaceRecognitionService {

    /** Side length (pixels) of the square grayscale crops fed to the recognizer. */
    public static final int FACE_SIZE = 200;
    private static final Object LOCK = new Object();
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private static CascadeClassifier detector;
    private static LBPHFaceRecognizer studentRecognizer;
    private static LBPHFaceRecognizer adminRecognizer;
    private static volatile boolean initialized;
    private static volatile String lastError = "";
    private static volatile int unknownRecognitions = 0;

    /** Bounding rectangle of a detected face, in pixel coordinates. */
    public record FaceBox(int x, int y, int width, int height) {
        /** Returns the pixel area of the box, used to pick the largest face. */
        public int area() {
            return width * height;
        }
    }

    /** A detected face: its bounding box plus the equalized 200x200 grayscale crop. */
    public record Detection(FaceBox box, Mat grayFace) {
    }

    /** A raw LBPH match: the predicted id and its distance-based confidence score. */
    public record Prediction(int studentId, double confidence) {
    }

    /** A recognized person from either the student or staff model. */
    public record Identity(SubjectType type, int id, double confidence) {
    }

    /** Outcome of a training run: how many people and images were used. */
    public record TrainingResult(int students, int images) {
    }

    private FaceRecognitionService() {
    }

    /**
     * Returns the last OpenCV failure message, or an empty string when healthy.
     * Used by the UI to surface model errors to the operator.
     */
    public static String lastError() {
        return lastError;
    }

    /** Returns true when the OpenCV detector loads successfully; never throws. */
    public static boolean isAvailable() {
        try {
            ensureReady();
            return true;
        } catch (FaceRecognitionException e) {
            lastError = e.getMessage();
            return false;
        } catch (Throwable t) {
            lastError = friendly(t);
            return false;
        }
    }

    /**
     * Ensures the OpenCV detector and the student recognizer are loaded before a frame is processed.
     * Called at the start of every camera session and before training/prediction.
     */
    public static void ensureReady() throws FaceRecognitionException {
        if (initialized) {
            return;
        }
        synchronized (LOCK) {
            if (initialized) {
                return;
            }
            try {
                Path cascade = AppConfig.dataDirectory().resolve("haarcascade_frontalface_default.xml");
                if (!Files.exists(cascade) || Files.size(cascade) < 1000) {
                    try (InputStream in = FaceRecognitionService.class
                            .getResourceAsStream("/opencv/haarcascade_frontalface_default.xml")) {
                        if (in == null) {
                            throw new FaceRecognitionException(
                                    "The face detector model is missing from the application resources.");
                        }
                        Files.copy(in, cascade, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                detector = new CascadeClassifier(cascade.toString());
                if (detector.empty()) {
                    throw new FaceRecognitionException("OpenCV could not load the face detector model.");
                }
                initialized = true;
            } catch (FaceRecognitionException e) {
                lastError = e.getMessage();
                throw e;
            } catch (Throwable t) {
                lastError = friendly(t);
                throw new FaceRecognitionException(lastError, t);
            }
        }
    }

    /**
     * Runs the Haar frontal-face detector over a BGR frame and returns the largest
     * face box plus its equalized 200x200 grayscale crop. The caller owns the
     * returned Mat and must close it.
     */
    public static Detection detect(Mat bgrFrame) throws FaceRecognitionException {
        ensureReady();
        if (bgrFrame == null || bgrFrame.empty()) {
            return null;
        }
        Mat gray = new Mat();
        RectVector faces = new RectVector();
        try {
            cvtColor(bgrFrame, gray, COLOR_BGR2GRAY);
            equalizeHist(gray, gray);
            detector.detectMultiScale(gray, faces, 1.1, 5, 0, new Size(70, 70), new Size());
            if (faces.size() == 0) {
                return null;
            }
            Rect best = faces.get(0);
            for (long i = 1; i < faces.size(); i++) {
                Rect candidate = faces.get(i);
                if (candidate.width() * candidate.height() > best.width() * best.height()) {
                    best = candidate;
                }
            }
            FaceBox box = new FaceBox(best.x(), best.y(), best.width(), best.height());
            Mat faceRoi = new Mat(gray, best);
            Mat resized = new Mat();
            resize(faceRoi, resized, new Size(FACE_SIZE, FACE_SIZE));
            faceRoi.close();
            return new Detection(box, resized);
        } finally {
            gray.close();
            faces.close();
        }
    }

    /** Saves a student's grayscale face crop and returns the stored file path. */
    public static String saveFaceImage(int studentId, Mat grayFace) throws FaceRecognitionException {
        return saveFaceImage(SubjectType.STUDENT, studentId, grayFace);
    }

    /** Saves a face crop under the subject's folder and returns the stored file path. */
    public static String saveFaceImage(SubjectType type, int subjectId, Mat grayFace)
            throws FaceRecognitionException {
        if (grayFace == null || grayFace.empty()) {
            throw new FaceRecognitionException("No face image was captured.");
        }
        try {
            Path directory = AppConfig.faceImagesDirectory()
                    .resolve(type == SubjectType.ADMIN ? "admins" : "students")
                    .resolve(String.valueOf(subjectId));
            Files.createDirectories(directory);
            String filename = "face_" + LocalDateTime.now().format(FILE_STAMP) + ".png";
            Path path = directory.resolve(filename);
            if (!imwrite(path.toString(), grayFace)) {
                throw new FaceRecognitionException("Could not save the captured face image.");
            }
            return path.toString();
        } catch (IOException e) {
            throw new FaceRecognitionException("Could not store the captured face image: " + e.getMessage(), e);
        }
    }

    /** Returns how many face samples a student has enrolled (0 on DB error). */
    public static int countEnrollmentImages(int studentId) {
        try {
            return new FaceDAO().countByStudent(studentId);
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Returns how many face samples a staff member has enrolled (0 on DB error). */
    public static int countAdminEnrollmentImages(int adminId) {
        try {
            return new AdminFaceDAO().countByAdmin(adminId);
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Returns true when a student face model file already exists on disk. */
    public static boolean modelExists() {
        return Files.exists(AppConfig.faceModelPath());
    }

    /** Returns true when a staff/admin face model file already exists on disk. */
    public static boolean adminModelExists() {
        return Files.exists(AppConfig.adminFaceModelPath());
    }

    /** Returns the number of students with at least one enrolled face image. */
    public static int enrolledStudentCount() throws SQLException {
        return new FaceDAO().allGroupedByStudent().size();
    }

    /** Returns the number of staff members with at least one enrolled face image. */
    public static int enrolledAdminCount() throws SQLException {
        return new AdminFaceDAO().allGroupedByAdmin().size();
    }

    /** Returns the running count of faces rejected by the model since startup. */
    public static int unknownRecognitions() {
        return unknownRecognitions;
    }

    /** Records one rejected/unknown face for dashboard statistics. */
    public static void registerUnknownRecognition() {
        unknownRecognitions++;
    }

    /**
     * Trains the student attendance model from every image in face_data.
     * Kept as the generic entry point used by the enrollment flows.
     */
    public static TrainingResult trainModel() throws FaceRecognitionException {
        return trainStudentModel();
    }

    /**
     * Trains the student LBPH recognizer from all enrolled student face images.
     */
    public static TrainingResult trainStudentModel() throws FaceRecognitionException {
        ensureReady();
        synchronized (LOCK) {
            Map<Integer, List<String>> data;
            try {
                data = new FaceDAO().allGroupedByStudent();
            } catch (SQLException e) {
                throw new FaceRecognitionException("Could not load face data: " + e.getMessage(), e);
            }
            if (data.isEmpty()) {
                throw new FaceRecognitionException(
                        "No enrolled student faces were found. Capture face samples first.");
            }
            TrainingResult result = train(data, AppConfig.faceModelPath());
            studentRecognizer = loadRecognizer(AppConfig.faceModelPath());
            return result;
        }
    }

    /**
     * Trains the staff sign-in model from every image in admin_face_data.
     */
    public static TrainingResult trainAdminModel() throws FaceRecognitionException {
        ensureReady();
        synchronized (LOCK) {
            Map<Integer, List<String>> data;
            try {
                data = new AdminFaceDAO().allGroupedByAdmin();
            } catch (SQLException e) {
                throw new FaceRecognitionException("Could not load staff face data: " + e.getMessage(), e);
            }
            if (data.isEmpty()) {
                throw new FaceRecognitionException(
                        "No enrolled staff faces were found. Capture face samples first.");
            }
            TrainingResult result = train(data, AppConfig.adminFaceModelPath());
            adminRecognizer = loadRecognizer(AppConfig.adminFaceModelPath());
            return result;
        }
    }

    /** Shared LBPH training routine: loads images, trains, saves and returns the result. */
    private static TrainingResult train(Map<Integer, List<String>> data, Path modelPath)
            throws FaceRecognitionException {
        List<Mat> images = new ArrayList<>();
        List<Integer> labels = new ArrayList<>();
        try {
            for (Map.Entry<Integer, List<String>> entry : data.entrySet()) {
                for (String path : entry.getValue()) {
                    Mat image = imread(path, IMREAD_GRAYSCALE);
                    if (image == null || image.empty()) {
                        if (image != null) {
                            image.close();
                        }
                        continue;
                    }
                    Mat prepared = new Mat();
                    resize(image, prepared, new Size(FACE_SIZE, FACE_SIZE));
                    images.add(prepared);
                    labels.add(entry.getKey());
                    image.close();
                }
            }
            if (images.size() < 2) {
                throw new FaceRecognitionException(
                        "At least two usable face images are needed to train the model.");
            }
            MatVector vector = new MatVector(images.size());
            Mat labelMat = new Mat(images.size(), 1, CV_32SC1);
            IntBuffer labelBuffer = labelMat.createBuffer();
            for (int i = 0; i < images.size(); i++) {
                vector.put(i, images.get(i));
                labelBuffer.put(i, labels.get(i));
            }
            LBPHFaceRecognizer trained = LBPHFaceRecognizer.create();
            trained.setThreshold(AppConfig.getDouble("face.confidence.threshold", 78));
            trained.train(vector, labelMat);
            trained.save(modelPath.toString());
            trained.close();
            vector.close();
            labelMat.close();
            return new TrainingResult(data.size(), images.size());
        } catch (FaceRecognitionException e) {
            throw e;
        } catch (Throwable t) {
            throw new FaceRecognitionException("Model training failed: " + friendly(t), t);
        } finally {
            for (Mat image : images) {
                image.close();
            }
        }
    }

    /** Loads a saved LBPH model from disk and applies the configured threshold. */
    private static LBPHFaceRecognizer loadRecognizer(Path modelPath) throws FaceRecognitionException {
        try {
            LBPHFaceRecognizer loaded = LBPHFaceRecognizer.create();
            loaded.setThreshold(AppConfig.getDouble("face.confidence.threshold", 78));
            loaded.read(modelPath.toString());
            return loaded;
        } catch (Throwable t) {
            throw new FaceRecognitionException("Could not load the face model: " + friendly(t), t);
        }
    }

    /**
     * Recognizes a prepared 200x200 grayscale student face. Returns {@code null} when the
     * model rejects it.
     */
    public static Prediction predict(Mat grayFace) throws FaceRecognitionException {
        return predictStudent(grayFace);
    }

    /**
     * Recognizes a face against the student model; returns null when the face
     * is unknown (below the configured confidence threshold).
     */
    public static Prediction predictStudent(Mat grayFace) throws FaceRecognitionException {
        ensureRecognizer();
        synchronized (LOCK) {
            if (studentRecognizer == null) {
                throw new FaceRecognitionException("The student face model is not loaded. Train the model first.");
            }
            return predictWith(studentRecognizer, grayFace);
        }
    }

    /**
     * Recognizes a face against the staff/admin model; returns null when the
     * face is unknown (below the configured confidence threshold).
     */
    public static Prediction predictAdmin(Mat grayFace) throws FaceRecognitionException {
        ensureAdminRecognizer();
        synchronized (LOCK) {
            if (adminRecognizer == null) {
                throw new FaceRecognitionException("The staff face model is not loaded. Train the model first.");
            }
            return predictWith(adminRecognizer, grayFace);
        }
    }

    /** Runs one recognizer and wraps the label/confidence arrays into a Prediction. */
    private static Prediction predictWith(LBPHFaceRecognizer recognizer, Mat grayFace)
            throws FaceRecognitionException {
        try {
            int[] label = new int[1];
            double[] confidence = new double[1];
            recognizer.predict(grayFace, label, confidence);
            if (label[0] < 0) {
                return null;
            }
            return new Prediction(label[0], confidence[0]);
        } catch (Throwable t) {
            throw new FaceRecognitionException("Face recognition failed: " + friendly(t), t);
        }
    }

    /**
     * Tries both the student and staff models and returns the closest accepted match.
     */
    public static Identity recognizeIdentity(Mat grayFace) throws FaceRecognitionException {
        if (!modelExists() && !adminModelExists()) {
            throw new FaceRecognitionException(
                    "No face is enrolled yet. Sign in with your password, then register your face.");
        }
        double threshold = AppConfig.getDouble("face.confidence.threshold", 78);
        Identity best = null;
        if (modelExists()) {
            Prediction prediction = predictStudent(grayFace);
            if (prediction != null && prediction.confidence() <= threshold) {
                best = new Identity(SubjectType.STUDENT, prediction.studentId(), prediction.confidence());
            }
        }
        if (adminModelExists()) {
            Prediction prediction = predictAdmin(grayFace);
            if (prediction != null && prediction.confidence() <= threshold
                    && (best == null || prediction.confidence() < best.confidence())) {
                best = new Identity(SubjectType.ADMIN, prediction.studentId(), prediction.confidence());
            }
        }
        return best;
    }

    /** Lazily loads the student model the first time it is needed. */
    public static void ensureRecognizer() throws FaceRecognitionException {
        if (studentRecognizer != null) {
            return;
        }
        synchronized (LOCK) {
            if (studentRecognizer != null) {
                return;
            }
            Path model = AppConfig.faceModelPath();
            if (!Files.exists(model)) {
                throw new FaceRecognitionException("No trained student face model exists yet.");
            }
            studentRecognizer = loadRecognizer(model);
        }
    }

    /** Lazily loads the staff model the first time it is needed. */
    public static void ensureAdminRecognizer() throws FaceRecognitionException {
        if (adminRecognizer != null) {
            return;
        }
        synchronized (LOCK) {
            if (adminRecognizer != null) {
                return;
            }
            Path model = AppConfig.adminFaceModelPath();
            if (!Files.exists(model)) {
                throw new FaceRecognitionException("No trained staff face model exists yet.");
            }
            adminRecognizer = loadRecognizer(model);
        }
    }

    /** Deletes all face samples for a student (convenience overload). */
    public static void resetEnrollment(int studentId) throws FaceRecognitionException {
        resetEnrollment(SubjectType.STUDENT, studentId);
    }

    /** Deletes all face samples for a staff member (convenience overload). */
    public static void resetAdminEnrollment(int adminId) throws FaceRecognitionException {
        resetEnrollment(SubjectType.ADMIN, adminId);
    }

    /** Deletes a subject's stored face files + rows and rebuilds that model. */
    public static void resetEnrollment(SubjectType type, int subjectId) throws FaceRecognitionException {
        synchronized (LOCK) {
            try {
                if (type == SubjectType.ADMIN) {
                    AdminFaceDAO dao = new AdminFaceDAO();
                    for (AdminFaceData face : dao.findByAdmin(subjectId)) {
                        Files.deleteIfExists(Path.of(face.imagePath()));
                    }
                    dao.deleteByAdmin(subjectId);
                    rebuildAdminModelAfterRemoval();
                } else {
                    FaceDAO dao = new FaceDAO();
                    for (FaceData face : dao.findByStudent(subjectId)) {
                        Files.deleteIfExists(Path.of(face.imagePath()));
                    }
                    dao.deleteByStudent(subjectId);
                    rebuildStudentModelAfterRemoval();
                }
            } catch (SQLException | IOException e) {
                throw new FaceRecognitionException("Could not reset face enrollment: " + e.getMessage(), e);
            }
        }
    }

    /** Retrains the student model from remaining samples, or deletes it when too few. */
    private static void rebuildStudentModelAfterRemoval() throws FaceRecognitionException {
        try {
            Map<Integer, List<String>> remaining = new FaceDAO().allGroupedByStudent();
            int images = remaining.values().stream().mapToInt(List::size).sum();
            if (images >= 2) {
                TrainingResult result = train(remaining, AppConfig.faceModelPath());
                if (studentRecognizer != null) {
                    studentRecognizer.close();
                }
                studentRecognizer = loadRecognizer(AppConfig.faceModelPath());
                lastError = "Student model retrained with " + result.images() + " images.";
            } else {
                if (studentRecognizer != null) {
                    studentRecognizer.close();
                    studentRecognizer = null;
                }
                Files.deleteIfExists(AppConfig.faceModelPath());
            }
        } catch (SQLException | IOException e) {
            throw new FaceRecognitionException("Could not rebuild the student model: " + e.getMessage(), e);
        }
    }

    /** Retrains the staff model from remaining samples, or deletes it when too few. */
    private static void rebuildAdminModelAfterRemoval() throws FaceRecognitionException {
        try {
            Map<Integer, List<String>> remaining = new AdminFaceDAO().allGroupedByAdmin();
            int images = remaining.values().stream().mapToInt(List::size).sum();
            if (images >= 2) {
                TrainingResult result = train(remaining, AppConfig.adminFaceModelPath());
                if (adminRecognizer != null) {
                    adminRecognizer.close();
                }
                adminRecognizer = loadRecognizer(AppConfig.adminFaceModelPath());
                lastError = "Staff model retrained with " + result.images() + " images.";
            } else {
                if (adminRecognizer != null) {
                    adminRecognizer.close();
                    adminRecognizer = null;
                }
                Files.deleteIfExists(AppConfig.adminFaceModelPath());
            }
        } catch (SQLException | IOException e) {
            throw new FaceRecognitionException("Could not rebuild the staff model: " + e.getMessage(), e);
        }
    }

    /** Closes and drops both cached recognizers so the next call reloads from disk. */
    public static void invalidateModel() {
        synchronized (LOCK) {
            if (studentRecognizer != null) {
                studentRecognizer.close();
                studentRecognizer = null;
            }
            if (adminRecognizer != null) {
                adminRecognizer.close();
                adminRecognizer = null;
            }
        }
    }

    /** Walks to the root cause and formats a user-friendly OpenCV error message. */
    private static String friendly(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        if (message == null || message.isBlank()) {
            message = root.getClass().getSimpleName();
        }
        return "OpenCV could not start (" + message + "). Check that the application has camera "
                + "permission and that the JavaCV native libraries extracted correctly.";
    }
}
