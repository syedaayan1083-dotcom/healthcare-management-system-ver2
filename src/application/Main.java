package application;

import database.AdminSeeder;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import utils.SceneNavigator;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("MediCare+ | Healthcare Management System");
        SceneNavigator.init(stage);
        try {
            AdminSeeder.seedIfEmpty();             // creates the admin account on the first run
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database problem");
            alert.setHeaderText(null);
            alert.setContentText("Could not reach the database:\n" + e.getMessage());
            alert.showAndWait();
        }
        SceneNavigator.showAuth("role-select");
        stage.show();
        stage.centerOnScreen();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
