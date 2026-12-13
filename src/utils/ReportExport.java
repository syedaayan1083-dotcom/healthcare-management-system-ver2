package utils;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import javafx.application.Platform;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import services.DataException;

// "Download Report (PDF)": asks where to save, builds the PDF, saves it safely, offers to open it.
// Used by the Patient, Doctor and Admin portals.
public final class ReportExport {

    private static File lastFolder;                 // the next Save dialog opens where the last one ended

    private ReportExport() {}

    public static void save(Node anchor, String baseName, Callable<byte[]> builder) {
        Scene scene = anchor.getScene();
        Window owner = scene == null ? null : scene.getWindow();

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report as PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF document (*.pdf)", "*.pdf"));
        chooser.setInitialFileName(baseName + "_" + LocalDate.now() + ".pdf");
        File start = lastFolder != null && lastFolder.isDirectory()
                ? lastFolder : new File(System.getProperty("user.home"));
        if (start.isDirectory()) {
            chooser.setInitialDirectory(start);
        }
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;                                  // the user pressed Cancel
        }
        if (!file.getName().toLowerCase().endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        lastFolder = file.getParentFile();

        // Build the report AFTER the location is chosen, so the data is as fresh as possible.
        byte[] pdf;
        if (scene != null) {
            scene.setCursor(Cursor.WAIT);
        }
        try {
            pdf = builder.call();
        } catch (DataException e) {
            Dialogs.error("Report", e.getMessage());
            return;
        } catch (Exception e) {
            Dialogs.error("Report", "Could not create the report: " + e.getMessage());
            return;
        } finally {
            if (scene != null) {
                scene.setCursor(Cursor.DEFAULT);
            }
        }

        try {
            writeSafely(file.toPath(), pdf);
        } catch (IOException e) {
            Dialogs.error("Cannot save the report",
                    "The file could not be saved:\n" + file
                            + "\n\nIf an old copy is open in a PDF viewer, close it. "
                            + "Otherwise choose another folder.");
            return;
        }

        if (Dialogs.confirm("Report saved", "Your report was saved:\n" + file + "\n\nOpen it now?")) {
            open(file);
        }
    }

    // Writes to a temporary file first, then moves it into place: a failure never leaves a half-written PDF.
    private static void writeSafely(Path target, byte[] data) throws IOException {
        Path folder = target.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(folder, "medicare-report-", ".tmp");
        try {
            Files.write(temp, data);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void open(File file) {
        Thread t = new Thread(() -> {
            try {
                if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    throw new IOException("not supported");
                }
                Desktop.getDesktop().open(file);
            } catch (Exception e) {
                Platform.runLater(() -> Dialogs.info("Open report",
                        "Could not open it automatically. You can find it here:\n" + file));
            }
        }, "open-report");
        t.setDaemon(true);
        t.start();
    }
}
