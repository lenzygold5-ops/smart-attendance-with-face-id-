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

    /** Utility class: prevent instantiation. */
    private ThemeManager() {
    }

    static {
        dark = PREFS.getBoolean("darkMode", false);
    }

    /** Returns true when the saved theme is dark. */
    public static boolean isDark() {
        return dark;
    }

    /** Switches between light and dark and re-applies the stylesheets. */
    public static void toggle(Scene scene) {
        dark = !dark;
        PREFS.putBoolean("darkMode", dark);
        apply(scene);
    }

    /** Applies the active theme stylesheets to a scene. */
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

    /** Returns the stylesheet URLs for the active theme. */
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
