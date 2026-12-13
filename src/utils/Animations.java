package utils;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.stage.Window;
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

    // Grows when the mouse is over it, shrinks back when it leaves,
    // and gives a small "press" squeeze while the mouse button is down.
    public static void hoverGrow(Node node, double scale) {
        ScaleTransition up = new ScaleTransition(Duration.millis(150), node);
        up.setToX(scale);
        up.setToY(scale);
        ScaleTransition down = new ScaleTransition(Duration.millis(150), node);
        down.setToX(1.0);
        down.setToY(1.0);
        ScaleTransition press = new ScaleTransition(Duration.millis(80), node);
        press.setToX(scale * 0.93);
        press.setToY(scale * 0.93);
        node.setOnMouseEntered(e -> { down.stop(); press.stop(); up.playFromStart(); });
        node.setOnMouseExited(e -> { up.stop(); press.stop(); down.playFromStart(); });
        node.setOnMousePressed(e -> { up.stop(); down.stop(); press.playFromStart(); });
        node.setOnMouseReleased(e -> {
            press.stop();
            if (node.isHover()) {
                up.playFromStart();
            } else {
                down.playFromStart();
            }
        });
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

    // Slow heartbeat (used on the cross symbol).
    // It never ends by itself, so it is PAUSED as soon as its window is gone (after login or logout)
    // and continues if the node is shown again. Otherwise it would keep running invisibly forever.
    public static void pulse(Node node) {
        ScaleTransition t = new ScaleTransition(Duration.millis(900), node);
        t.setToX(1.15);
        t.setToY(1.15);
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.play();

        ChangeListener<Window> windowWatcher = (obs, oldWindow, newWindow) -> {
            if (newWindow == null) {
                t.pause();
            } else {
                t.play();
            }
        };
        node.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null) {
                oldScene.windowProperty().removeListener(windowWatcher);
            }
            if (newScene == null) {
                t.pause();
            } else {
                newScene.windowProperty().addListener(windowWatcher);
                if (newScene.getWindow() != null) {
                    t.play();
                }
            }
        });
        if (node.getScene() != null) {
            node.getScene().windowProperty().addListener(windowWatcher);
        }
    }

    // A little "bounce in" (used when a new photo appears)
    public static void popIn(Node node) {
        node.setScaleX(0.8);
        node.setScaleY(0.8);
        node.setOpacity(0.3);
        FadeTransition fade = new FadeTransition(Duration.millis(300), node);
        fade.setToValue(1);
        ScaleTransition grow = new ScaleTransition(Duration.millis(350), node);
        grow.setToX(1.0);
        grow.setToY(1.0);
        grow.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
        fade.play();
        grow.play();
    }
}
