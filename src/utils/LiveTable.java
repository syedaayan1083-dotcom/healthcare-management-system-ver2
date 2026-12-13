package utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.Duration;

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

    // Rows that are NEW or CHANGED in a live refresh glow for a moment, so you can SEE things happen.
    // id -> 2 (strong) then 1 (soft), then gone.
    private final Map<Integer, Integer> glow = new HashMap<>();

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

        table.setRowFactory(tv -> new TableRow<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                Integer level = empty || item == null ? null : glow.get(idOf.applyAsInt(item));
                if (level == null) {
                    setStyle("");
                } else {
                    setStyle(level >= 2 ? "-fx-background-color: #fde68a;" : "-fx-background-color: #fef3c7;");
                }
            }
        });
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
            if (loaded) {
                markGlow(fresh);
            }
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

    private void markGlow(List<T> fresh) {
        Map<Integer, T> before = new HashMap<>();
        for (T item : source) {
            before.put(idOf.applyAsInt(item), item);
        }
        boolean any = false;
        for (T item : fresh) {
            int id = idOf.applyAsInt(item);
            T old = before.get(id);
            if (old == null || !old.equals(item)) {          // a new row, or a row whose content changed
                glow.put(id, 2);
                any = true;
            }
        }
        if (!any) {
            return;
        }
        PauseTransition soft = new PauseTransition(Duration.millis(1400));
        soft.setOnFinished(e -> {
            glow.replaceAll((id, level) -> 1);
            table.refresh();
            PauseTransition gone = new PauseTransition(Duration.millis(1000));
            gone.setOnFinished(e2 -> {
                glow.clear();
                table.refresh();
            });
            gone.play();
        });
        soft.play();
    }
}
