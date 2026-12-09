package utils;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

// The same animations as your original project, in one reusable place.
public final class Animations {

    private Animations() {}

    // Page fade-in
    public static void fadeIn(Node node, double seconds) {
        FadeTransition fade = new FadeTransition(Duration.seconds(seconds), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }

    // Card style: slides up 40 px while fading in, after a delay
    public static void slideUp(Node node, double delaySeconds) {
        node.setOpacity(0);
        node.setTranslateY(40);
        FadeTransition fade = new FadeTransition(Duration.seconds(0.7), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setDelay(Duration.seconds(delaySeconds));
        TranslateTransition slide = new TranslateTransition(Duration.seconds(0.7), node);
        slide.setFromY(40);
        slide.setToY(0);
        slide.setDelay(Duration.seconds(delaySeconds));
        fade.play();
        slide.play();
    }

    // Grows when the mouse is over it, shrinks back when it leaves
    public static void hoverGrow(Node node, double scale) {
        ScaleTransition up = new ScaleTransition(Duration.millis(150), node);
        up.setToX(scale);
        up.setToY(scale);
        ScaleTransition down = new ScaleTransition(Duration.millis(150), node);
        down.setToX(1.0);
        down.setToY(1.0);
        node.setOnMouseEntered(e -> { down.stop(); up.playFromStart(); });
        node.setOnMouseExited(e -> { up.stop(); down.playFromStart(); });
    }

    // Small left-right shake (used on wrong password)
    public static void shake(Node node) {
        TranslateTransition t = new TranslateTransition(Duration.millis(60), node);
        t.setFromX(0);
        t.setByX(10);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.setOnFinished(e -> node.setTranslateX(0));
        t.play();
    }

    // Slow heartbeat (used on the cross symbol)
    public static void pulse(Node node) {
        ScaleTransition t = new ScaleTransition(Duration.millis(900), node);
        t.setToX(1.15);
        t.setToY(1.15);
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.play();
    }
}
