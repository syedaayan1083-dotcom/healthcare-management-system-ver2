package utils;

import controllers.AuthShellController;
import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

// The one place that switches screens.
public final class SceneNavigator {

    private static Stage stage;
    private static Parent shellRoot;           // the blue-and-white frame
    private static AuthShellController shell;

    private SceneNavigator() {}

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    // Shows one of the start-flow pages (role-select, auth-choice, login, signup)
    // inside the blue-and-white frame. The frame itself stays; only the white side changes.
    public static void showAuth(String page) {
        try {
            boolean frameVisible = shellRoot != null
                    && stage.getScene() != null
                    && stage.getScene().getRoot() == shellRoot;

            if (!frameVisible) {
                FXMLLoader loader = new FXMLLoader(
                        SceneNavigator.class.getResource("/views/auth-shell.fxml"));
                shellRoot = loader.load();
                shell = loader.getController();
                stage.setMaximized(false);
                stage.setScene(newScene(shellRoot, 1000, 600));
                stage.sizeToScene();
                stage.centerOnScreen();
            }

            Parent content = FXMLLoader.load(
                    SceneNavigator.class.getResource("/views/" + page + ".fxml"));
            shell.setPage(content);
            Animations.fadeIn(content, 0.5);

        } catch (IOException e) {
            throw new IllegalStateException("Could not load page: " + page, e);
        }
    }

    // Shows a full-size portal screen (dashboards from Part C onwards).
    public static void showPortal(String fxmlName) {
        try {
            Parent root = FXMLLoader.load(
                    SceneNavigator.class.getResource("/views/" + fxmlName + ".fxml"));
            stage.setScene(newScene(root, 1400, 800));
            stage.setMaximized(true);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load screen: " + fxmlName, e);
        }
    }

    private static Scene newScene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(
                SceneNavigator.class.getResource("/styles/app.css").toExternalForm());
        return scene;
    }
}
