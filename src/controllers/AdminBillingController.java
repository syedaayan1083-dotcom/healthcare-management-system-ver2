package controllers;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.Billing;
import models.Choice;
import models.ServiceItem;
import services.BillingService;
import services.DataException;
import services.PeopleService;
import utils.Animations;
import utils.Cols;
import utils.Dialogs;
import utils.Fmt;
import utils.LiveTable;

// Admin > Billing. Bills created by patients/doctors show up here by themselves.
public class AdminBillingController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private ComboBox<Choice> patientBox;
    @FXML
    private ComboBox<Choice> doctorBox;
    @FXML
    private ComboBox<ServiceItem> serviceBox;
    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<String> statusBox;
    @FXML
    private TextField searchField;
    @FXML
    private Button addBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button deleteBtn;
    @FXML
    private Button paidBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private TableView<Billing> table;
    @FXML
    private TableColumn<Billing, Number> idCol;
    @FXML
    private TableColumn<Billing, String> patientCol;
    @FXML
    private TableColumn<Billing, String> doctorCol;
    @FXML
    private TableColumn<Billing, String> serviceCol;
    @FXML
    private TableColumn<Billing, Number> amountCol;
    @FXML
    private TableColumn<Billing, String> statusCol;

    private LiveTable<Billing> live;
    private boolean populating;      // true while a table row is being copied into the form

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.slideUp(formCard, 0.2);
        Animations.slideUp(tableCard, 0.4);
        for (Button b : new Button[] {addBtn, updateBtn, deleteBtn, paidBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }
        statusBox.getItems().addAll("Paid", "Unpaid");

        reload(patientBox, PeopleService::patientChoices);
        reload(doctorBox, PeopleService::doctorChoices);
        patientBox.setOnShowing(e -> reload(patientBox, PeopleService::patientChoices));
        doctorBox.setOnShowing(e -> reload(doctorBox, PeopleService::doctorChoices));
        try {
            serviceBox.getItems().setAll(BillingService.listServices());
        } catch (DataException e) {
            Dialogs.error("Services", e.getMessage());
        }

        // Choosing a service fills in the price automatically.
        serviceBox.valueProperty().addListener((obs, oldValue, service) -> {
            if (service != null && !populating) {
                amountField.setText(Fmt.plain(service.price()));
            }
        });

        Cols.number(idCol, b -> b.id());
        Cols.text(patientCol, b -> b.patientName());
        Cols.text(doctorCol, b -> b.doctorName());
        Cols.text(serviceCol, b -> b.service());
        Cols.money(amountCol, b -> b.amount());
        Cols.status(statusCol, b -> b.status());

        live = new LiveTable<>(table, searchField,
                b -> b.patientName() + " " + b.doctorName() + " " + b.service(),
                b -> b.id(), BillingService::listAll);
        live.onSelect(this::populate);
        live.start();
    }

    private void reload(ComboBox<Choice> box, Callable<List<Choice>> loader) {
        Choice selected = box.getValue();
        try {
            List<Choice> items = loader.call();
            box.getItems().setAll(items);
            if (selected != null) {
                for (Choice c : items) {
                    if (c.id() == selected.id()) {
                        box.setValue(c);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Could not load dropdown: " + e.getMessage());
        }
    }

    private void select(ComboBox<Choice> box, Integer id) {
        box.setValue(null);
        if (id == null) return;          // that person deleted their account
        for (Choice c : box.getItems()) {
            if (c.id() == id) {
                box.setValue(c);
                return;
            }
        }
    }

    private void populate(Billing b) {
        populating = true;
        try {
            reload(patientBox, PeopleService::patientChoices);
            reload(doctorBox, PeopleService::doctorChoices);
            select(patientBox, b.patientId());
            select(doctorBox, b.doctorId());
            serviceBox.setValue(null);
            for (ServiceItem s : serviceBox.getItems()) {
                if (s.name().equals(b.service())) {
                    serviceBox.setValue(s);
                    break;
                }
            }
            amountField.setText(Fmt.plain(b.amount()));
            statusBox.setValue(b.status());
        } finally {
            populating = false;
        }
    }

    // Returns the amount, or -1 after showing a message.
    private double readAmount() {
        String text = amountField.getText().trim();
        double amount;
        try {
            amount = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            Dialogs.error("Invalid Amount", "Amount must be a number.");
            return -1;
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            Dialogs.error("Invalid Amount", "Amount must be greater than zero.");
            return -1;
        }
        if (amount > 99_999_999) {
            Dialogs.error("Invalid Amount", "Amount is too large.");
            return -1;
        }
        return amount;
    }

    @FXML
    private void addBill() {
        if (patientBox.getValue() == null || doctorBox.getValue() == null
                || serviceBox.getValue() == null || amountField.getText().trim().isEmpty()
                || statusBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please fill all fields.");
            return;
        }
        double amount = readAmount();
        if (amount < 0) return;
        try {
            BillingService.add(patientBox.getValue().id(), doctorBox.getValue().id(),
                    serviceBox.getValue(), amount, statusBox.getValue());
            clearFields();
            live.refreshNow();
            Dialogs.info("Success", "Bill added successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
        }
    }

    @FXML
    private void updateBill() {
        Billing sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a bill to update.");
            return;
        }
        Choice p = patientBox.getValue();
        Choice d = doctorBox.getValue();
        // A person who deleted their account cannot be re-chosen, so that field may stay empty.
        if ((p == null && sel.patientId() != null) || (d == null && sel.doctorId() != null)
                || serviceBox.getValue() == null || amountField.getText().trim().isEmpty()
                || statusBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please fill all fields.");
            return;
        }
        double amount = readAmount();
        if (amount < 0) return;
        try {
            BillingService.update(sel.id(), p == null ? null : p.id(), d == null ? null : d.id(),
                    serviceBox.getValue(), amount, statusBox.getValue());
            clearFields();
            live.refreshNow();
            Dialogs.info("Updated", "Bill updated successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void markPaid() {
        Billing sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a bill.");
            return;
        }
        try {
            BillingService.markPaid(sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Paid", "Bill marked as paid.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void deleteBill() {
        Billing sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a bill to delete.");
            return;
        }
        String warning = "Paid".equals(sel.status())
                ? "\n\nThis bill is PAID: deleting it lowers the doctor's earnings and the revenue."
                : "";
        if (!Dialogs.confirm("Delete bill", "Delete bill #" + sel.id() + "?" + warning)) {
            return;
        }
        try {
            BillingService.delete(sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Deleted", "Bill deleted successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
        }
    }

    @FXML
    private void clearFields() {
        patientBox.setValue(null);
        doctorBox.setValue(null);
        serviceBox.setValue(null);
        amountField.clear();
        statusBox.setValue(null);
        live.clearSelection();
    }
}
