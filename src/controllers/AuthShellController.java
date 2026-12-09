package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import utils.Animations;

// The blue-and-white frame. The white side swaps between pages.
public class AuthShellController implements Initializable {

    @FXML
    private AnchorPane shellPane;
    @FXML
    private StackPane pageHolder;
    @FXML
    private Label crossLabel;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.fadeIn(shellPane, 1.0);
        Animations.pulse(crossLabel);
    }

    public void setPage(Node page) {
        pageHolder.getChildren().setAll(page);
    }
}
