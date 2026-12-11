package utils;

import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;

// Watches the logged-in person. If the Admin deletes the account while the person is
// using the portal, the screen shows a polite message and returns to the start page
// instead of crashing. (Separate from LiveRefresh, which belongs to the current screen.)
public final class SessionWatch {

    private static final ScheduledExecutorService POOL =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "session-watch");
                t.setDaemon(true);
                return t;
            });

    private static ScheduledFuture<?> current;
    private static volatile boolean paused;

    private SessionWatch() {}

    public static synchronized void start(Callable<Boolean> stillExists, Runnable onGone) {
        stop();
        paused = false;
        current = POOL.scheduleWithFixedDelay(() -> {
            if (paused) {
                return;
            }
            try {
                if (!stillExists.call()) {
                    stop();                              // report only once
                    Platform.runLater(onGone);
                }
            } catch (Exception e) {
                // database temporarily unreachable: say nothing, try again later
            }
        }, 4, 4, TimeUnit.SECONDS);
    }

    // Used while the person deletes his OWN account, so we do not report it as a surprise.
    public static void pause() { paused = true; }

    public static void resume() { paused = false; }

    public static synchronized void stop() {
        if (current != null) {
            current.cancel(false);
            current = null;
        }
    }
}
