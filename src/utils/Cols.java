package utils;

import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

// One-line helpers to fill table columns.
public final class Cols {

    private Cols() {}

    public static <T> void text(TableColumn<T, String> col, Function<T, String> f) {
        col.setCellValueFactory(cd -> new ReadOnlyStringWrapper(f.apply(cd.getValue())));
    }

    // Numbers keep sorting correctly (2 comes before 10).
    public static <T> void number(TableColumn<T, Number> col, Function<T, Number> f) {
        col.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<Number>(f.apply(cd.getValue())));
    }

    public static <T> void money(TableColumn<T, Number> col, Function<T, Number> f) {
        number(col, f);
        col.setCellFactory(c -> new TableCell<T, Number>() {
            @Override
            protected void updateItem(Number value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : Fmt.money(value.doubleValue()));
            }
        });
    }

    // Coloured status text: Paid/Completed green, Unpaid/Cancelled red, Pending amber.
    public static <T> void status(TableColumn<T, String> col, Function<T, String> f) {
        text(col, f);
        col.setCellFactory(c -> new TableCell<T, String>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(value);
                String color = switch (value) {
                    case "Paid", "Completed" -> "#16a34a";
                    case "Unpaid", "Cancelled" -> "#dc2626";
                    default -> "#d97706";
                };
                setStyle("-fx-font-weight: bold; -fx-text-fill: " + color + ";");
            }
        });
    }
}
