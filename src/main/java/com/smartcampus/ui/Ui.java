package com.smartcampus.ui;

import com.smartcampus.util.ThemeManager;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Small factory for the repeated visual building blocks.
 */
public final class Ui {

    private Ui() {
    }

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static Label sectionTitle(String text) {
        return label(text, "section-title");
    }

    public static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        return label;
    }

    public static VBox card(double spacing, Node... children) {
        VBox box = new VBox(spacing, children);
        box.getStyleClass().add("card");
        return box;
    }

    public static VBox card(Node... children) {
        return card(14, children);
    }

    public static HBox hbox(double spacing, Node... children) {
        return new HBox(spacing, children);
    }

    public static HBox row(Node... children) {
        HBox box = new HBox(12, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    public static Button primary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    public static Button primary(String text, String iconPath) {
        Button button = primary(text);
        button.setGraphic(Icons.of(iconPath, 16));
        return button;
    }

    public static Button secondary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        return button;
    }

    public static Button secondary(String text, String iconPath) {
        Button button = secondary(text);
        button.setGraphic(Icons.of(iconPath, 16));
        return button;
    }

    public static Button danger(String text, String iconPath) {
        Button button = new Button(text);
        button.getStyleClass().add("danger-button");
        if (iconPath != null) {
            button.setGraphic(Icons.of(iconPath, 16));
        }
        return button;
    }

    public static Button success(String text, String iconPath) {
        Button button = new Button(text);
        button.getStyleClass().add("success-button");
        if (iconPath != null) {
            button.setGraphic(Icons.of(iconPath, 16));
        }
        return button;
    }

    public static Button iconButton(String iconPath, String tooltip) {
        Button button = new Button();
        button.setGraphic(Icons.of(iconPath, 18));
        button.getStyleClass().add("icon-button");
        button.setAccessibleText(tooltip);
        button.setTooltip(new javafx.scene.control.Tooltip(tooltip));
        return button;
    }

    public static Button link(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("link-button");
        return button;
    }

    public static Label badge(String text, String variant) {
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", variant);
        return label;
    }

    public static Label statusBadge(String text) {
        return badge(text, variantForStatus(text));
    }

    private static String variantForStatus(String status) {
        if (status == null) {
            return "badge-muted";
        }
        return switch (status.toLowerCase()) {
            case "present", "a", "active", "success" -> "badge-success";
            case "late", "warning" -> "badge-warning";
            case "absent", "f", "danger" -> "badge-danger";
            case "info" -> "badge-info";
            default -> "badge-muted";
        };
    }

    public static TextField searchField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("search-field");
        return field;
    }

    public static void styleDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().setAll(ThemeManager.stylesheets());
        pane.getStyleClass().add("app-dialog");
    }

    public static void error(Window owner, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("Something went wrong");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.getDialogPane().setPrefWidth(500);
        styleDialog(alert);
        alert.showAndWait();
    }

    public static void info(Window owner, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(owner);
        alert.setTitle("Smart Campus");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.getDialogPane().setPrefWidth(480);
        styleDialog(alert);
        alert.showAndWait();
    }

    public static boolean confirm(Window owner, String header, String message, String actionLabel) {
        ButtonType action = new ButtonType(actionLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, cancel, action);
        alert.initOwner(owner);
        alert.setTitle("Please confirm");
        alert.setHeaderText(header);
        alert.getDialogPane().setPrefWidth(480);
        alert.getDialogPane().lookup(".content.label");
        styleDialog(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == action;
    }

    public static void grow(Node node) {
        HBox.setHgrow(node, Priority.ALWAYS);
    }
}
