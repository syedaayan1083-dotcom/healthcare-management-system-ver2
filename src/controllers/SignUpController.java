package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
//import javafx.scene.control.PasswordField;
import controls.PasswordInput;
import javafx.scene.control.TextField;
import models.Role;
import services.AuthService;
import services.AuthService.AuthException;
import utils.Animations;
import utils.SceneNavigator;
import utils.Session;

// One sign-up screen for Patient and Doctor.
// Same fields; only the prompts differ (Age/Experience, Disease/Specialization).
public class SignUpController implements Initializable {

    @FXML
    private Label titleLabel;
    @FXML
    private TextField nameField;
    @FXML
    private TextField ageExpField;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField contactField;
    @FXML
    private TextField extraField;
    @FXML
    private TextField usernameField;
    /* @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmField; */
    @FXML
    private PasswordInput passwordField;

    @FXML
    private PasswordInput confirmField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button createBtn;
    @FXML
    private Button backBtn;

    private Role role;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        role = Session.getRole();
        genderBox.getItems().addAll("Male", "Female", "Other");

        if (role == Role.DOCTOR) {
            titleLabel.setText("Doctor Sign Up");
            ageExpField.setPromptText("Experience (years)");
            extraField.setPromptText("Specialization");
        } else {
            titleLabel.setText("Patient Sign Up");
            ageExpField.setPromptText("Age (years)");
            extraField.setPromptText("Disease (optional)");
        }
        Animations.hoverGrow(createBtn, 1.10);
    }

    @FXML
    private void handleSignUp() {
        String name = nameField.getText().trim();
        String numberText = ageExpField.getText().trim();
        String gender = genderBox.getValue();
        String contact = contactField.getText().trim();
        String extra = extraField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmField.getText();

        // ---- validation (clear message for each problem) ----
        if (name.isEmpty() || numberText.isEmpty() || gender == null || contact.isEmpty()
                || username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showError("Please fill in all the fields.");
            return;
        }
        if (role == Role.DOCTOR && extra.isEmpty()) {
            showError("Please enter your specialization.");
            return;
        }
        if (name.length() > 100) {
            showError("Name is too long (maximum 100 characters).");
            return;
        }

        int number;
        try {
            number = Integer.parseInt(numberText);
        } catch (NumberFormatException e) {
            showError((role == Role.DOCTOR ? "Experience" : "Age") + " must be a whole number.");
            return;
        }
        if (role == Role.PATIENT && (number < 1 || number > 130)) {
            showError("Age must be between 1 and 130.");
            return;
        }
        if (role == Role.DOCTOR && (number < 0 || number > 70)) {
            showError("Experience must be between 0 and 70 years.");
            return;
        }

        if (!contact.matches("[0-9]{11}")) {
            showError("Contact number must contain exactly 11 digits.");
            return;
        }
        if (extra.length() > 100) {
            showError("The " + (role == Role.DOCTOR ? "specialization" : "disease")
                    + " text is too long (maximum 100 characters).");
            return;
        }
        if (!username.matches("[a-z0-9._]{3,30}")) {
    showError("Username can only contain lowercase letters (a-z), "
            + "numbers, dots and underscores. "
            + "Length must be between 3 and 30 characters.");
    return;
}
        if (password.length() < 6) {
            showError("Password must be at least 6 characters.");
            return;
        }
        if (password.length() > 64) {
            showError("Password is too long (maximum 64 characters).");
            return;
        }
        if (!password.equals(confirm)) {
            showError("The two passwords do not match.");
            return;
        }

        // ---- save ----
        try {
            if (role == Role.DOCTOR) {
                AuthService.signUpDoctor(name, number, gender, contact, extra, username, password);
            } else {
                AuthService.signUpPatient(name, number, gender, contact,
                        extra.isEmpty() ? "Not specified" : extra, username, password);
            }
        } catch (AuthException e) {
            showError(e.getMessage());               // e.g. username already taken
            return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Account created");
        alert.setHeaderText(null);
        alert.setContentText("Your account was created. Please log in.");
        alert.showAndWait();
        SceneNavigator.showAuth("login");
    }

    @FXML
    private void goBack() {
        SceneNavigator.showAuth("auth-choice");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        Animations.shake(errorLabel);
    }
}
