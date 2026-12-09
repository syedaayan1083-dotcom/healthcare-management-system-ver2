package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import utils.Animations;
import utils.SceneNavigator;
import utils.Session;

// Patient / Doctor: Login or Sign Up
public class AuthChoiceController implements Initializable {

    @FXML
    private Label titleLabel;
    @FXML
    private Button loginBtn;
    @FXML
    private Button signUpBtn;
    @FXML
    private Button backBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        titleLabel.setText(Session.getRole().label() + " Portal");
        Animations.hoverGrow(loginBtn, 1.10);
        Animations.hoverGrow(signUpBtn, 1.10);
        Animations.slideUp(loginBtn, 0.2);
        Animations.slideUp(signUpBtn, 0.4);
    }

    @FXML
    private void goLogin() {
        SceneNavigator.showAuth("login");
    }

    @FXML
    private void goSignUp() {
        SceneNavigator.showAuth("signup");
    }

    @FXML
    private void goBack() {
        SceneNavigator.showAuth("role-select");
    }
}
