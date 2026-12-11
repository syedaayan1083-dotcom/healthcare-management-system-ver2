package utils;

import java.util.List;
import java.util.concurrent.Callable;
import javafx.scene.control.ComboBox;
import models.Choice;

// Helpers for dropdowns that hold Choice objects (id + text).
public final class ChoiceBoxes {

    private ChoiceBoxes() {}

    // Re-reads the list and keeps the current selection (matched by id).
    public static void reload(ComboBox<Choice> box, Callable<List<Choice>> loader) {
        Choice selected = box.getValue();
        try {
            List<Choice> items = loader.call();
            box.getItems().setAll(items);
            if (selected != null) {
                select(box, selected.id());
            }
        } catch (Exception e) {
            System.err.println("Could not load dropdown: " + e.getMessage());
        }
    }

    // Selects the entry with this id (or clears the box if it is not in the list).
    public static void select(ComboBox<Choice> box, Integer id) {
        box.setValue(null);
        if (id == null) return;
        for (Choice c : box.getItems()) {
            if (c.id() == id) {
                box.setValue(c);
                return;
            }
        }
    }
}
