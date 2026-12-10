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
import models.Doctor;
import services.AccountService;
import services.DataException;
import services.PeopleService;
import utils.Animations;
import utils.Cols;
import utils.Dialogs;
import utils.LiveTable;

// Admin > Doctors. Portal sign-ups appear here by themselves (live refresh).
public class AdminDoctorsController implements Initializable {

    @FXML
    private Pane formCard;
    @FXML
    private Pane tableCard;
    @FXML
    private TextField nameField;
    @FXML
    private TextField experienceField;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField specializationField;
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
    private TableView<Doctor> table;
    @FXML
    private TableColumn<Doctor, Number> idCol;
    @FXML
    private TableColumn<Doctor, String> nameCol;
    @FXML
    private TableColumn<Doctor, Number> experienceCol;
    @FXML
    private TableColumn<Doctor, String> genderCol;
    @FXML
    private TableColumn<Doctor, String> specializationCol;
    @FXML
    private TableColumn<Doctor, String> contactCol;
    @FXML
    private TableColumn<Doctor, String> accountCol;

    private LiveTable<Doctor> live;

    private record Form(String name, int experience, String gender, String specialization, String contact) {}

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
        Cols.number(experienceCol, p -> p.experience());
        Cols.text(genderCol, p -> p.gender());
        Cols.text(specializationCol, p -> p.specialization());
        Cols.text(contactCol, p -> p.contact());
        Cols.text(accountCol, p -> p.account());

        live = new LiveTable<>(table, searchField, p -> p.name(), p -> p.id(), PeopleService::listDoctors);
        live.onSelect(this::populate);
        live.start();
    }

    private void populate(Doctor p) {
        nameField.setText(p.name());
        experienceField.setText(String.valueOf(p.experience()));
        genderBox.setValue(p.gender());
        specializationField.setText(p.specialization());
        contactField.setText(p.contact());
    }

    // Returns null (after showing a message) if something is wrong.
    private Form readForm() {
        String name = nameField.getText().trim();
        String expText = experienceField.getText().trim();
        String gender = genderBox.getValue();
        String specialization = specializationField.getText().trim();
        String contact = contactField.getText().trim();

        if (name.isEmpty() || expText.isEmpty() || gender == null || specialization.isEmpty() || contact.isEmpty()) {
            Dialogs.warn("Validation Error", "Please fill all fields.");
            return null;
        }
        if (name.length() > 100 || specialization.length() > 100) {
            Dialogs.error("Too long", "Name or specialization (max 100) is too long.");
            return null;
        }
        int experience;
        try {
            experience = Integer.parseInt(expText);
        } catch (NumberFormatException e) {
            Dialogs.error("Invalid Experience", "Experience must be a whole number.");
            return null;
        }
        if (experience < 0 || experience > 70) {
            Dialogs.error("Invalid Experience", "Experience must be between 0 and 70 years.");
            return null;
        }
        if (!contact.matches("[0-9]{11}")) {
            Dialogs.error("Invalid Contact", "Contact number must contain exactly 11 digits.");
            return null;
        }
        return new Form(name, experience, gender, specialization, contact);
    }

    @FXML
    private void addDoctor() {
        Form f = readForm();
        if (f == null) return;
        try {
            PeopleService.addDoctor(f.name(), f.experience(), f.gender(), f.specialization(), f.contact());
            clearFields();
            live.refreshNow();
            Dialogs.info("Success", "Doctor added successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
        }
    }

    @FXML
    private void updateDoctor() {
        Doctor sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a doctor to update.");
            return;
        }
        Form f = readForm();
        if (f == null) return;
        try {
            PeopleService.updateDoctor(sel.id(), f.name(), f.experience(), f.gender(), f.specialization(), f.contact());
            clearFields();
            live.refreshNow();
            Dialogs.info("Updated", "Doctor updated successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void deleteDoctor() {
        Doctor sel = live.selected();
        if (sel == null) {
            Dialogs.warn("No Selection", "Please select a doctor to delete.");
            return;
        }
        if (!Dialogs.confirm("Delete doctor",
                "Delete " + sel.name() + "?\n\nTheir appointments will be removed. Unpaid bills are kept; "
                        + "paid bills stay as 'Deleted Doctor'.")) {
            return;
        }
        try {
            AccountService.deleteDoctor(sel.id());
            clearFields();
            live.refreshNow();
            Dialogs.info("Deleted", "Doctor deleted successfully.");
        } catch (DataException e) {
            Dialogs.error("Error", e.getMessage());
            live.refreshNow();
        }
    }

    @FXML
    private void clearFields() {
        nameField.clear();
        experienceField.clear();
        genderBox.setValue(null);
        specializationField.clear();
        contactField.clear();
        live.clearSelection();
    }
}
