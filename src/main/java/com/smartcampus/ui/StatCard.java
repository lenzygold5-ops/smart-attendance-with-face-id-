package com.smartcampus.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Compact KPI card used across the student and admin dashboards.
 */
public class StatCard extends VBox {

    private final Label valueLabel;
    private final Label hintLabel;

    /** Creates a KPI card with a title, value, hint, accent and icon. */
    public StatCard(String title, String value, String hint, String accent, String iconPath) {
        super(10);
        getStyleClass().addAll("stat-card", accent);
        setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(this, Priority.ALWAYS);

        Label titleLabel = new Label(title.toUpperCase());
        titleLabel.getStyleClass().add("stat-label");
        StackPane icon = new StackPane(Icons.of(iconPath, 20));
        icon.getStyleClass().add("stat-icon");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, titleLabel, spacer, icon);
        top.setAlignment(Pos.CENTER_LEFT);

        valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        hintLabel = new Label(hint);
        hintLabel.getStyleClass().add("stat-hint");
        hintLabel.setWrapText(true);
        getChildren().addAll(top, valueLabel, hintLabel);
    }

    /** Updates the large metric value. */
    public void setValue(String value) {
        valueLabel.setText(value);
    }

    /** Updates the secondary hint line. */
    public void setHint(String hint) {
        hintLabel.setText(hint);
    }
}
