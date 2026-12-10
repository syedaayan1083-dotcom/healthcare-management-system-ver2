package controllers;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.DoctorEarning;
import services.StatsService;
import utils.Animations;
import utils.Cols;
import utils.Fmt;
import utils.LiveTable;

// Admin > Doctor Earnings (the NEW window): each doctor with paid bills and total earnings.
public class AdminEarningsController implements Initializable {

    @FXML
    private Pane earnedCard;
    @FXML
    private Pane pendingCard;
    @FXML
    private Pane tableCard;
    @FXML
    private Label earnedLabel;
    @FXML
    private Label pendingLabel;
    @FXML
    private TextField searchField;
    @FXML
    private TableView<DoctorEarning> table;
    @FXML
    private TableColumn<DoctorEarning, Number> idCol;
    @FXML
    private TableColumn<DoctorEarning, String> nameCol;
    @FXML
    private TableColumn<DoctorEarning, String> specCol;
    @FXML
    private TableColumn<DoctorEarning, Number> paidCol;
    @FXML
    private TableColumn<DoctorEarning, Number> earnedCol;
    @FXML
    private TableColumn<DoctorEarning, Number> pendingCol;

    private LiveTable<DoctorEarning> live;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.slideUp(earnedCard, 0.2);
        Animations.slideUp(pendingCard, 0.3);
        Animations.slideUp(tableCard, 0.5);
        Animations.hoverGrow(earnedCard, 1.03);
        Animations.hoverGrow(pendingCard, 1.03);

        Cols.number(idCol, e -> e.doctorId());
        Cols.text(nameCol, e -> e.name());
        Cols.text(specCol, e -> e.specialization());
        Cols.number(paidCol, e -> e.paidBills());
        Cols.money(earnedCol, e -> e.earned());
        Cols.money(pendingCol, e -> e.pending());

        live = new LiveTable<>(table, searchField, e -> e.name(), e -> e.doctorId(), StatsService::earnings);
        live.onData(this::showTotals);
        live.start();
    }

    private void showTotals(List<DoctorEarning> list) {
        double earned = 0;
        double pending = 0;
        for (DoctorEarning e : list) {
            earned += e.earned();
            pending += e.pending();
        }
        earnedLabel.setText(Fmt.money(earned));
        pendingLabel.setText(Fmt.money(pending));
    }
}
