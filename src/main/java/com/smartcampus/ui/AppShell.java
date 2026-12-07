package com.smartcampus.ui;

import com.smartcampus.App;
import com.smartcampus.model.Admin;
import com.smartcampus.model.Notification;
import com.smartcampus.model.Student;
import com.smartcampus.service.NotificationService;
import com.smartcampus.util.AppConfig;
import com.smartcampus.util.Session;
import com.smartcampus.util.ThemeManager;
import com.smartcampus.ui.admin.AdminAttendanceView;
import com.smartcampus.ui.admin.AdminCoursesView;
import com.smartcampus.ui.admin.AdminGradesView;
import com.smartcampus.ui.admin.AdminOverviewView;
import com.smartcampus.ui.admin.AdminStudentsView;
import com.smartcampus.ui.admin.AdminSupportView;
import com.smartcampus.ui.admin.AdminUsersView;
import com.smartcampus.ui.admin.ReportsView;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Signed-in application frame: sidebar, header, page host, notifications and toasts.
 */
public class AppShell extends StackPane implements Disposable {

    private final App app;
    private final boolean studentMode;
    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final VBox toastLayer = new VBox(10);
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, String> pageTitles = new LinkedHashMap<>();
    private final Map<String, String> pageSubtitles = new LinkedHashMap<>();

    private final Label pageTitle = new Label();
    private final Label pageSubtitle = new Label();
    private Button bellButton;
    private Label notificationBadge;
    private Button themeButton;
    private Node currentPage;
    private String currentKey;

    /** Builds the shell for a signed-in student. */
    public AppShell(App app, Student student) {
        this(app, true);
        setNavigation(studentMode);
        navigate("dashboard");
    }

    /** Builds the shell for a signed-in staff member. */
    public AppShell(App app, Admin admin) {
        this(app, false);
        setNavigation(studentMode);
        navigate("admin-overview");
    }

    /** Shared constructor that assembles the sidebar, header and content area. */
    private AppShell(App app, boolean studentMode) {
        this.app = app;
        this.studentMode = studentMode;
        getStyleClass().add("app-shell");
        root.getStyleClass().add("app-root");
        content.getStyleClass().add("content-host");
        toastLayer.getStyleClass().add("toast-layer");
        StackPane.setAlignment(toastLayer, Pos.BOTTOM_RIGHT);
        toastLayer.setPadding(new Insets(0, 24, 24, 0));
        toastLayer.setMouseTransparent(true);
        toastLayer.setPickOnBounds(false);

        root.setLeft(buildSidebar());
        root.setTop(buildHeader());
        root.setCenter(content);
        getChildren().addAll(root, toastLayer);
    }

    /** Registers the navigation entries for the student or staff role. */
    private void setNavigation(boolean student) {
        if (student) {
            pageTitles.put("dashboard", "Dashboard");
            pageTitles.put("courses", "Course Registration");
            pageTitles.put("grades", "Grades & GPA");
            pageTitles.put("attendance", "Attendance");
            pageTitles.put("reports", "Report a Problem");
            pageTitles.put("face", "Face ID Registration");

            pageSubtitles.put("dashboard", "Your academic snapshot at a glance");
            pageSubtitles.put("courses", "Enrol in courses and manage your semester load");
            pageSubtitles.put("grades", "Scores, GPA and classification");
            pageSubtitles.put("attendance", "Class presence, warnings and backup QR passes");
            pageSubtitles.put("reports", "Tell support what went wrong and track the response");
            pageSubtitles.put("face", "Enrol your face for sign-in and in-class attendance");
        } else {
            pageTitles.put("admin-overview", "Admin Dashboard");
            pageTitles.put("admin-students", "Students");
            pageTitles.put("admin-courses", "Course Management");
            pageTitles.put("admin-attendance", "Attendance Records");
            pageTitles.put("admin-grades", "Grade Records");
            pageTitles.put("admin-reports", "Reports");
            pageTitles.put("admin-support", "Student Support");
            pageTitles.put("admin-face", "Face Check-in Kiosk");
            pageTitles.put("admin-users", Session.admin().isSuperAdmin()
                    ? "Administrators" : "My Account");

            pageSubtitles.put("admin-overview", "System-wide enrolment, results and attendance");
            pageSubtitles.put("admin-students", "Every registered student on campus");
            pageSubtitles.put("admin-courses", "Create and maintain the course catalogue");
            pageSubtitles.put("admin-attendance", "Live records, manual entries and QR check-in");
            pageSubtitles.put("admin-grades", "All recorded results and score corrections");
            pageSubtitles.put("admin-reports", "Generate PDF transcripts, attendance and summaries");
            pageSubtitles.put("admin-support", "Student problem reports and staff responses");
            pageSubtitles.put("admin-face", "Recognize students and mark attendance automatically");
            pageSubtitles.put("admin-users", Session.admin().isSuperAdmin()
                    ? "Staff accounts, sub-admins and Face ID sign-in"
                    : "Your staff profile and Face ID sign-in");
        }
    }

    /** Builds the branded left sidebar with navigation buttons and account footer. */
    private VBox buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(252);
        sidebar.setMinWidth(252);

        StackPane mark = new StackPane(new Label("SC"));
        mark.getStyleClass().add("logo-mark");
        Label brandName = new Label("Smart Campus");
        brandName.getStyleClass().add("brand-name");
        Label brandSub = new Label("ASSISTANT");
        brandSub.getStyleClass().add("brand-sub");
        VBox brandText = new VBox(1, brandName, brandSub);
        HBox brand = new HBox(12, mark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand");

        Label section = new Label(studentMode ? "MAIN MENU" : "ADMINISTRATION");
        section.getStyleClass().add("nav-section");
        VBox nav = new VBox(5);
        if (studentMode) {
            nav.getChildren().addAll(
                    navButton("dashboard", "Dashboard", Icons.DASHBOARD),
                    navButton("courses", "My Courses", Icons.BOOK),
                    navButton("grades", "Grades & GPA", Icons.CHART),
                    navButton("attendance", "Attendance", Icons.CALENDAR),
                    navButton("reports", "Report a Problem", Icons.ALERT),
                    navButton("face", "Face ID", Icons.FACE)
            );
        } else {
            nav.getChildren().addAll(
                    navButton("admin-overview", "Overview", Icons.DASHBOARD),
                    navButton("admin-students", "Students", Icons.USERS),
                    navButton("admin-courses", "Courses", Icons.BOOK),
                    navButton("admin-attendance", "Attendance", Icons.CALENDAR),
                    navButton("admin-grades", "Grades", Icons.CHART),
                    navButton("admin-reports", "Reports", Icons.FILE),
                    navButton("admin-support", "Support", Icons.ALERT),
                    navButton("admin-face", "Face Kiosk", Icons.FACE),
                    navButton("admin-users", Session.admin().isSuperAdmin()
                            ? "Administrators" : "My Account", Icons.USERS)
            );
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footerLabel = new Label(studentMode ? "SEMESTER" : "ACCESS LEVEL");
        footerLabel.getStyleClass().add("footer-label");
        Label footerValue = new Label(studentMode ? "2025/2026 · First"
                : Session.admin().roleLabel());
        footerValue.getStyleClass().add("footer-value");
        HBox online = new HBox(7);
        Label dot = new Label("●");
        dot.getStyleClass().add("online-dot");
        Label onlineText = new Label("System online");
        onlineText.getStyleClass().add("footer-value");
        online.getChildren().addAll(dot, onlineText);
        online.setAlignment(Pos.CENTER_LEFT);
        VBox footer = new VBox(4, footerLabel, footerValue, online);
        footer.getStyleClass().add("sidebar-footer");
        VBox.setMargin(footer, new Insets(0, 0, 0, 0));

        sidebar.getChildren().addAll(brand, section, nav, spacer, footer);
        return sidebar;
    }

    /** Creates one sidebar navigation button wired to {@link #navigate(String)}. */
    private Button navButton(String key, String text, String iconPath) {
        Button button = new Button(text, Icons.of(iconPath, 18));
        button.getStyleClass().add("nav-item");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setOnAction(event -> navigate(key));
        navButtons.put(key, button);
        return button;
    }

    /** Builds the top bar with page title, theme toggle, notifications and logout. */
    private HBox buildHeader() {
        pageTitle.getStyleClass().add("page-title");
        pageSubtitle.getStyleClass().add("page-subtitle");
        VBox titleBox = new VBox(3, pageTitle, pageSubtitle);

        themeButton = Ui.iconButton(ThemeManager.isDark() ? Icons.SUN : Icons.MOON,
                ThemeManager.isDark() ? "Switch to light mode" : "Switch to dark mode");
        themeButton.setOnAction(event -> {
            ThemeManager.toggle(getScene());
            updateThemeButton();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getChildren().add(themeButton);

        if (studentMode) {
            actions.getChildren().add(buildNotificationButton());
        }

        String displayName;
        String role;
        String initials;
        if (studentMode) {
            Student student = Session.student();
            displayName = student.fullname();
            role = student.levelLabel() + " · " + student.department();
            initials = student.initials();
        } else {
            Admin admin = Session.admin();
            displayName = admin.fullname();
            role = admin.roleLabel();
            initials = admin.initials();
        }

        Label avatarText = new Label(initials);
        avatarText.getStyleClass().add("avatar-text");
        StackPane avatar = new StackPane(avatarText);
        avatar.getStyleClass().add("avatar");
        Label name = new Label(displayName);
        name.getStyleClass().add("user-name");
        Label roleLabel = new Label(role);
        roleLabel.getStyleClass().add("user-role");
        VBox userText = new VBox(1, name, roleLabel);
        HBox user = new HBox(10, avatar, userText);
        user.setAlignment(Pos.CENTER_LEFT);
        user.getStyleClass().add("user-chip");
        actions.getChildren().add(user);

        Button logout = Ui.iconButton(Icons.LOGOUT, "Log out");
        logout.setOnAction(event -> logout());
        actions.getChildren().add(logout);

        HBox header = new HBox(16, titleBox, spacer, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("topbar");
        return header;
    }

    /** Creates the bell button that shows unread notifications. */
    private Button buildNotificationButton() {
        notificationBadge = new Label();
        notificationBadge.getStyleClass().add("notification-badge");
        notificationBadge.setVisible(false);
        notificationBadge.setManaged(false);
        StackPane graphic = new StackPane(Icons.of(Icons.BELL, 18), notificationBadge);
        StackPane.setAlignment(notificationBadge, Pos.TOP_RIGHT);
        notificationBadge.setTranslateX(7);
        notificationBadge.setTranslateY(-7);

        bellButton = new Button();
        bellButton.setGraphic(graphic);
        bellButton.getStyleClass().add("icon-button");
        bellButton.setTooltip(new javafx.scene.control.Tooltip("Notifications"));
        bellButton.setOnAction(event -> showNotifications());
        refreshNotificationBadge();
        return bellButton;
    }

    /** Syncs the theme toggle icon with the active theme. */
    private void updateThemeButton() {
        if (themeButton == null) {
            return;
        }
        themeButton.setGraphic(Icons.of(ThemeManager.isDark() ? Icons.SUN : Icons.MOON, 18));
        themeButton.setTooltip(new javafx.scene.control.Tooltip(
                ThemeManager.isDark() ? "Switch to light mode" : "Switch to dark mode"));
    }

    /** Reloads the unread notification count shown on the bell. */
    public void refreshNotificationBadge() {
        if (!studentMode || notificationBadge == null) {
            return;
        }
        try {
            int count = new NotificationService().unreadCount(Session.student().id());
            notificationBadge.setText(count > 9 ? "9+" : String.valueOf(count));
            notificationBadge.setVisible(count > 0);
            notificationBadge.setManaged(count > 0);
        } catch (Exception e) {
            notificationBadge.setVisible(false);
            notificationBadge.setManaged(false);
        }
    }

    /** Opens the notification popover and marks everything read. */
    private void showNotifications() {
        if (!studentMode) {
            return;
        }
        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);

        VBox card = new VBox(0);
        card.getStyleClass().add("notification-popup");
        card.getStylesheets().addAll(ThemeManager.stylesheets());
        card.setPrefWidth(390);

        Label heading = new Label("Notifications");
        heading.getStyleClass().add("notification-heading");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button markRead = Ui.link("Mark all read");
        HBox header = new HBox(8, heading, spacer, markRead);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("notification-header");

        VBox list = new VBox(0);
        try {
            List<Notification> notifications = new NotificationService()
                    .recent(Session.student().id(), 8);
            if (notifications.isEmpty()) {
                Label empty = new Label("You're all caught up. New alerts will appear here.");
                empty.getStyleClass().add("muted");
                empty.setWrapText(true);
                VBox emptyBox = new VBox(empty);
                emptyBox.setPadding(new Insets(22));
                list.getChildren().add(emptyBox);
            } else {
                for (Notification notification : notifications) {
                    list.getChildren().add(notificationRow(notification));
                }
            }
            long unread = notifications.stream().filter(n -> !n.read()).count();
            markRead.setVisible(unread > 0);
            markRead.setOnAction(event -> {
                try {
                    new NotificationService().markAllRead(Session.student().id());
                    refreshNotificationBadge();
                    popup.hide();
                    toast("All notifications marked as read.");
                } catch (Exception e) {
                    toastError("Could not update notifications.");
                }
            });
        } catch (Exception e) {
            list.getChildren().add(new Label("Could not load notifications: " + e.getMessage()));
        }

        Button close = Ui.secondary("Close");
        close.setOnAction(event -> popup.hide());
        HBox footer = new HBox(close);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 16, 14, 16));
        footer.getStyleClass().add("notification-footer");

        card.getChildren().addAll(header, list, footer);
        popup.getContent().add(card);

        if (bellButton != null && bellButton.getScene() != null) {
            var bounds = bellButton.localToScreen(bellButton.getBoundsInLocal());
            if (bounds != null) {
                popup.show(bellButton, bounds.getMaxX() - 390, bounds.getMaxY() + 10);
            }
        }
    }

    /** Renders one notification row with icon, title, message and relative time. */
    private HBox notificationRow(Notification notification) {
        Label dot = new Label("●");
        dot.getStyleClass().addAll("notification-dot",
                switch (notification.type()) {
                    case WARNING -> "notification-dot-warning";
                    case SUCCESS -> "notification-dot-success";
                    default -> "notification-dot-info";
                });
        Label title = new Label(notification.title());
        title.getStyleClass().add("notification-title");
        Label message = new Label(notification.message());
        message.getStyleClass().add("notification-message");
        message.setWrapText(true);
        message.setMaxWidth(310);
        Label time = new Label(relativeTime(notification.createdAt()));
        time.getStyleClass().add("notification-time");
        VBox text = new VBox(5, title, message, time);
        HBox row = new HBox(10, dot, text);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("notification-item");
        if (notification.read()) {
            row.setOpacity(0.6);
        }
        return row;
    }

    /** Formats a timestamp as "just now", minutes, hours or a short date. */
    private String relativeTime(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        LocalDateTime now = LocalDateTime.now();
        long minutes = java.time.Duration.between(time, now).toMinutes();
        if (minutes < 1) {
            return "Just now";
        }
        if (minutes < 60) {
            return minutes + "m ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + "h ago";
        }
        if (time.toLocalDate().equals(now.toLocalDate().minusDays(1))) {
            return "Yesterday";
        }
        return time.format(DateTimeFormatter.ofPattern("d MMM"));
    }

    /** Switches the content area to the requested page and updates the header. */
    public void navigate(String key) {
        if (!pageTitles.containsKey(key)) {
            return;
        }
        disposeCurrentPage();
        currentPage = createView(key);
        currentKey = key;
        ScrollPane scroll = new ScrollPane(currentPage);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("page-scroll");
        content.getChildren().setAll(scroll);

        pageTitle.setText(pageTitles.get(key));
        pageSubtitle.setText(pageSubtitles.get(key));
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("active");
            if (entry.getKey().equals(key)) {
                entry.getValue().getStyleClass().add("active");
            }
        }
        refreshNotificationBadge();
    }

    /** Factory that builds the view for a navigation key and user role. */
    private Node createView(String key) {
        return switch (key) {
            case "dashboard" -> new DashboardView(this);
            case "courses" -> new CoursesView(this);
            case "grades" -> new GradesView(this);
            case "attendance" -> new AttendanceView(this);
            case "reports" -> new ReportProblemView(this);
            case "face" -> new FaceView(this, false);
            case "admin-overview" -> new AdminOverviewView(this);
            case "admin-students" -> new AdminStudentsView(this);
            case "admin-courses" -> new AdminCoursesView(this);
            case "admin-attendance" -> new AdminAttendanceView(this);
            case "admin-grades" -> new AdminGradesView(this);
            case "admin-reports" -> new ReportsView(this);
            case "admin-support" -> new AdminSupportView(this);
            case "admin-face" -> new FaceView(this, true);
            case "admin-users" -> new AdminUsersView(this);
            default -> throw new IllegalArgumentException("Unknown page: " + key);
        };
    }

    /** Releases camera/thread resources held by the current page, if any. */
    private void disposeCurrentPage() {
        if (currentPage instanceof Disposable disposable) {
            disposable.dispose();
        }
    }

    /** Asks for confirmation, then ends the session. */
    private void logout() {
        if (Ui.confirm(window(), "Log out of Smart Campus?", "You can sign back in at any time.", "Log out")) {
            disposeCurrentPage();
            app.logout();
        }
    }

    @Override
    /** Stops any running page before the window closes. */
    public void dispose() {
        disposeCurrentPage();
    }

    /** Returns the window that owns this shell. */
    public Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }

    /** Returns the application instance for navigation callbacks. */
    public App app() {
        return app;
    }

    /** Shows a success toast. */
    public void toast(String message) {
        showToast(message, "toast-success", Icons.CHECK);
    }

    /** Shows an error toast. */
    public void toastError(String message) {
        showToast(message, "toast-error", Icons.ALERT);
    }

    /** Shows an informational toast. */
    public void toastInfo(String message) {
        showToast(message, "toast-info", Icons.BELL);
    }

    /** Animates a toast into the overlay and removes it after a delay. */
    private void showToast(String message, String variant, String iconPath) {
        Label text = new Label(message);
        text.setWrapText(true);
        text.setMaxWidth(380);
        text.getStyleClass().add("toast-text");
        HBox toast = new HBox(10, Icons.of(iconPath, 18), text);
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.getStyleClass().addAll("toast", variant);
        toast.setOpacity(0);
        toastLayer.getChildren().add(toast);
        while (toastLayer.getChildren().size() > 3) {
            toastLayer.getChildren().remove(0);
        }
        FadeTransition in = new FadeTransition(Duration.millis(180), toast);
        in.setFromValue(0);
        in.setToValue(1);
        PauseTransition stay = new PauseTransition(Duration.millis(3600));
        FadeTransition out = new FadeTransition(Duration.millis(280), toast);
        out.setFromValue(1);
        out.setToValue(0);
        SequentialTransition sequence = new SequentialTransition(in, stay, out);
        sequence.setOnFinished(event -> toastLayer.getChildren().remove(toast));
        sequence.play();
    }

    /** Returns the key of the page currently displayed. */
    public String currentKey() {
        return currentKey;
    }
}
