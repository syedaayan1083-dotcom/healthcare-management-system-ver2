package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import models.DashboardStats;
import services.DataException;
import services.StatsService;
import utils.Animations;
import utils.Counters;
import utils.Dialogs;
import utils.Fmt;
import reports.AdminReport;
import utils.LiveRefresh;
import utils.ReportExport;

import javafx.scene.chart.NumberAxis;

// Live dashboard: numbers and charts update by themselves every 3 seconds.
public class AdminDashboardController implements Initializable {

    @FXML
    private Button reportBtn;
    @FXML
    private Pane patientsCard;
    @FXML
    private Pane doctorsCard;
    @FXML
    private Pane appointmentsCard;
    @FXML
    private Pane billsCard;
    @FXML
    private Pane revenueCard;
    @FXML
    private Pane pieCard;
    @FXML
    private Pane barCard;
    @FXML
    private Label patientsLabel;
    @FXML
    private Label doctorsLabel;
    @FXML
    private Label appointmentsLabel;
    @FXML
    private Label billsLabel;
    @FXML
    private Label revenueLabel;
    @FXML
    private PieChart billingPie;
    @FXML
    private BarChart<String, Number> appointmentBar;
    @FXML
    private NumberAxis appointmentBarYAxis;

    private DashboardStats previous;                // null until the first load
    private XYChart.Series<String, Number> series;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.hoverGrow(reportBtn, 1.10);
        Pane[] cards = {patientsCard, doctorsCard, appointmentsCard, billsCard, revenueCard};
        for (int i = 0; i < cards.length; i++) {
            Animations.slideUp(cards[i], 0.1 + i * 0.12);
            Animations.hoverGrow(cards[i], 1.05);
        }
        Animations.slideUp(pieCard, 0.8);
        Animations.slideUp(barCard, 0.95);
        Animations.hoverGrow(pieCard, 1.02);
        Animations.hoverGrow(barCard, 1.02);

        billingPie.setLegendVisible(true);
        billingPie.setAnimated(false);
        appointmentBar.setAnimated(false);

        // Configure appointment chart to display whole numbers only.
        appointmentBarYAxis.setAutoRanging(false);
        appointmentBarYAxis.setLowerBound(0);
        appointmentBarYAxis.setUpperBound(1);
        appointmentBarYAxis.setTickUnit(1);
        appointmentBarYAxis.setMinorTickVisible(false);

        billingPie.setOpacity(0);
        appointmentBar.setOpacity(0);
        fadeChart(billingPie, 1.0);
        fadeChart(appointmentBar, 1.3);

        try {
            show(StatsService.dashboard());
        } catch (DataException e) {
            Dialogs.error("Dashboard", e.getMessage());
        }
        LiveRefresh.start(StatsService::dashboard, this::show);
    }

    @FXML
    private void downloadReport() {
        ReportExport.save(reportBtn, "MediCare_Hospital_Report", AdminReport::build);
    }

    private void fadeChart(javafx.scene.Node chart, double delay) {
        FadeTransition f = new FadeTransition(Duration.seconds(1), chart);
        f.setDelay(Duration.seconds(delay));
        f.setFromValue(0);
        f.setToValue(1);
        f.play();
    }

    private void show(DashboardStats s) {
        if (s.equals(previous)) {
            return;                                  // nothing changed: leave the screen alone
        }
        boolean first = previous == null;
        showCount(patientsLabel, s.patients(), first || s.patients() != previous.patients());
        showCount(doctorsLabel, s.doctors(), first || s.doctors() != previous.doctors());
        showCount(appointmentsLabel, s.appointments(), first || s.appointments() != previous.appointments());
        showCount(billsLabel, s.bills(), first || s.bills() != previous.bills());
        if (first || s.revenue() != previous.revenue()) {
            Counters.countUp(revenueLabel, s.revenue(), Fmt::money);
        }
        updatePie(s);
        updateBar(s);
        previous = s;
    }

    private void showCount(Label label, int value, boolean changed) {
        if (changed) {
            Counters.countUp(label, value, v -> String.valueOf((int) v));
        }
    }

    private void updatePie(DashboardStats s) {
        if (billingPie.getData().isEmpty()) {
            billingPie.getData().add(new PieChart.Data("Paid", s.paid()));
            billingPie.getData().add(new PieChart.Data("Unpaid", s.unpaid()));
        } else {
            billingPie.getData().get(0).setPieValue(s.paid());
            billingPie.getData().get(1).setPieValue(s.unpaid());
        }
    }

    private void updateBar(DashboardStats s) {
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
        // Find the highest appointment count.
        int maximumAppointments = s.appointmentsByStatus().values().stream().mapToInt(Integer::intValue).max().orElse(0);
        // Adjust the Y-axis maximum.
        appointmentBarYAxis.setUpperBound(Math.max(1, maximumAppointments));
    }
}
