package com.smartcampus;

import javafx.application.Application;

/**
 * Plain launcher so the app can also start from a runnable classpath (IDE-friendly).
 * Delegates to the JavaFX {@link App} without making the main class itself an
 * {@code Application}, which avoids the "JavaFX runtime components are missing" error.
 */
public final class Launcher {

    /** Utility class: prevent instantiation. */
    private Launcher() {
    }

    /** Starts the JavaFX application. */
    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
