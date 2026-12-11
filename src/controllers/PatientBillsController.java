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
import models.MyBill;
import models.ServiceItem;
import services.BillingService;
import services.DataException;
import services.PatientBillService;
import services.PatientService;
import utils.Animations;
import utils.ChoiceBoxes;
import utils.Cols;
import utils.Dialogs;
import utils.Fmt;
import utils.LiveTable;
import utils.Session;

// Patient > My Bills. A bill created here shows up in the Admin's Billing window within 3 seconds.
// When the patient pays, it becomes a PAID bill: it counts as the doctor's earnings and as revenue.
public class PatientBillsController implements Initializable {

    @FXML
    private Pane unpaidCard;
    @FXML
    private Pane paidCard;
    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private Label unpaidLabel;
    @FXML
    private Label paidLabel;
    @FXML
    private ComboBox<Choice> doctorBox;
    @FXML
    private ComboBox<ServiceItem> serviceBox;
    @FXML
    private TextField amountField;
    @FXML
    private TextField searchField;
    @FXML
    private Button createBtn;
    @FXML
    private Button payBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private TableView<MyBill> table;
    @FXML
    private TableColumn<MyBill, Number> idCol;
    @FXML
    private TableColumn<MyBill, String> doctorCol;
    @FXML
    private TableColumn<MyBill, String> serviceCol;
    @FXML
    private TableColumn<MyBill, Number> amountCol;
    @FXML
    private TableColumn<MyBill, String> statusCol;
    @FXML
    private TableColumn<MyBill, String> createdCol;
    @FXML
    private TableColumn<MyBill, String> paidOnCol;

    private LiveTable<MyBill> live;
    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();
        Animations.slideUp(unpaidCard, 0.1);
        Animations.slideUp(paidCard, 0.2);
        Animations.slideUp(formCard, 0.3);
        Animations.slideUp(tableCard, 0.45);
        Animations.hoverGrow(unpaidCard, 1.03);
        Animations.hoverGrow(paidCard, 1.03);
        for (Button b : new Button[] {createBtn, payBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        ChoiceBoxes.reload(doctorBox, PatientService::doctorChoices);
        doctorBox.setOnShowing(e -> ChoiceBoxes.reload(doctorBox, PatientService::doctorChoices));
        try {
            serviceBox.getItems().setAll(BillingService.listServices());
        } catch (DataException e) {
            Dialogs.error("Services", e.getMessage());
        }

        // Choosing a service shows its price automatically (the patient cannot type a price).
        serviceBox.valueProperty().addListener((obs, oldValue, service) ->
                amountField.setText(service == null ? "" : Fmt.plain(service.price())));

        Cols.number(idCol, b -> b.id());
        Cols.text(doctorCol, b -> b.doctorName());
        Cols.text(serviceCol, b -> b.service());
        Cols.money(amountCol, b -> b.amount());
        Cols.status(statusCol, b -> b.status());
        Cols.text(createdCol, b -> b.created().toString());
        Cols.text(paidOnCol, b -> b.paidOn() == null ? "-" : b.paidOn().toString());

        live = new LiveTable<>(table, searchField,
                b -> b.doctorName() + " " + b.service() + " " + b.status(),
                b -> b.id(), () -> PatientBillService.list(me));
        live.onData(this::showTotals);
        live.start();
    }

    private void showTotals(List<MyBill> bills) {
        double unpaid = 0;
        double paid = 0;
        for (MyBill b : bills) {
            if ("Paid".equals(b.status())) {
                paid += b.amount();
            } else {
                unpaid += b.amount();
            }
        }
        unpaidLabel.setText(Fmt.money(unpaid));
        paidLabel.setText(Fmt.money(paid));
    }

    @FXML
    private void createBill() {
        if (doctorBox.getValue() == null || serviceBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please choose a doctor and a service.");
            return;
        }
        try {
            PatientBillService.create(me, doctorBox.getValue().id(), serviceBox.getValue().id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Bill created", "Your bill was created as UNPAID. Select it in the table and press Pay when you are ready.");
        } catch (DataException e) {
            Dialogs.error("Cannot create bill", e.getMessage());
        }
    }

    @FXML
    private void payBill() {
        MyBill sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an unpaid bill in the table.");
            return;
        }
        if ("Paid".equals(sel.status())) {
            Dialogs.info("Already paid", "This bill is already paid.");
            return;
        }
        if (!Dialogs.confirm("Pay bill",
                "Pay " + Fmt.money(sel.amount()) + " to " + sel.doctorName() + " for \"" + sel.service()
                        + "\"?\n\n(Payment is simulated - no real money is charged.)")) {
            return;
        }
        try {
            PatientBillService.pay(me, sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Payment successful", "Thank you! Your bill is now PAID.");
        } catch (DataException e) {
            Dialogs.error("Cannot pay", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearFields() {
        doctorBox.setValue(null);
        serviceBox.setValue(null);
        amountField.clear();
        live.clearSelection();
    }
}
