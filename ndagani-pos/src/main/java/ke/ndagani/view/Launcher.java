package ke.ndagani.view;

import javafx.application.Application;

/**
 * Plain entry point for the point-of-sale client. Starting JavaFX through a class that does not itself
 * extend Application avoids the "JavaFX runtime components are missing" error in IDEs.
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(PosApp.class, args);
    }
}
