package utils;

import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javafx.application.Platform;

// Re-reads the database every 3 seconds on a BACKGROUND thread (so the screen never
// freezes) and hands the result to the screen on the JavaFX thread.
// Only one screen is live at a time: start() replaces the previous one, stop() ends it.
public final class LiveRefresh {

    private static final ScheduledExecutorService POOL =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "live-refresh");
                t.setDaemon(true);                 // never keeps the app alive
                return t;
            });

    private static ScheduledFuture<?> current;
    private static volatile int generation;        // drops results of a screen we already left

    private LiveRefresh() {}

    public static synchronized <R> void start(Callable<R> loader, Consumer<R> onFxThread) {
        stop();
        final int gen = ++generation;
        current = POOL.scheduleWithFixedDelay(() -> {
            try {
                R result = loader.call();
                Platform.runLater(() -> {
                    if (gen == generation) {
                        onFxThread.accept(result);
                    }
                });
            } catch (Exception e) {
                System.err.println("Live refresh skipped: " + e.getMessage());
            }
        }, 3, 3, TimeUnit.SECONDS);
    }

    public static synchronized void stop() {
        if (current != null) {
            current.cancel(false);
            current = null;
        }
        generation++;
    }
}
