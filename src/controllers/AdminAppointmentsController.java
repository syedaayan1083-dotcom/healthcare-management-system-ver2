package controllers;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.Appointment;
import models.Choice;
import services.AppointmentService;
import services.DataException;
import services.PeopleService;
import utils.Animations;
import utils.Cols;
import utils.Dialogs;
import utils.LiveTable;

// Admin > Appointments. A patient's booking shows up here by itself.
public class AdminAppointmentsController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private ComboBox<Choice> patientBox;
    @FXML
    private ComboBox<Choice> doctorBox;
    @FXML
    private DatePicker datePicker;
    @FXML
    private ComboBox<String> hourBox;
    @FXML
    private ComboBox<String> minuteBox;
    @FXML
    private ComboBox<String> typeBox;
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
    private Button clearBtn;
    @FXML
    private TableView<Appointment> table;
    @FXML
    private TableColumn<Appointment, Number> idCol;
    @FXML
    private TableColumn<Appointment, String> patientCol;
    @FXML
    private TableColumn<Appointment, String> doctorCol;
    @FXML
    private TableColumn<Appointment, String> dateCol;
    @FXML
    private TableColumn<Appointment, String> timeCol;
    @FXML
    private TableColumn<Appointment, String> typeCol;
    @FXML
    private TableColumn<Appointment, String> statusCol;

    private LiveTable<Appointment> live;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.slideUp(formCard, 0.2);
        Animations.slideUp(tableCard, 0.4);
        for (Button b : new Button[] {addBtn, updateBtn, deleteBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        for (int h = 0; h < 24; h++) {
            hourBox.getItems().add(String.format("%02d", h));
        }
        for (int m = 0; m < 60; m += 5) {
            minuteBox.getItems().add(String.format("%02d", m));
        }
        typeBox.getItems().addAll(AppointmentService.TYPES);
        statusBox.getItems().addAll(AppointmentService.STATUSES);

        // The dropdown lists are re-read every time they are opened,
        // so a patient who just signed up is already in them.
        reload(patientBox, PeopleService::patientChoices);
        reload(doctorBox, PeopleService::doctorChoices);
        patientBox.setOnShowing(e -> reload(patientBox, PeopleService::patientChoices));
        doctorBox.setOnShowing(e -> reload(doctorBox, PeopleService::doctorChoices));

        Cols.number(idCol, a -> a.id());
        Cols.text(patientCol, a -> a.patientName());
        Cols.text(doctorCol, a -> a.doctorName());
        Cols.text(dateCol, a -> a.date().toString());
        Cols.text(timeCol, a -> a.time().toString());
        Cols.text(typeCol, a -> a.type());
        Cols.status(statusCol, a -> a.status());

        live = new LiveTable<>(table, searchField, a -> a.patientName() + " " + a.doctorName(),
                a -> a.id(), AppointmentService::listAll);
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

    private void select(ComboBox<Choice> box, int id) {
        for (Choice c : box.getItems()) {
            if (c.id() == id) {
                box.setValue(c);
                return;
            }
        }
        box.setValue(null);
    }

    private void populate(Appointment a) {
        reload(patientBox, PeopleService::patientChoices);
        reload(doctorBox, PeopleService::doctorChoices);
        select(patientBox, a.patientId());
        select(doctorBox, a.doctorId());
        datePicker.setValue(a.date());
        hourBox.setValue(String.format("%02d", a.time().getHour()));
        minuteBox.setValue(String.format("%02d", a.time().getMinute()));
        typeBox.setValue(a.type());
        statusBox.setValue(a.status());
    }

    private boolean formComplete() {
        if (patientBox.getValue() == null || doctorBox.getValue() == null || datePicker.getValue() == null
                || hourBox.getValue() == null || minuteBox.getValue() == null
                || typeBox.getValue() == null || statusBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please fill all fields.");
            return false;
        }
        return true;
    }

    private LocalTime chosenTime() {
        return LocalTime.of(Integer.parseInt(hourBox.getValue()), Integer.parseInt(minuteBox.getValue()));
    }

    @FXML
    private void addAppointment() {
        if (!formComplete()) return;
        LocalDate date = datePicker.getValue();
        try {
            AppointmentService.add(patientBox.getValue().id(), doctorBox.getValue().id(),
                    date, chosenTime(), typeBox.getValue(), statusBox.getValue());
            clearFields();
            live.refreshNow();
            Dialogs.info("Success", "Appointment added successfully.");
        } catch (DataException e) {
            Dialogs.error("Cannot save", e.getMessage());
        }
    }

    @FXML
    private void updateAppointment() {
        Appointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an appointment to update.");
            return;
        }
        if (!formComplete()) return;
        try {
            AppointmentService.update(sel.id(), patientBox.getValue().id(), doctorBox.getValue().id(),
                    datePicker.getValue(), chosenTime(), typeBox.getValue(), statusBox.getValue());
            clearFields();
            live.refreshNow();
            Dialogs.info("Updated", "Appointment updated successfully.");
        } catch (DataException e) {
            Dialogs.error("Cannot save", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void deleteAppointment() {
        Appointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an appointment to delete.");
            return;
        }
        if (!Dialogs.confirm("Delete appointment", "Delete this appointment of " + sel.patientName() + "?")) {
            return;
        }
        try {
            AppointmentService.delete(sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Deleted", "Appointment deleted successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
        }
    }

    @FXML
    private void clearFields() {
        patientBox.setValue(null);
        doctorBox.setValue(null);
        datePicker.setValue(null);
        hourBox.setValue(null);
        minuteBox.setValue(null);
        typeBox.setValue(null);
        statusBox.setValue(null);
        live.clearSelection();
    }
}
