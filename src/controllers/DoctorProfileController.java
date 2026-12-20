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
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import models.DoctorProfile;
import models.DoctorStats;
import services.DataException;
import services.DoctorService;
import utils.Animations;
import utils.Avatars;
import utils.Dialogs;
import utils.Fmt;
import reports.DoctorReport;
import utils.ImageUtil;
import utils.ReportExport;
import utils.Session;
import utils.SessionWatch;
import utils.ShellNav;

// Doctor > My Profile: edit my details, upload / remove my photo, delete my account.
// The Admin sees the changed core fields (name, experience, gender, specialization, contact)
// within 3 seconds.
public class DoctorProfileController implements Initializable {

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
    private TextField experienceField;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField specializationField;
    @FXML
    private TextField contactField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField qualificationField;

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

        loadProfile();
        loadPhoto();
    }

    // ---------- loading ----------
    private void loadProfile() {
        try {
            DoctorProfile p = DoctorService.getProfile(me);
            nameLabel.setText(p.name());
            usernameLabel.setText("@" + p.username());
            nameField.setText(p.name());
            experienceField.setText(String.valueOf(p.experience()));
            genderBox.setValue(p.gender().isEmpty() ? null : p.gender());
            specializationField.setText(p.specialization());
            contactField.setText(p.contact());
            emailField.setText(p.email());
            qualificationField.setText(p.qualification());
        } catch (DataException e) {
            Dialogs.error("My Profile", e.getMessage());
        }
    }

    private void loadPhoto() {
        try {
            Avatars.show(avatarHolder, DoctorService.loadPhoto(me), 170);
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
        String expText = experienceField.getText().trim();
        String gender = genderBox.getValue();
        String specialization = specializationField.getText().trim();
        String contact = contactField.getText().trim();
        String email = emailField.getText().trim();
        String qualification = qualificationField.getText().trim();

        if (name.isEmpty() || expText.isEmpty() || gender == null || specialization.isEmpty()
                || contact.isEmpty()) {
            Dialogs.warn("Validation Error",
                    "Name, experience, gender, specialization and contact are required.");
            return;
        }
        if (name.length() > 100 || specialization.length() > 100) {
            Dialogs.error("Too long", "Name or specialization is too long (maximum 100 characters).");
            return;
        }
        int experience;
        try {
            experience = Integer.parseInt(expText);
        } catch (NumberFormatException e) {
            Dialogs.error("Invalid Experience", "Experience must be a whole number.");
            return;
        }
        if (experience < 0 || experience > 70) {
            Dialogs.error("Invalid Experience", "Experience must be between 0 and 70 years.");
            return;
        }
        if (!contact.matches("[0-9]{11}")) {
            Dialogs.error("Invalid Contact", "Contact number must contain exactly 11 digits.");
            return;
        }
        if (!email.isEmpty() && (email.length() > 100
                || !email.matches("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}"))) {
            Dialogs.error("Invalid Email", "Please enter a valid email address (maximum 100 characters).");
            return;
        }
        if (qualification.length() > 150) {
            Dialogs.error("Too long", "Qualification is too long (maximum 150 characters).");
            return;
        }

        try {
            DoctorService.updateProfile(me, name, experience, gender, specialization, contact,
                    email, qualification);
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
        ReportExport.save(reportBtn, "MediCare_Doctor_Report", () -> DoctorReport.build(me));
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
        // Validate the selected image.
        ImageUtil.prepareAvatar(file.toPath());

        // Open the interactive cropping dialog.
        Optional<Rectangle2D> crop =
                AvatarCropDialog.showAndWait(
                        avatarHolder.getScene().getWindow(),
                        file.toPath()
                );

        // Stop if the user cancels cropping.
        if (crop.isEmpty()) {
            return;
        }

        Rectangle2D area = crop.get();

        // Generate the final cropped 400 x 400 PNG.
        byte[] png = ImageUtil.prepareAvatar(
                file.toPath(),
                area.getMinX(),
                area.getMinY(),
                area.getWidth(),
                area.getHeight()
        );

        // Save the cropped picture to PostgreSQL.
        DoctorService.savePhoto(me, png);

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
            DoctorService.removePhoto(me);
            Avatars.show(avatarHolder, null, 170);
            Animations.popIn(avatarHolder);
        } catch (DataException e) {
            Dialogs.error("Photo", e.getMessage());
        }
    }

    // ---------- delete account ----------
    @FXML
    private void deleteAccount() {
        String info = "";
        try {
            DoctorStats s = DoctorService.stats(me);
            if (s.appointments() > 0) {
                info += "\n\nAll " + s.appointments() + " of your appointment(s) will be removed "
                        + "(" + s.upcoming() + " of them still upcoming).";
            }
            if (s.unpaidBills() > 0) {
                info += "\n\nYou have " + s.unpaidBills() + " unpaid bill(s) worth "
                        + Fmt.money(s.pending()) + ". They will NOT be deleted.";
            }
        } catch (DataException e) {
            // not critical: the warning is just shorter
        }
        if (!Dialogs.confirm("Delete my account",
                "Delete your account for good?\n\nYour profile and photo will be erased." + info
                        + "\n\nThis cannot be undone.")) {
            return;
        }
        Optional<String> password = Dialogs.askPassword("Confirm with your password",
                "To confirm, please type your password.");
        if (password.isEmpty()) {
            return;
        }

        SessionWatch.pause();                        // we are not "surprised" by our own deletion
        try {
            DoctorService.deleteOwnAccount(me, password.get());
        } catch (DataException e) {
            SessionWatch.resume();
            Dialogs.error("Account not deleted", e.getMessage());
            return;
        }
        Dialogs.info("Account deleted", "Your account was deleted. Goodbye!");
        ShellNav.leave();
    }
}
