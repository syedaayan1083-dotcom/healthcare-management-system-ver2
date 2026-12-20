package controllers;
import javafx.geometry.Rectangle2D;
import utils.AvatarCropDialog;
import java.io.File;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import models.PatientProfile;
import models.PatientStats;
import services.DataException;
import services.PatientService;
import utils.Animations;
import utils.Avatars;
import utils.Dialogs;
import utils.Fmt;
import reports.PatientReport;
import utils.ImageUtil;
import utils.ReportExport;
import utils.Session;
import utils.SessionWatch;
import utils.ShellNav;

// Patient > My Profile: edit my details, upload / remove my photo, delete my account.
// The Admin sees the changed core fields (name, age, gender, disease, contact) within 3 seconds.
public class PatientProfileController implements Initializable {

    private static final String NOT_SET = "Not specified";

    @FXML
    private Pane photoCard;
    @FXML
    private Pane formCard;
    @FXML
    private Pane dangerCard;
    @FXML
    private StackPane avatarHolder;
    @FXML
    private Label nameLabel;
    @FXML
    private Label usernameLabel;
    @FXML
    private Button uploadBtn;
    @FXML
    private Button removeBtn;
    @FXML
    private Button saveBtn;
    @FXML
    private Button resetBtn;
    @FXML
    private Button reportBtn;
    @FXML
    private Button deleteAccountBtn;
    @FXML
    private TextField nameField;
    @FXML
    private TextField ageField;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField contactField;
    @FXML
    private ComboBox<String> bloodBox;
    @FXML
    private TextField diseaseField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField addressField;
    @FXML
    private TextArea notesArea;

    private int me;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        me = Session.getUserId();
        Animations.slideUp(photoCard, 0.2);
        Animations.slideUp(formCard, 0.35);
        Animations.slideUp(dangerCard, 0.5);
        for (Button b : new Button[] {uploadBtn, removeBtn, saveBtn, resetBtn, reportBtn, deleteAccountBtn}) {
            Animations.hoverGrow(b, 1.10);
        }

        genderBox.getItems().addAll("Male", "Female", "Other");
        bloodBox.getItems().add(NOT_SET);
        bloodBox.getItems().addAll(PatientService.BLOOD_GROUPS);

        loadProfile();
        loadPhoto();
    }

    // ---------- loading ----------
    private void loadProfile() {
        try {
            PatientProfile p = PatientService.getProfile(me);
            nameLabel.setText(p.name());
            usernameLabel.setText("@" + p.username());
            nameField.setText(p.name());
            ageField.setText(String.valueOf(p.age()));
            genderBox.setValue(p.gender());
            contactField.setText(p.contact());
            bloodBox.setValue(p.bloodGroup() == null ? NOT_SET : p.bloodGroup());
            diseaseField.setText(p.disease());
            emailField.setText(p.email());
            addressField.setText(p.address());
            notesArea.setText(p.medicalNotes());
        } catch (DataException e) {
            Dialogs.error("My Profile", e.getMessage());
        }
    }

    private void loadPhoto() {
        try {
            Avatars.show(avatarHolder, PatientService.loadPhoto(me), 170);
        } catch (DataException e) {
            Avatars.show(avatarHolder, null, 170);
        }
    }

    @FXML
    private void resetForm() {
        loadProfile();
    }

    // ---------- save details ----------
    @FXML
    private void saveProfile() {
        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String gender = genderBox.getValue();
        String contact = contactField.getText().trim();
        String disease = diseaseField.getText().trim();
        String email = emailField.getText().trim();
        String address = addressField.getText().trim();
        String blood = bloodBox.getValue();
        String notes = notesArea.getText().trim();

        if (name.isEmpty() || ageText.isEmpty() || gender == null || contact.isEmpty()) {
            Dialogs.warn("Validation Error", "Name, age, gender and contact are required.");
            return;
        }
        if (name.length() > 100) {
            Dialogs.error("Too long", "Name is too long (maximum 100 characters).");
            return;
        }
        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Dialogs.error("Invalid Age", "Age must be a whole number.");
            return;
        }
        if (age < 1 || age > 130) {
            Dialogs.error("Invalid Age", "Age must be between 1 and 130.");
            return;
        }
        if (!contact.matches("[0-9]{11}")) {
            Dialogs.error("Invalid Contact", "Contact number must contain exactly 11 digits.");
            return;
        }
        if (disease.length() > 150) {
            Dialogs.error("Too long", "Disease / condition is too long (maximum 150 characters).");
            return;
        }
        if (!email.isEmpty() && (email.length() > 100
                || !email.matches("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}"))) {
            Dialogs.error("Invalid Email", "Please enter a valid email address (maximum 100 characters).");
            return;
        }
        if (address.length() > 300) {
            Dialogs.error("Too long", "Address is too long (maximum 300 characters).");
            return;
        }
        if (notes.length() > 1000) {
            Dialogs.error("Too long", "Medical notes are too long (maximum 1000 characters).");
            return;
        }
        if (disease.isEmpty()) {
            disease = NOT_SET;                       // same default as sign-up, keeps the Admin table filled
        }

        try {
            PatientService.updateProfile(me, name, age, gender, disease, contact, email, address,
                    NOT_SET.equals(blood) ? null : blood, notes);
            Session.setDisplayName(name);
            loadProfile();
            Dialogs.info("Saved", "Your details were saved.");
        } catch (DataException e) {
            Dialogs.error("Cannot save", e.getMessage());
        }
    }

    // ---------- PDF report ----------
    @FXML
    private void downloadReport() {
        ReportExport.save(reportBtn, "MediCare_Patient_Report", () -> PatientReport.build(me));
    }

    // ---------- photo ----------
    
    
@FXML
private void uploadPhoto() {
    FileChooser chooser = new FileChooser();

    chooser.setTitle("Choose your profile picture");

    chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(
                    "Pictures (JPG, PNG, GIF, BMP)",
                    "*.jpg", "*.jpeg", "*.png", "*.gif", "*.bmp"
            )
    );

    chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("All files", "*.*")
    );

    File file = chooser.showOpenDialog(
            avatarHolder.getScene().getWindow()
    );

    if (file == null) {
        return;
    }

    try {
        // Validate file size, format and image dimensions before
        // opening the cropping dialog.
        ImageUtil.prepareAvatar(file.toPath());

        // Open interactive cropping dialog.
        Optional<Rectangle2D> crop =
                AvatarCropDialog.showAndWait(
                        avatarHolder.getScene().getWindow(),
                        file.toPath()
                );

        // User cancelled cropping.
        if (crop.isEmpty()) {
            return;
        }

        Rectangle2D area = crop.get();

        // Generate the final 400 x 400 PNG using selected coordinates.
        byte[] png = ImageUtil.prepareAvatar(
                file.toPath(),
                area.getMinX(),
                area.getMinY(),
                area.getWidth(),
                area.getHeight()
        );

        // Save the cropped image to PostgreSQL.
        PatientService.savePhoto(me, png);

        // Refresh the displayed profile picture.
        Avatars.show(avatarHolder, png, 170);
        Animations.popIn(avatarHolder);

        Dialogs.info(
                "Photo saved",
                "Your cropped profile picture was saved successfully."
        );

    } catch (DataException e) {
        Dialogs.error("Photo", e.getMessage());
    }
}


    @FXML
    private void removePhoto() {
        if (!Dialogs.confirm("Remove photo", "Remove your photo?")) {
            return;
        }
        try {
            PatientService.removePhoto(me);
            Avatars.show(avatarHolder, null, 170);
            Animations.popIn(avatarHolder);
        } catch (DataException e) {
            Dialogs.error("Photo", e.getMessage());
        }
    }

    // ---------- delete account ----------
    @FXML
    private void deleteAccount() {
        String unpaidInfo = "";
        try {
            PatientStats s = PatientService.stats(me);
            if (s.unpaid() > 0) {
                unpaidInfo = "\n\nYou still have " + s.unpaid() + " unpaid bill(s) worth "
                        + Fmt.money(s.unpaidAmount()) + ". They will NOT be deleted.";
            }
        } catch (DataException e) {
            // not critical: the warning is just shorter
        }
        if (!Dialogs.confirm("Delete my account",
                "Delete your account for good?\n\nYour profile, photo and all your appointments "
                        + "will be erased." + unpaidInfo + "\n\nThis cannot be undone.")) {
            return;
        }
        Optional<String> password = Dialogs.askPassword("Confirm with your password",
                "To confirm, please type your password.");
        if (password.isEmpty()) {
            return;
        }

        SessionWatch.pause();                        // we are not "surprised" by our own deletion
        try {
            PatientService.deleteOwnAccount(me, password.get());
        } catch (DataException e) {
            SessionWatch.resume();
            Dialogs.error("Account not deleted", e.getMessage());
            return;
        }
        Dialogs.info("Account deleted", "Your account was deleted. Goodbye!");
        ShellNav.leave();
    }
}
