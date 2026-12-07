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

    /** Utility class: prevent instantiation. */
    private Ui() {
    }

    /** Creates a label with optional CSS style classes. */
    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    /** Creates a section-heading label. */
    public static Label sectionTitle(String text) {
        return label(text, "section-title");
    }

    /** Creates a muted secondary label. */
    public static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        label.setWrapText(true);
        return label;
    }

    /** Creates a card container with an explicit spacing and children. */
    public static VBox card(double spacing, Node... children) {
        VBox box = new VBox(spacing, children);
        box.getStyleClass().add("card");
        return box;
    }

    /** Creates a default-spacing card container. */
    public static VBox card(Node... children) {
        return card(14, children);
    }

    /** Horizontal box with a spacing and children. */
    public static HBox hbox(double spacing, Node... children) {
        return new HBox(spacing, children);
    }

    /** Horizontal row with default spacing and vertical centring. */
    public static HBox row(Node... children) {
        HBox box = new HBox(12, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Returns a flexible horizontal spacer that grows to fill space. */
    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    /** Creates a primary text button. */
    public static Button primary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    /** Creates a primary button with a leading icon. */
    public static Button primary(String text, String iconPath) {
        Button button = primary(text);
        button.setGraphic(Icons.of(iconPath, 16));
        return button;
    }

    /** Creates a secondary text button. */
    public static Button secondary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        return button;
    }

    /** Creates a secondary button with a leading icon. */
    public static Button secondary(String text, String iconPath) {
        Button button = secondary(text);
        button.setGraphic(Icons.of(iconPath, 16));
        return button;
    }

    /** Creates a destructive (red) button with an icon. */
    public static Button danger(String text, String iconPath) {
        Button button = new Button(text);
        button.getStyleClass().add("danger-button");
        if (iconPath != null) {
            button.setGraphic(Icons.of(iconPath, 16));
        }
        return button;
    }

    /** Creates a positive (green) button with an icon. */
    public static Button success(String text, String iconPath) {
        Button button = new Button(text);
        button.getStyleClass().add("success-button");
        if (iconPath != null) {
            button.setGraphic(Icons.of(iconPath, 16));
        }
        return button;
    }

    /** Creates a compact icon-only button with a tooltip. */
    public static Button iconButton(String iconPath, String tooltip) {
        Button button = new Button();
        button.setGraphic(Icons.of(iconPath, 18));
        button.getStyleClass().add("icon-button");
        button.setAccessibleText(tooltip);
        button.setTooltip(new javafx.scene.control.Tooltip(tooltip));
        return button;
    }

    /** Creates a text-only link-style button. */
    public static Button link(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("link-button");
        return button;
    }

    /** Creates a small badge label with the given colour variant. */
    public static Label badge(String text, String variant) {
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", variant);
        return label;
    }

    /** Creates a badge coloured from an attendance/grade status string. */
    public static Label statusBadge(String text) {
        return badge(text, variantForStatus(text));
    }

    /** Maps a status word to its badge colour variant. */
    private static String variantForStatus(String status) {
        if (status == null) {
            return "badge-muted";
        }
        return switch (status.toLowerCase()) {
            case "present", "a", "active", "success", "resolved" -> "badge-success";
            case "late", "warning", "open" -> "badge-warning";
            case "absent", "f", "danger" -> "badge-danger";
            case "info", "in progress", "in_progress" -> "badge-info";
            default -> "badge-muted";
        };
    }

    /** Creates a text field styled for search inputs. */
    public static TextField searchField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("search-field");
        return field;
    }

    /** Applies the app stylesheet to a dialog. */
    public static void styleDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().setAll(ThemeManager.stylesheets());
        pane.getStyleClass().add("app-dialog");
    }

    /** Shows a modal error dialog owned by the given window. */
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

    /** Shows a modal information dialog owned by the given window. */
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

    /** Shows a yes/no confirmation dialog and returns the user's choice. */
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

    /** Makes a node expand to fill its parent. */
    public static void grow(Node node) {
        HBox.setHgrow(node, Priority.ALWAYS);
    }
}
