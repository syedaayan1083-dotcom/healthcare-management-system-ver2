package controllers;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import utils.Animations;
import utils.SceneNavigator;
import utils.Session;

// TEMPORARY screen: proves login works. Parts C, D and E replace it with the real dashboards.
public class PortalPlaceholderController implements Initializable {

    @FXML
    private AnchorPane portalPane;
    @FXML
    private Pane card;
    @FXML
    private Label welcomeLabel;
    @FXML
    private Label roleLabel;
    @FXML
    private Label infoLabel;
    @FXML
    private Button logoutBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.fadeIn(portalPane, 0.8);
        Animations.slideUp(card, 0.4);
        Animations.hoverGrow(logoutBtn, 1.15);

        String part = switch (Session.getRole()) {
            case ADMIN -> "C";
            case PATIENT -> "D";
            case DOCTOR -> "E";
        };
        welcomeLabel.setText("Welcome, " + Session.getDisplayName() + "!");
        roleLabel.setText("Logged in as: " + Session.getRole().label()
                + "   (database id " + Session.getUserId() + ")");
        infoLabel.setText("This is a temporary screen. Your real dashboard arrives in Part " + part + ".");
    }

    @FXML
    private void handleLogout() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout");
        alert.setHeaderText(null);
        alert.setContentText("Are you sure you want to logout?");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Session.clear();
            SceneNavigator.showAuth("role-select");
        }
    }
}
