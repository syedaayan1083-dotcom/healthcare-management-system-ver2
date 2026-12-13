package utils;

import java.util.function.DoubleFunction;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.util.Duration;

// The count-up numbers and the little "pop" from your original dashboard.
public final class Counters {

    private Counters() {}

    private static final String RUNNING = "counter.running";
    private static final String LAST_END = "counter.lastEnd";

    // The first time a number appears it counts up from 0 (the same as your original dashboard).
    // When a LIVE update changes it later, it glides from the number shown to the new one
    // (it does not start again from 0), and an older count that is still running is stopped,
    // so two counts never fight over the same label.
    public static void countUp(Label label, double endValue, DoubleFunction<String> format) {
        Object running = label.getProperties().get(RUNNING);
        if (running instanceof Timeline old) {
            old.stop();
        }
        Object last = label.getProperties().get(LAST_END);
        final boolean first = !(last instanceof Double);
        final double startValue = first ? 0 : (Double) last;
        label.getProperties().put(LAST_END, endValue);

        int steps = first ? 40 : 25;
        int stepMillis = first ? 40 : 30;
        Timeline timeline = new Timeline();
        for (int i = 0; i <= steps; i++) {
            final double value = i == steps ? endValue : startValue + (endValue - startValue) * i / steps;
            timeline.getKeyFrames().add(new KeyFrame(Duration.millis(i * stepMillis),
                    e -> label.setText(format.apply(value))));
        }
        timeline.setOnFinished(e -> {
            label.getProperties().remove(RUNNING);
            pop(label);
        });
        label.getProperties().put(RUNNING, timeline);
        timeline.play();
    }

    public static void pop(Node node) {
        ScaleTransition pop = new ScaleTransition(Duration.millis(250), node);
        pop.setFromX(1);
        pop.setFromY(1);
        pop.setToX(1.15);
        pop.setToY(1.15);
        pop.setAutoReverse(true);
        pop.setCycleCount(2);
        pop.play();
    }
}
