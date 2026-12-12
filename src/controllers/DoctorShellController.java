package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import services.DoctorService;
import utils.Animations;
import utils.Dialogs;
import utils.Session;
import utils.SessionWatch;
import utils.ShellNav;

// The Doctor frame: sidebar + title bar stay, only the middle (contentHolder) changes.
public class DoctorShellController implements Initializable {

    @FXML
    private AnchorPane shellPane;
    @FXML
    private StackPane contentHolder;
    @FXML
    private Label pageTitle;
    @FXML
    private Button dashboardBtn;
    @FXML
    private Button profileBtn;
    @FXML
    private Button appointmentsBtn;
    @FXML
    private Button earningsBtn;
    @FXML
    private Button logoutBtn;

    private ShellNav nav;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        nav = new ShellNav(contentHolder, pageTitle);
        Animations.fadeIn(shellPane, 0.8);
        for (Button b : new Button[] {dashboardBtn, profileBtn, appointmentsBtn, earningsBtn, logoutBtn}) {
            Animations.hoverGrow(b, 1.08);
        }

        // If the Admin deletes this account while it is open, leave politely (no crash).
        final int me = Session.getUserId();
        SessionWatch.start(() -> DoctorService.exists(me), this::accountRemoved);

        showDashboard();
    }

    @FXML
    private void showDashboard() { nav.open("doctor-dashboard", "My Dashboard", dashboardBtn); }

    @FXML
    private void showProfile() { nav.open("doctor-profile", "My Profile", profileBtn); }

    @FXML
    private void showAppointments() { nav.open("doctor-appointments", "My Appointments", appointmentsBtn); }

    @FXML
    private void showEarnings() { nav.open("doctor-earnings", "My Earnings", earningsBtn); }

    @FXML
    private void handleLogout() { nav.logout(); }

    private void accountRemoved() {
        Dialogs.warn("Account removed",
                "Your account no longer exists (it was removed by the administrator).\n"
                        + "You will now return to the start page.");
        ShellNav.leave();
    }
}
