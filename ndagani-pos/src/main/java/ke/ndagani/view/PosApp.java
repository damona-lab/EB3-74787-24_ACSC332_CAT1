package ke.ndagani.view;

import java.io.IOException;
import java.net.URL;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import ke.ndagani.model.User;

/** JavaFX point-of-sale client: shows the login screen, then the main window. */
public class PosApp extends Application {
    private static Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        primaryStage.setTitle("Ndagani Agrovet - Point of Sale");
        showLogin();
        primaryStage.show();
    }

    /** Shows the login screen (also used by Log out). */
    public static void showLogin() {
        try {
            URL resource = PosApp.class.getResource("/fxml/login.fxml");
            if (resource == null) {
                throw new IllegalStateException("Missing screen resource: /fxml/login.fxml");
            }
            FXMLLoader loader = new FXMLLoader(resource);
            setScene(loader.load(), 900, 560);
        } catch (IOException | RuntimeException e) {
            fatal("Could not load the login screen", e);
        }
    }

    /** Opens the main window for a signed-in user; menu items are shown according to the role. */
    public static void showMain(User user) {
        try {
            URL resource = PosApp.class.getResource("/fxml/main.fxml");
            if (resource == null) {
                throw new IllegalStateException("Missing screen resource: /fxml/main.fxml");
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            MainController controller = loader.getController();
            controller.init(user);
            setScene(root, 1180, 720);
        } catch (IOException | RuntimeException e) {
            fatal("Could not load the main screen", e);
        }
    }

    private static void setScene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        URL stylesheet = PosApp.class.getResource("/css/pos.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Missing stylesheet resource: /css/pos.css");
        }
        scene.getStylesheets().add(stylesheet.toExternalForm());
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    private static void fatal(String context, Throwable error) {
        String detail = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        new Alert(Alert.AlertType.ERROR, context + ": " + detail).showAndWait();
    }
}
