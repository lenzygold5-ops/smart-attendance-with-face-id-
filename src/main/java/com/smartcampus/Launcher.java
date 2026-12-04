package com.smartcampus;

import javafx.application.Application;

/**
 * Plain launcher so the app can also start from a runnable classpath (IDE-friendly).
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
