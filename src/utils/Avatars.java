package utils;

import java.io.ByteArrayInputStream;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

// Draws a round profile picture (or a friendly placeholder) inside a StackPane.
public final class Avatars {

    private Avatars() {}

    public static void show(StackPane holder, byte[] photo, double size) {
        holder.getChildren().clear();
        holder.setMinSize(size, size);
        holder.setPrefSize(size, size);
        holder.setMaxSize(size, size);

        if (photo != null && photo.length > 0) {
            Image image = new Image(new ByteArrayInputStream(photo));
            if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                double side = Math.min(image.getWidth(), image.getHeight());
                ImageView view = new ImageView(image);
                view.setViewport(new Rectangle2D((image.getWidth() - side) / 2,
                        (image.getHeight() - side) / 2, side, side));
                view.setFitWidth(size);
                view.setFitHeight(size);
                view.setSmooth(true);
                view.setClip(new Circle(size / 2, size / 2, size / 2));
                holder.getChildren().addAll(view, ring(size));
                return;
            }
        }
        Circle back = new Circle(size / 2, Color.web("#dbeafe"));
        Label icon = new Label("\uD83D\uDC64");
        icon.setStyle("-fx-font-size: " + (int) (size * 0.5) + "; -fx-text-fill: #3b82f6;");
        holder.getChildren().addAll(back, icon, ring(size));
    }

    private static Circle ring(double size) {
        Circle ring = new Circle(size / 2 - 1.5);
        ring.setFill(Color.TRANSPARENT);
        ring.setStroke(Color.web("#ff867c"));
        ring.setStrokeWidth(3);
        return ring;
    }
}
