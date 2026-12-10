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

    public static void countUp(Label label, double endValue, DoubleFunction<String> format) {
        Timeline timeline = new Timeline();
        int steps = 40;
        for (int i = 0; i <= steps; i++) {
            final double value = endValue * i / steps;
            timeline.getKeyFrames().add(new KeyFrame(Duration.millis(i * 40),
                    e -> label.setText(format.apply(value))));
        }
        timeline.setOnFinished(e -> pop(label));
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
