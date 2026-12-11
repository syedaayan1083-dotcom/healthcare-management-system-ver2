package utils;

import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

// Page switching shared by the Patient and Doctor portals:
// the sidebar and the title bar stay, only the middle (holder) changes.
public final class ShellNav {

    private final StackPane holder;
    private final Label titleLabel;
    private Button activeButton;

    public ShellNav(StackPane holder, Label titleLabel) {
        this.holder = holder;
        this.titleLabel = titleLabel;
    }

    public void open(String fxml, String title, Button button) {
        LiveRefresh.stop();                          // the old screen stops refreshing
        try {
            Parent page = FXMLLoader.load(ShellNav.class.getResource("/views/" + fxml + ".fxml"));
            holder.getChildren().setAll(page);
            titleLabel.setText(title);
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

    // Asks first; returns to the start page if the person agrees.
    public void logout() {
        if (Dialogs.confirm("Logout", "Are you sure you want to logout?")) {
            leave();
        }
    }

    // Leaves the portal without asking (used after Delete Account or when the Admin removed it).
    public static void leave() {
        LiveRefresh.stop();
        SessionWatch.stop();
        Session.clear();
        SceneNavigator.showAuth("role-select");
    }
}
