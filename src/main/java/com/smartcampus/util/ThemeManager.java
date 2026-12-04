package com.smartcampus.util;

import javafx.scene.Scene;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Applies the light/dark stylesheet pair and remembers the user's choice.
 */
public final class ThemeManager {

    private static final Preferences PREFS = Preferences.userRoot().node("smartcampus");
    private static boolean dark;

    private ThemeManager() {
    }

    static {
        dark = PREFS.getBoolean("darkMode", false);
    }

    public static boolean isDark() {
        return dark;
    }

    public static void toggle(Scene scene) {
        dark = !dark;
        PREFS.putBoolean("darkMode", dark);
        apply(scene);
    }

    public static void apply(Scene scene) {
        List<String> sheets = new ArrayList<>();
        URL base = ThemeManager.class.getResource("/css/app.css");
        if (base != null) {
            sheets.add(base.toExternalForm());
        }
        if (dark) {
            URL darkSheet = ThemeManager.class.getResource("/css/dark.css");
            if (darkSheet != null) {
                sheets.add(darkSheet.toExternalForm());
            }
        }
        scene.getStylesheets().setAll(sheets);
    }

    public static List<String> stylesheets() {
        List<String> sheets = new ArrayList<>();
        URL base = ThemeManager.class.getResource("/css/app.css");
        if (base != null) {
            sheets.add(base.toExternalForm());
        }
        if (dark) {
            URL darkSheet = ThemeManager.class.getResource("/css/dark.css");
            if (darkSheet != null) {
                sheets.add(darkSheet.toExternalForm());
            }
        }
        return sheets;
    }
}
