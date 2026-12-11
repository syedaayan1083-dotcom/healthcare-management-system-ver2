package utils;

import java.util.Optional;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

// All the pop-up messages in one place.
public final class Dialogs {

    private Dialogs() {}

    public static void info(String title, String message) { show(Alert.AlertType.INFORMATION, title, message); }

    public static void warn(String title, String message) { show(Alert.AlertType.WARNING, title, message); }

    public static void error(String title, String message) { show(Alert.AlertType.ERROR, title, message); }

    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    // Asks for a password (used before dangerous actions such as deleting an account).
    // Returns empty if the user pressed Cancel.
    public static Optional<String> askPassword(String title, String message) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        Label text = new Label(message);
        text.setWrapText(true);
        text.setMaxWidth(380);
        PasswordField field = new PasswordField();
        field.setPromptText("Your password");
        VBox box = new VBox(12, text, field);
        box.setPrefWidth(400);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK ? field.getText() : null);
        Platform.runLater(field::requestFocus);
        return dialog.showAndWait();
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
