package com.smartcampus;

import com.smartcampus.db.Database;
import com.smartcampus.model.Admin;
import com.smartcampus.model.Student;
import com.smartcampus.ui.AppShell;
import com.smartcampus.ui.Icons;
import com.smartcampus.ui.LoginView;
import com.smartcampus.ui.RegisterView;
import com.smartcampus.ui.Ui;
import com.smartcampus.util.AppConfig;
import com.smartcampus.util.Session;
import com.smartcampus.util.ThemeManager;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class App extends Application {

    private Stage stage;
    private Scene scene;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double width = Math.max(1024, Math.min(1360, screen.getWidth() - 24));
        double height = Math.max(640, Math.min(860, screen.getHeight() - 48));
        this.scene = new Scene(buildSplash(), width, height);
        ThemeManager.apply(scene);
        stage.setScene(scene);
        stage.setTitle(AppConfig.appName());
        stage.setMinWidth(Math.min(1100, width));
        stage.setMinHeight(Math.min(700, height));
        stage.centerOnScreen();
        stage.show();
        bootstrap();
    }

    private void bootstrap() {
        scene.setRoot(buildSplash());
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                Database.bootstrap();
                return null;
            }
        };
        task.setOnSucceeded(event -> showLogin());
        task.setOnFailed(event -> showDatabaseError(task.getException()));
        Thread thread = new Thread(task, "database-bootstrap");
        thread.setDaemon(true);
        thread.start();
    }

    public void showLogin() {
        Session.clear();
        scene.setRoot(new LoginView(this));
        stage.setTitle(AppConfig.appName() + " · Sign in");
    }

    public void showRegister() {
        Session.clear();
        scene.setRoot(new RegisterView(this));
        stage.setTitle(AppConfig.appName() + " · Create account");
    }

    public void showStudentHome(Student student) {
        Session.login(student);
        scene.setRoot(new AppShell(this, student));
        stage.setTitle(AppConfig.appName() + " · " + student.fullname());
    }

    public void showAdminHome(Admin admin) {
        Session.login(admin);
        scene.setRoot(new AppShell(this, admin));
        stage.setTitle(AppConfig.appName() + " · Administrator");
    }

    public void logout() {
        Session.clear();
        showLogin();
    }

    public Stage stage() {
        return stage;
    }

    private Parent buildSplash() {
        StackPane root = new StackPane();
        root.getStyleClass().add("splash");
        StackPane mark = new StackPane(new Label("SC"));
        mark.getStyleClass().add("splash-mark");
        Label title = new Label(AppConfig.appName());
        title.getStyleClass().add("splash-title");
        Label subtitle = new Label("Preparing your campus workspace…");
        subtitle.getStyleClass().add("splash-subtitle");
        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(36, 36);
        VBox box = new VBox(14, mark, title, subtitle, indicator);
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(460);
        root.getChildren().add(box);
        return root;
    }

    private void showDatabaseError(Throwable failure) {
        Throwable root = failure;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();

        StackPane page = new StackPane();
        page.getStyleClass().add("splash");
        StackPane icon = new StackPane(Icons.of(Icons.ALERT, 30));
        icon.getStyleClass().add("error-mark");
        Label title = new Label("The database is not reachable");
        title.getStyleClass().add("splash-title");
        Label description = new Label(
                "Smart Campus needs its MySQL database before the portal can start.\n\n"
                        + "Run  tools\\start-db.ps1  from the project folder, then retry.");
        description.getStyleClass().add("splash-subtitle");
        description.setWrapText(true);
        description.setMaxWidth(660);
        Label detail = new Label(message);
        detail.getStyleClass().add("error-detail");
        detail.setWrapText(true);
        detail.setMaxWidth(660);

        Button retry = Ui.primary("Retry connection", Icons.REFRESH);
        retry.setOnAction(event -> bootstrap());
        Button exit = Ui.secondary("Exit");
        exit.setOnAction(event -> stage.close());
        HBox actions = new HBox(10, retry, exit);
        actions.setAlignment(Pos.CENTER);

        VBox box = new VBox(14, icon, title, description, detail, actions);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(40));
        box.getStyleClass().add("error-card");
        page.getChildren().add(box);
        scene.setRoot(page);
    }
}
