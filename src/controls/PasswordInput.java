
package controls;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.StackPane;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;



public class PasswordInput extends StackPane {

    private final PasswordField passwordField;
    private final Label promptLabel;

    public PasswordInput() {

        // Actual password field
        passwordField = new PasswordField();

        // Smaller masking dots
        passwordField.getStyleClass().add("pill-field");

        // Separate placeholder label
        promptLabel = new Label();

        promptLabel.getStyleClass().add("password-prompt");
        promptLabel.setMouseTransparent(true);

        // Position placeholder inside the field
        setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(passwordField, promptLabel);

        passwordField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setPrefHeight(40);

        // Update placeholder visibility whenever text changes
        passwordField.textProperty().addListener(
            (observable, oldValue, newValue) -> updatePrompt()
        );

        updatePrompt();
    }

    // Set placeholder text from FXML
    public void setPromptText(String text) {
        promptLabel.setText(text);
    }

    // Get placeholder text
    public String getPromptText() {
        return promptLabel.getText();
    }

    public String getText() {
        return passwordField.getText();
    }

    public void clear() {
        passwordField.clear();
    }

    private void updatePrompt() {
        promptLabel.setVisible(passwordField.getText().isEmpty());
    }

    public void setOnAction(EventHandler<ActionEvent> handler) {
        passwordField.setOnAction(handler);
    }
    public EventHandler<ActionEvent> getOnAction() {
        return passwordField.getOnAction();
    }
}
