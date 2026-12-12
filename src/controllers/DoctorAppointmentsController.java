package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.DoctorAppointment;
import services.DataException;
import services.DoctorAppointmentService;
import utils.Animations;
import utils.Cols;
import utils.Dialogs;
import utils.LiveTable;
import utils.Session;

// Doctor > My Appointments: see the appointments booked with me and update their status.
// New bookings (by patients or the Admin) appear here by themselves within 3 seconds.
public class DoctorAppointmentsController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private Label patientInfo;
    @FXML
    private Label whenInfo;
    @FXML
    private Label typeInfo;
    @FXML
    private Label reasonInfo;
    @FXML
    private TextField searchField;
    @FXML
    private Button completeBtn;
    @FXML
    private Button cancelBtn;
    @FXML
    private Button clearBtn;
    @FXML
    private TableView<DoctorAppointment> table;
    @FXML
    private TableColumn<DoctorAppointment, Number> idCol;
    @FXML
    private TableColumn<DoctorAppointment, String> patientCol;
    @FXML
    private TableColumn<DoctorAppointment, Number> ageCol;
    @FXML
    private TableColumn<DoctorAppointment, String> genderCol;
    @FXML
    private TableColumn<DoctorAppointment, String> dateCol;
    @FXML
    private TableColumn<DoctorAppointment, String> timeCol;
    @FXML
    private TableColumn<DoctorAppointment, String> typeCol;
    @FXML
    private TableColumn<DoctorAppointment, String> statusCol;
    @FXML
    private TableColumn<DoctorAppointment, String> reasonCol;

    private LiveTable<DoctorAppointment> live;
    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();
        Animations.slideUp(formCard, 0.2);
        Animations.slideUp(tableCard, 0.4);
        for (Button b : new Button[] {completeBtn, cancelBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        Cols.number(idCol, a -> a.id());
        Cols.text(patientCol, a -> a.patientName());
        Cols.number(ageCol, a -> a.patientAge());
        Cols.text(genderCol, a -> a.patientGender());
        Cols.text(dateCol, a -> a.date().toString());
        Cols.text(timeCol, a -> a.time().toString());
        Cols.text(typeCol, a -> a.type());
        Cols.status(statusCol, a -> a.status());
        Cols.text(reasonCol, a -> a.reason());

        live = new LiveTable<>(table, searchField,
                a -> a.patientName() + " " + a.type() + " " + a.status(),
                a -> a.id(), () -> DoctorAppointmentService.list(me));
        live.onSelect(this::showDetails);
        live.start();
    }

    private void showDetails(DoctorAppointment a) {
        patientInfo.setText(a.patientName() + " (" + a.patientAge()
                + (a.patientGender().isEmpty() ? "" : ", " + a.patientGender()) + ")");
        whenInfo.setText(a.date() + "  at  " + a.time());
        typeInfo.setText(a.type());
        reasonInfo.setText(a.reason().isEmpty() ? "-" : a.reason());
    }

    @FXML
    private void completeAppointment() {
        DoctorAppointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an appointment first.");
            return;
        }
        if (!"Pending".equals(sel.status())) {
            Dialogs.warn("Cannot complete", "Only a PENDING appointment can be completed.");
            return;
        }
        if (!Dialogs.confirm("Complete appointment",
                "Mark the " + sel.type() + " of " + sel.patientName() + " (" + sel.date() + " "
                        + sel.time() + ") as COMPLETED?")) {
            return;
        }
        try {
            DoctorAppointmentService.complete(me, sel.id());
            clearSelection();
            live.refreshNow();
            Dialogs.info("Completed", "The appointment is now marked as completed.");
        } catch (DataException e) {
            Dialogs.error("Cannot complete", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void cancelAppointment() {
        DoctorAppointment sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select an appointment first.");
            return;
        }
        if (!"Pending".equals(sel.status())) {
            Dialogs.warn("Cannot cancel", "Only a PENDING appointment can be cancelled.");
            return;
        }
        if (!Dialogs.confirm("Cancel appointment",
                "Cancel the " + sel.type() + " of " + sel.patientName() + " on " + sel.date()
                        + " at " + sel.time() + "?\n\nThe patient will see it as Cancelled.")) {
            return;
        }
        try {
            DoctorAppointmentService.cancel(me, sel.id());
            clearSelection();
            live.refreshNow();
            Dialogs.info("Cancelled", "The appointment was cancelled.");
        } catch (DataException e) {
            Dialogs.error("Cannot cancel", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearSelection() {
        patientInfo.setText("-");
        whenInfo.setText("-");
        typeInfo.setText("-");
        reasonInfo.setText("-");
        live.clearSelection();
    }
}
