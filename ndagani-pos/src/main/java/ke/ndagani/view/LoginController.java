package ke.ndagani.view;

import java.util.Arrays;
import java.util.Optional;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import ke.ndagani.dao.JdbcUserDao;
import ke.ndagani.dao.UserDao;
import ke.ndagani.model.User;
import ke.ndagani.security.PasswordHasher;

/** Controller of login.fxml. Passwords are verified against salted PBKDF2 hashes, never in plain text. */
public class LoginController {
    private static final int MAX_ATTEMPTS = 3;
    private static final int LOCK_SECONDS = 30;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label messageLabel;

    private final UserDao userDao = new JdbcUserDao();
    private final BooleanProperty locked = new SimpleBooleanProperty(false);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private int failedAttempts;

    @FXML
    private void initialize() {
        loginButton.disableProperty().bind(locked.or(busy));
    }

    @FXML
    private void onLogin() {
        if (loginButton.isDisabled()) {
            return; // Enter key pressed in the password field while locked
        }
        String username = usernameField.getText().trim();
        char[] password = passwordField.getText().toCharArray();
        if (username.isEmpty() || password.length == 0) {
            messageLabel.setText("Enter your username and password.");
            return;
        }
        busy.set(true);
        Task<Optional<User>> task = new Task<>() {
            @Override
            protected Optional<User> call() throws Exception {
                try {
                    Optional<User> found = userDao.findByUsername(username);
                    // Always do one hash verification so response time does not reveal valid usernames.
                    String hash = found.map(User::getPasswordHash).orElse(PasswordHasher.DUMMY_HASH);
                    boolean match = PasswordHasher.verify(password, hash);
                    return match ? found : Optional.empty();
                } finally {
                    Arrays.fill(password, '\0');
                }
            }
        };
        task.setOnSucceeded(e -> {
            busy.set(false);
            Optional<User> user = task.getValue();
            if (user.isPresent()) {
                PosApp.showMain(user.get());
            } else {
                onFailure();
            }
        });
        task.setOnFailed(e -> {
            busy.set(false);
            Throwable error = task.getException();
            String message = error == null || error.getMessage() == null
                    ? "Login failed because of an unexpected error." : error.getMessage();
            new Alert(Alert.AlertType.ERROR, message).showAndWait();
        });
        try {
            Thread t = new Thread(task, "login-task");
            t.setDaemon(true);
            t.start();
        } catch (RuntimeException e) {
            busy.set(false);
            String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            new Alert(Alert.AlertType.ERROR, "Could not start login: " + detail).showAndWait();
            Arrays.fill(password, '\0');
            return;
        }
        passwordField.clear();
    }

    private void onFailure() {
        failedAttempts++;
        if (failedAttempts >= MAX_ATTEMPTS) {
            lock();
        } else {
            messageLabel.setText("Invalid username or password (attempt " + failedAttempts + " of " + MAX_ATTEMPTS + ").");
        }
    }

    /** After three failed attempts the Login button is disabled for 30 seconds. */
    private void lock() {
        locked.set(true);
        int[] remaining = {LOCK_SECONDS};
        messageLabel.setText("Too many failed attempts. Try again in " + remaining[0] + " seconds.");
        Timeline countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            remaining[0]--;
            messageLabel.setText("Too many failed attempts. Try again in " + remaining[0] + " seconds.");
        }));
        countdown.setCycleCount(LOCK_SECONDS);
        countdown.setOnFinished(e -> {
            locked.set(false);
            failedAttempts = 0;
            messageLabel.setText("You may try again.");
        });
        countdown.play();
    }
}
