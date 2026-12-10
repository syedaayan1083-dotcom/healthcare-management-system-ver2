package controllers;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import utils.Animations;
import utils.Dialogs;
import utils.LiveRefresh;
import utils.SceneNavigator;
import utils.Session;

// The Admin frame: sidebar + title bar stay, only the middle (contentHolder) changes.
public class AdminShellController implements Initializable {

    @FXML
    private AnchorPane shellPane;
    @FXML
    private StackPane contentHolder;
    @FXML
    private Label pageTitle;
    @FXML
    private Button dashboardBtn;
    @FXML
    private Button patientsBtn;
    @FXML
    private Button doctorsBtn;
    @FXML
    private Button appointmentsBtn;
    @FXML
    private Button billingBtn;
    @FXML
    private Button earningsBtn;
    @FXML
    private Button logoutBtn;

    private Button activeButton;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.fadeIn(shellPane, 0.8);
        for (Button b : new Button[] {dashboardBtn, patientsBtn, doctorsBtn,
                appointmentsBtn, billingBtn, earningsBtn, logoutBtn}) {
            Animations.hoverGrow(b, 1.08);
        }
        showDashboard();
    }

    @FXML
    private void showDashboard() { open("admin-dashboard", "Dashboard Overview", dashboardBtn); }

    @FXML
    private void showPatients() { open("admin-patients", "Patient Management", patientsBtn); }

    @FXML
    private void showDoctors() { open("admin-doctors", "Doctor Management", doctorsBtn); }

    @FXML
    private void showAppointments() { open("admin-appointments", "Appointments Management", appointmentsBtn); }

    @FXML
    private void showBilling() { open("admin-billing", "Billing Management", billingBtn); }

    @FXML
    private void showEarnings() { open("admin-earnings", "Doctor Earnings", earningsBtn); }

    private void open(String fxml, String title, Button button) {
        LiveRefresh.stop();                         // the old screen stops refreshing
        try {
            Parent page = FXMLLoader.load(getClass().getResource("/views/" + fxml + ".fxml"));
            contentHolder.getChildren().setAll(page);
            pageTitle.setText(title);
            highlight(button);
            Animations.fadeIn(page, 0.5);
        } catch (IOException e) {
            e.printStackTrace();
            Dialogs.error("Screen error", "Could not open this screen: " + e.getMessage());
        }
    }

    private void highlight(Button button) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("active");
        }
        button.getStyleClass().add("active");
        activeButton = button;
    }

    @FXML
    private void handleLogout() {
        if (Dialogs.confirm("Logout", "Are you sure you want to logout?")) {
            LiveRefresh.stop();
            Session.clear();
            SceneNavigator.showAuth("role-select");
        }
    }
}
