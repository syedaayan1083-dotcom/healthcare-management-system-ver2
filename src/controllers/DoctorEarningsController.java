package controllers;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.Choice;
import models.MyEarning;
import models.ServiceItem;
import services.BillingService;
import services.DataException;
import services.DoctorEarningService;
import services.DoctorService;
import utils.Animations;
import utils.ChoiceBoxes;
import utils.Cols;
import utils.Dialogs;
import utils.Fmt;
import utils.LiveTable;
import utils.Session;

// Doctor > My Earnings: every bill that pays me, with the service title (Surgery, Consultation...),
// the total earned (PAID bills only) and the pending amount (UNPAID bills).
// When a patient pays, the row turns Paid here by itself within 3 seconds.
public class DoctorEarningsController implements Initializable {

    @FXML
    private Pane earnedCard;
    @FXML
    private Pane pendingCard;
    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private Label earnedLabel;
    @FXML
    private Label pendingLabel;
    @FXML
    private ComboBox<Choice> patientBox;
    @FXML
    private ComboBox<ServiceItem> serviceBox;
    @FXML
    private TextField amountField;
    @FXML
    private TextField searchField;
    @FXML
    private Button createBtn;
    @FXML
    private Button deleteBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private TableView<MyEarning> table;
    @FXML
    private TableColumn<MyEarning, Number> idCol;
    @FXML
    private TableColumn<MyEarning, String> serviceCol;
    @FXML
    private TableColumn<MyEarning, String> patientCol;
    @FXML
    private TableColumn<MyEarning, Number> amountCol;
    @FXML
    private TableColumn<MyEarning, String> statusCol;
    @FXML
    private TableColumn<MyEarning, String> createdCol;
    @FXML
    private TableColumn<MyEarning, String> paidOnCol;

    private LiveTable<MyEarning> live;
    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();
        Animations.slideUp(earnedCard, 0.1);
        Animations.slideUp(pendingCard, 0.2);
        Animations.slideUp(formCard, 0.3);
        Animations.slideUp(tableCard, 0.45);
        Animations.hoverGrow(earnedCard, 1.03);
        Animations.hoverGrow(pendingCard, 1.03);
        for (Button b : new Button[] {createBtn, deleteBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        ChoiceBoxes.reload(patientBox, () -> DoctorService.myPatientChoices(me));
        patientBox.setOnShowing(e -> ChoiceBoxes.reload(patientBox, () -> DoctorService.myPatientChoices(me)));
        try {
            serviceBox.getItems().setAll(BillingService.listServices());
        } catch (DataException e) {
            Dialogs.error("Services", e.getMessage());
        }

        // Choosing a service shows its price automatically (the price list decides, not the doctor).
        serviceBox.valueProperty().addListener((obs, oldValue, service) ->
                amountField.setText(service == null ? "" : Fmt.plain(service.price())));

        Cols.number(idCol, b -> b.id());
        Cols.text(serviceCol, b -> b.service());
        Cols.text(patientCol, b -> b.patientName());
        Cols.money(amountCol, b -> b.amount());
        Cols.status(statusCol, b -> b.status());
        Cols.text(createdCol, b -> b.created().toString());
        Cols.text(paidOnCol, b -> b.paidOn() == null ? "-" : b.paidOn().toString());

        live = new LiveTable<>(table, searchField,
                b -> b.patientName() + " " + b.service() + " " + b.status(),
                b -> b.id(), () -> DoctorEarningService.list(me));
        live.onData(this::showTotals);
        live.start();
    }

    private void showTotals(List<MyEarning> bills) {
        double earned = 0;
        double pending = 0;
        for (MyEarning b : bills) {
            if ("Paid".equals(b.status())) {
                earned += b.amount();
            } else {
                pending += b.amount();
            }
        }
        earnedLabel.setText(Fmt.money(earned));
        pendingLabel.setText(Fmt.money(pending));
    }

    @FXML
    private void createBill() {
        if (patientBox.getValue() == null || serviceBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please choose a patient and a service.");
            return;
        }
        try {
            DoctorEarningService.createBill(me, patientBox.getValue().id(), serviceBox.getValue().id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Bill created", "The bill was created as UNPAID. It becomes your earning when the patient pays it.");
        } catch (DataException e) {
            Dialogs.error("Cannot create bill", e.getMessage());
        }
    }

    @FXML
    private void deleteBill() {
        MyEarning sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an unpaid bill in the table.");
            return;
        }
        if (!"Unpaid".equals(sel.status())) {
            Dialogs.warn("Cannot cancel", "Only an UNPAID bill can be cancelled.");
            return;
        }
        if (!Dialogs.confirm("Cancel bill", "Cancel the unpaid bill #" + sel.id() + " (" + sel.service()
                + ", " + Fmt.money(sel.amount()) + ") of " + sel.patientName() + "?")) {
            return;
        }
        try {
            DoctorEarningService.deleteUnpaid(me, sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Cancelled", "The unpaid bill was removed.");
        } catch (DataException e) {
            Dialogs.error("Cannot cancel", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearFields() {
        patientBox.setValue(null);
        serviceBox.setValue(null);
        amountField.clear();
        live.clearSelection();
    }
}
