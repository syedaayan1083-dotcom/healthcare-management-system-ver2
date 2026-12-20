package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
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

// One login screen for all three roles. Session.getRole() says which one.
public class LoginController implements Initializable {

    @FXML
    private Label titleLabel;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordInput passwordField;
    //@FXML
    //private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginBtn;
    @FXML
    private Button signUpBtn;
    @FXML
    private Button backBtn;

    private Role role;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        role = Session.getRole();
        titleLabel.setText(role.label() + " Login");

        if (role == Role.ADMIN) {                 // Admin has no registration
            signUpBtn.setVisible(false);
            signUpBtn.setManaged(false);
        }
        Animations.hoverGrow(loginBtn, 1.10);
        usernameField.requestFocus();
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter your username and password.");
            return;
        }
        if ((role == Role.PATIENT || role == Role.DOCTOR)
        && !username.equals(username.toLowerCase(java.util.Locale.ROOT))) {

    showError("Username can only contain lowercase letters. "
            + "Please enter your username in lowercase.");
    return;
}

        try {
            AuthService.LoginResult result = AuthService.login(role, username, password);
            Session.logIn(role, result.id(), result.displayName());
            //SceneNavigator.showPortal("portal-placeholder");   // real dashboards come in Parts C, D, E
            SceneNavigator.showPortal(switch (role) {
                case ADMIN -> "admin-shell";
                case PATIENT -> "patient-shell";
                case DOCTOR -> "doctor-shell";
            });
        } catch (AuthException e) {
            showError(e.getMessage());
            passwordField.clear();
            Animations.shake(passwordField);
        }
    }

    @FXML
    private void goSignUp() {
        SceneNavigator.showAuth("signup");
    }

    @FXML
    private void goBack() {
        SceneNavigator.showAuth(role == Role.ADMIN ? "role-select" : "auth-choice");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
