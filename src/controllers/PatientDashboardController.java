package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import models.PatientProfile;
import models.PatientStats;
import services.DataException;
import services.PatientService;
import utils.Animations;
import utils.Avatars;
import utils.Counters;
import utils.Dialogs;
import utils.Fmt;
import utils.LiveRefresh;
import utils.Session;

// Patient > Dashboard: MY numbers, updating by themselves every 3 seconds.
// RULE (learned in Part C): every Label whose text changes while counting up has a FIXED width
// in the FXML (min = pref = max), otherwise the cards wobble.
public class PatientDashboardController implements Initializable {

    @FXML
    private Pane greetCard;
    @FXML
    private StackPane avatarHolder;
    @FXML
    private Label welcomeLabel;
    @FXML
    private Label nextLabel;
    @FXML
    private Pane appointmentsCard;
    @FXML
    private Pane billsCard;
    @FXML
    private Pane billedCard;
    @FXML
    private Pane unpaidCard;
    @FXML
    private Pane pieCard;
    @FXML
    private Pane barCard;
    @FXML
    private Label appointmentsLabel;
    @FXML
    private Label billsLabel;
    @FXML
    private Label billedLabel;
    @FXML
    private Label unpaidLabel;
    @FXML
    private PieChart billingPie;
    @FXML
    private BarChart<String, Number> appointmentBar;
    @FXML
    private NumberAxis appointmentBarYAxis;

    private PatientStats previous;                  // null until the first load
    private XYChart.Series<String, Number> series;
    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();

        Animations.slideUp(greetCard, 0.05);
        Pane[] cards = {appointmentsCard, billsCard, billedCard, unpaidCard};
        for (int i = 0; i < cards.length; i++) {
            Animations.slideUp(cards[i], 0.2 + i * 0.12);
            Animations.hoverGrow(cards[i], 1.05);
        }
        Animations.slideUp(pieCard, 0.8);
        Animations.slideUp(barCard, 0.95);
        Animations.hoverGrow(pieCard, 1.02);
        Animations.hoverGrow(barCard, 1.02);

        billingPie.setLegendVisible(true);
        billingPie.setAnimated(false);
        appointmentBar.setAnimated(false);

        // whole numbers only on the Y axis
        appointmentBarYAxis.setAutoRanging(false);
        appointmentBarYAxis.setLowerBound(0);
        appointmentBarYAxis.setUpperBound(1);
        appointmentBarYAxis.setTickUnit(1);
        appointmentBarYAxis.setMinorTickVisible(false);

        billingPie.setOpacity(0);
        appointmentBar.setOpacity(0);
        fadeChart(billingPie, 1.0);
        fadeChart(appointmentBar, 1.3);

        loadGreeting();
        try {
            show(PatientService.stats(me));
        } catch (DataException e) {
            Dialogs.error("Dashboard", e.getMessage());
        }
        LiveRefresh.start(() -> PatientService.stats(me), this::show);
    }

    private void loadGreeting() {
        welcomeLabel.setText("Welcome, " + Session.getDisplayName() + "!");
        try {
            PatientProfile profile = PatientService.getProfile(me);
            welcomeLabel.setText("Welcome, " + profile.name() + "!");
            Avatars.show(avatarHolder, PatientService.loadPhoto(me), 76);
        } catch (DataException e) {
            Avatars.show(avatarHolder, null, 76);        // the account watcher deals with a deleted account
        }
    }

    private void fadeChart(Node chart, double delay) {
        FadeTransition f = new FadeTransition(Duration.seconds(1), chart);
        f.setDelay(Duration.seconds(delay));
        f.setFromValue(0);
        f.setToValue(1);
        f.play();
    }

    private void show(PatientStats s) {
        if (s.equals(previous)) {
            return;                                  // nothing changed: leave the screen alone
        }
        boolean first = previous == null;
        if (first || s.appointments() != previous.appointments()) {
            Counters.countUp(appointmentsLabel, s.appointments(), v -> String.valueOf((int) v));
        }
        if (first || s.bills() != previous.bills()) {
            Counters.countUp(billsLabel, s.bills(), v -> String.valueOf((int) v));
        }
        if (first || s.billed() != previous.billed()) {
            Counters.countUp(billedLabel, s.billed(), Fmt::money);
        }
        if (first || s.unpaidAmount() != previous.unpaidAmount()) {
            Counters.countUp(unpaidLabel, s.unpaidAmount(), Fmt::money);
        }
        nextLabel.setText(s.nextAppointment() == null
                ? "You have no upcoming appointment. Open My Appointments to book one."
                : "Next appointment: " + s.nextAppointment());
        updatePie(s);
        updateBar(s);
        previous = s;
    }

    private void updatePie(PatientStats s) {
        if (billingPie.getData().isEmpty()) {
            billingPie.getData().add(new PieChart.Data("Paid", s.paid()));
            billingPie.getData().add(new PieChart.Data("Unpaid", s.unpaid()));
        } else {
            billingPie.getData().get(0).setPieValue(s.paid());
            billingPie.getData().get(1).setPieValue(s.unpaid());
        }
    }

    private void updateBar(PatientStats s) {
        if (series == null) {
            series = new XYChart.Series<>();
            series.setName("Appointments");
            s.appointmentsByStatus().forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
            appointmentBar.getData().add(series);
        } else {
            for (XYChart.Data<String, Number> d : series.getData()) {
                d.setYValue(s.appointmentsByStatus().getOrDefault(d.getXValue(), 0));
            }
        }
        int max = s.appointmentsByStatus().values().stream().mapToInt(Integer::intValue).max().orElse(0);
        appointmentBarYAxis.setUpperBound(Math.max(1, max));
    }
}
