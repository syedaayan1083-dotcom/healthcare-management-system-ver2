package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import models.Role;
import utils.Animations;
import utils.SceneNavigator;
import utils.Session;

// Start page: Proceed as Admin / Patient / Doctor
public class RoleSelectController implements Initializable {

    @FXML
    private Button adminBtn;
    @FXML
    private Button patientBtn;
    @FXML
    private Button doctorBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.hoverGrow(adminBtn, 1.10);
        Animations.hoverGrow(patientBtn, 1.10);
        Animations.hoverGrow(doctorBtn, 1.10);
        Animations.slideUp(adminBtn, 0.2);
        Animations.slideUp(patientBtn, 0.4);
        Animations.slideUp(doctorBtn, 0.6);
    }

    @FXML
    private void proceedAdmin() {
        Session.setRole(Role.ADMIN);
        SceneNavigator.showAuth("login");        // Admin has no sign-up
    }

    @FXML
    private void proceedPatient() {
        Session.setRole(Role.PATIENT);
        SceneNavigator.showAuth("auth-choice");
    }

    @FXML
    private void proceedDoctor() {
        Session.setRole(Role.DOCTOR);
        SceneNavigator.showAuth("auth-choice");
    }
}
