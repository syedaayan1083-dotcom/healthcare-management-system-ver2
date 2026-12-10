package controllers;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import models.Patient;
import services.AccountService;
import services.DataException;
import services.PeopleService;
import utils.Animations;
import utils.Cols;
import utils.Dialogs;
import utils.LiveTable;

// Admin > Patients. Portal sign-ups appear here by themselves (live refresh).
public class AdminPatientsController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private TextField nameField;
    @FXML
    private TextField ageField;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField diseaseField;
    @FXML
    private TextField contactField;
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
    private TableView<Patient> table;
    @FXML
    private TableColumn<Patient, Number> idCol;
    @FXML
    private TableColumn<Patient, String> nameCol;
    @FXML
    private TableColumn<Patient, Number> ageCol;
    @FXML
    private TableColumn<Patient, String> genderCol;
    @FXML
    private TableColumn<Patient, String> diseaseCol;
    @FXML
    private TableColumn<Patient, String> contactCol;
    @FXML
    private TableColumn<Patient, String> accountCol;

    private LiveTable<Patient> live;

    private record Form(String name, int age, String gender, String disease, String contact) {}

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        Animations.slideUp(formCard, 0.2);
        Animations.slideUp(tableCard, 0.4);
        for (Button b : new Button[] {addBtn, updateBtn, deleteBtn, clearBtn}) {
            Animations.hoverGrow(b, 1.10);
        }
        genderBox.getItems().addAll("Male", "Female", "Other");

        Cols.number(idCol, p -> p.id());
        Cols.text(nameCol, p -> p.name());
        Cols.number(ageCol, p -> p.age());
        Cols.text(genderCol, p -> p.gender());
        Cols.text(diseaseCol, p -> p.disease());
        Cols.text(contactCol, p -> p.contact());
        Cols.text(accountCol, p -> p.account());

        live = new LiveTable<>(table, searchField, p -> p.name(), p -> p.id(), PeopleService::listPatients);
        live.onSelect(this::populate);
        live.start();
    }

    private void populate(Patient p) {
        nameField.setText(p.name());
        ageField.setText(String.valueOf(p.age()));
        genderBox.setValue(p.gender());
        diseaseField.setText(p.disease());
        contactField.setText(p.contact());
    }

    // Returns null (after showing a message) if something is wrong.
    private Form readForm() {
        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String gender = genderBox.getValue();
        String disease = diseaseField.getText().trim();
        String contact = contactField.getText().trim();

        if (name.isEmpty() || ageText.isEmpty() || gender == null || disease.isEmpty() || contact.isEmpty()) {
            Dialogs.warn("Validation Error", "Please fill all fields.");
            return null;
        }
        if (name.length() > 100 || disease.length() > 150) {
            Dialogs.error("Too long", "Name (max 100) or disease (max 150) is too long.");
            return null;
        }
        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Dialogs.error("Invalid Age", "Age must be a whole number.");
            return null;
        }
        if (age < 1 || age > 130) {
            Dialogs.error("Invalid Age", "Age must be between 1 and 130.");
            return null;
        }
        if (!contact.matches("[0-9]{11}")) {
            Dialogs.error("Invalid Contact", "Contact number must contain exactly 11 digits.");
            return null;
        }
        return new Form(name, age, gender, disease, contact);
    }

    @FXML
    private void addPatient() {
        Form f = readForm();
        if (f == null) return;
        try {
            PeopleService.addPatient(f.name(), f.age(), f.gender(), f.disease(), f.contact());
            clearFields();
            live.refreshNow();
            Dialogs.info("Success", "Patient added successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
        }
    }

    @FXML
    private void updatePatient() {
        Patient sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a patient to update.");
            return;
        }
        Form f = readForm();
        if (f == null) return;
        try {
            PeopleService.updatePatient(sel.id(), f.name(), f.age(), f.gender(), f.disease(), f.contact());
            clearFields();
            live.refreshNow();
            Dialogs.info("Updated", "Patient updated successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void deletePatient() {
        Patient sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a patient to delete.");
            return;
        }
        if (!Dialogs.confirm("Delete patient",
                "Delete " + sel.name() + "?\n\nTheir appointments will be removed. Unpaid bills are kept; "
                        + "paid bills stay as 'Deleted Patient'.")) {
            return;
        }
        try {
            AccountService.deletePatient(sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Deleted", "Patient deleted successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearFields() {
        nameField.clear();
        ageField.clear();
        genderBox.setValue(null);
        diseaseField.clear();
        contactField.clear();
        live.clearSelection();
    }
}
