package controllers;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.Choice;
import models.MyAppointment;
import services.AppointmentService;
import services.DataException;
import services.PatientAppointmentService;
import services.PatientService;
import utils.Animations;
import utils.ChoiceBoxes;
import utils.Cols;
import utils.Dialogs;
import utils.LiveTable;
import utils.Session;

// Patient > My Appointments. Whatever the patient books shows up in the Admin's Appointments
// window within 3 seconds; whatever the Admin changes shows up here by itself too.
public class PatientAppointmentsController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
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
    private TextField reasonField;
    @FXML
    private TextField searchField;
    @FXML
    private Button bookBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button cancelBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private TableView<MyAppointment> table;
    @FXML
    private TableColumn<MyAppointment, Number> idCol;
    @FXML
    private TableColumn<MyAppointment, String> doctorCol;
    @FXML
    private TableColumn<MyAppointment, String> specCol;
    @FXML
    private TableColumn<MyAppointment, String> dateCol;
    @FXML
    private TableColumn<MyAppointment, String> timeCol;
    @FXML
    private TableColumn<MyAppointment, String> typeCol;
    @FXML
    private TableColumn<MyAppointment, String> statusCol;
    @FXML
    private TableColumn<MyAppointment, String> reasonCol;

    private LiveTable<MyAppointment> live;
    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();
        Animations.slideUp(formCard, 0.2);
        Animations.slideUp(tableCard, 0.4);
        for (Button b : new Button[] {bookBtn, updateBtn, cancelBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        for (int h = 0; h < 24; h++) {
            hourBox.getItems().add(String.format("%02d", h));
        }
        for (int m = 0; m < 60; m += 5) {
            minuteBox.getItems().add(String.format("%02d", m));
        }
        typeBox.getItems().addAll(AppointmentService.TYPES);

        // Past days cannot be chosen in the calendar.
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                boolean past = !empty && date.isBefore(LocalDate.now());
                setDisable(past);
                setOpacity(past ? 0.35 : 1.0);
            }
        });

        // The doctor list is re-read whenever it is opened (new doctors may have signed up).
        ChoiceBoxes.reload(doctorBox, PatientService::doctorChoices);
        doctorBox.setOnShowing(e -> ChoiceBoxes.reload(doctorBox, PatientService::doctorChoices));

        Cols.number(idCol, a -> a.id());
        Cols.text(doctorCol, a -> a.doctorName());
        Cols.text(specCol, a -> a.specialization());
        Cols.text(dateCol, a -> a.date().toString());
        Cols.text(timeCol, a -> a.time().toString());
        Cols.text(typeCol, a -> a.type());
        Cols.status(statusCol, a -> a.status());
        Cols.text(reasonCol, a -> a.reason());

        live = new LiveTable<>(table, searchField,
                a -> a.doctorName() + " " + a.type() + " " + a.status() + " " + a.specialization(),
                a -> a.id(), () -> PatientAppointmentService.list(me));
        live.onSelect(this::populate);
        live.start();
    }

    private void populate(MyAppointment a) {
        ChoiceBoxes.reload(doctorBox, PatientService::doctorChoices);
        ChoiceBoxes.select(doctorBox, a.doctorId());
        datePicker.setValue(a.date());
        hourBox.setValue(String.format("%02d", a.time().getHour()));
        minuteBox.setValue(String.format("%02d", a.time().getMinute()));
        typeBox.setValue(a.type());
        reasonField.setText(a.reason());
    }

    private boolean formComplete() {
        if (doctorBox.getValue() == null || datePicker.getValue() == null
                || hourBox.getValue() == null || minuteBox.getValue() == null
                || typeBox.getValue() == null) {
            Dialogs.warn("Validation Error", "Please choose a doctor, date, time and type.");
            return false;
        }
        return true;
    }

    private LocalTime chosenTime() {
        return LocalTime.of(Integer.parseInt(hourBox.getValue()), Integer.parseInt(minuteBox.getValue()));
    }

    @FXML
    private void bookAppointment() {
        if (!formComplete()) return;
        try {
            PatientAppointmentService.book(me, doctorBox.getValue().id(), datePicker.getValue(),
                    chosenTime(), typeBox.getValue(), reasonField.getText());
            clearFields();
            live.refreshNow();
            Dialogs.info("Booked", "Your appointment was booked. The hospital can see it now.");
        } catch (DataException e) {
            Dialogs.error("Cannot book", e.getMessage());
        }
    }

    @FXML
    private void updateAppointment() {
        MyAppointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select one of your appointments to update.");
            return;
        }
        if (!"Pending".equals(sel.status())) {
            Dialogs.warn("Cannot change", "Only PENDING appointments can be changed.");
            return;
        }
        if (!formComplete()) return;
        try {
            PatientAppointmentService.update(me, sel.id(), doctorBox.getValue().id(),
                    datePicker.getValue(), chosenTime(), typeBox.getValue(), reasonField.getText());
            clearFields();
            live.refreshNow();
            Dialogs.info("Updated", "Your appointment was updated.");
        } catch (DataException e) {
            Dialogs.error("Cannot save", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void cancelAppointment() {
        MyAppointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select one of your appointments to cancel.");
            return;
        }
        if (!"Pending".equals(sel.status())) {
            Dialogs.warn("Cannot cancel", "Only PENDING appointments can be cancelled.");
            return;
        }
        if (!Dialogs.confirm("Cancel appointment",
                "Cancel your appointment with " + sel.doctorName() + " on " + sel.date()
                        + " at " + sel.time() + "?")) {
            return;
        }
        try {
            PatientAppointmentService.cancel(me, sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Cancelled", "Your appointment was cancelled.");
        } catch (DataException e) {
            Dialogs.error("Cannot cancel", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearFields() {
        doctorBox.setValue(null);
        datePicker.setValue(null);
        hourBox.setValue(null);
        minuteBox.setValue(null);
        typeBox.setValue(null);
        reasonField.clear();
        live.clearSelection();
    }
}
