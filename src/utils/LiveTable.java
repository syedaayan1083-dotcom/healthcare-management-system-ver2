package utils;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

// A TableView that searches, sorts, and refreshes itself every 3 seconds
// while KEEPING the selected row.
public final class LiveTable<T> {

    private final TableView<T> table;
    private final ObservableList<T> source = FXCollections.observableArrayList();
    private final ToIntFunction<T> idOf;
    private final Callable<List<T>> loader;
    private Consumer<List<T>> dataListener;
    private boolean refreshing;
    private boolean loaded;

    public LiveTable(TableView<T> table, TextField searchField, Function<T, String> searchText,
                     ToIntFunction<T> idOf, Callable<List<T>> loader) {
        this.table = table;
        this.idOf = idOf;
        this.loader = loader;

        FilteredList<T> filtered = new FilteredList<>(source, t -> true);
        searchField.textProperty().addListener((obs, oldText, newText) -> {
            String q = newText == null ? "" : newText.trim().toLowerCase();
            filtered.setPredicate(t -> q.isEmpty() || searchText.apply(t).toLowerCase().contains(q));
        });
        SortedList<T> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
    }

    // Called only when the USER clicks a row (not when the 3-second refresh re-selects it).
    public void onSelect(Consumer<T> handler) {
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, item) -> {
            if (item != null && !refreshing) {
                handler.accept(item);
            }
        });
    }

    // Called with the fresh list whenever the data changed (and once at the start).
    public void onData(Consumer<List<T>> listener) {
        this.dataListener = listener;
    }

    public T selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    public void clearSelection() {
        table.getSelectionModel().clearSelection();
    }

    public void start() {
        refreshNow();
        LiveRefresh.start(loader, this::apply);
    }

    public void refreshNow() {
        try {
            apply(loader.call());
        } catch (Exception e) {
            System.err.println("Could not load table: " + e.getMessage());
        }
    }

    private void apply(List<T> fresh) {
        boolean changed = !source.equals(fresh);
        if (changed) {
            T sel = selected();
            int selId = sel == null ? Integer.MIN_VALUE : idOf.applyAsInt(sel);
            refreshing = true;
            try {
                source.setAll(fresh);
                if (selId != Integer.MIN_VALUE) {
                    for (T item : table.getItems()) {
                        if (idOf.applyAsInt(item) == selId) {
                            table.getSelectionModel().select(item);
                            break;
                        }
                    }
                }
            } finally {
                refreshing = false;
            }
        }
        if ((changed || !loaded) && dataListener != null) {
            dataListener.accept(fresh);
        }
        loaded = true;
    }
}
