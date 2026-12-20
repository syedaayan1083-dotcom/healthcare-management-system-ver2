
package utils;

import java.nio.file.Path;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
//import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Window;

public final class AvatarCropDialog {

    private static final double VIEW_SIZE = 360;

    private AvatarCropDialog() {}

    public static Optional<Rectangle2D> showAndWait(
            Window owner, Path imagePath) {

        Image image = new Image(imagePath.toUri().toString(), false);

        if (image.isError() || image.getWidth() <= 0
                || image.getHeight() <= 0) {
            return Optional.empty();
        }

        double sourceWidth = image.getWidth();
        double sourceHeight = image.getHeight();

        double minimumScale = Math.max(
                VIEW_SIZE / sourceWidth,
                VIEW_SIZE / sourceHeight
        );

        ImageView imageView = new ImageView(image);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);

        Pane imagePane = new Pane(imageView);
        imagePane.setPrefSize(VIEW_SIZE, VIEW_SIZE);
        imagePane.setMinSize(VIEW_SIZE, VIEW_SIZE);
        imagePane.setMaxSize(VIEW_SIZE, VIEW_SIZE);

        Rectangle clip = new Rectangle(VIEW_SIZE, VIEW_SIZE);
        imagePane.setClip(clip);

        StackPane preview = new StackPane(imagePane);
        preview.setAlignment(Pos.CENTER);
        preview.setStyle(
                "-fx-background-color: #20242b;"
        );

        Slider zoomSlider = new Slider(1.0, 3.0, 1.0);
        zoomSlider.setShowTickLabels(true);
        zoomSlider.setShowTickMarks(true);
        zoomSlider.setMajorTickUnit(1.0);
        zoomSlider.setBlockIncrement(0.1);

        Label zoomLabel = new Label("Zoom");

        Button resetButton = new Button("Reset");

        double[] position = new double[2];
        double[] dragStart = new double[2];

        Runnable updateImage = () -> {
            double scale = minimumScale * zoomSlider.getValue();

            double displayedWidth = sourceWidth * scale;
            double displayedHeight = sourceHeight * scale;

            imageView.setFitWidth(displayedWidth);
            imageView.setFitHeight(displayedHeight);

            double minX = VIEW_SIZE - displayedWidth;
            double minY = VIEW_SIZE - displayedHeight;

            position[0] = Math.max(minX,
                    Math.min(0, position[0]));
            position[1] = Math.max(minY,
                    Math.min(0, position[1]));

            imageView.setLayoutX(position[0]);
            imageView.setLayoutY(position[1]);
        };

        zoomSlider.valueProperty().addListener(
                (obs, oldValue, newValue) -> updateImage.run()
        );

        imagePane.addEventHandler(
                MouseEvent.MOUSE_PRESSED,
                event -> {
                    dragStart[0] = event.getX() - position[0];
dragStart[1] = event.getY() - position[1];
                }
        );

        imagePane.addEventHandler(
                MouseEvent.MOUSE_DRAGGED,
                event -> {
                    position[0] = event.getX() - dragStart[0];
position[1] = event.getY() - dragStart[1];
                    updateImage.run();
                }
        );

        resetButton.setOnAction(event -> {
            zoomSlider.setValue(1.0);
            position[0] = (VIEW_SIZE - sourceWidth * minimumScale) / 2;
            position[1] = (VIEW_SIZE - sourceHeight * minimumScale) / 2;
            updateImage.run();
        });

        position[0] = (VIEW_SIZE - sourceWidth * minimumScale) / 2;
        position[1] = (VIEW_SIZE - sourceHeight * minimumScale) / 2;
        updateImage.run();

        Label instructions = new Label(
                "Drag the picture to reposition it. Use the slider to zoom."
        );
        instructions.setWrapText(true);

        HBox controls = new HBox(12, zoomLabel, zoomSlider, resetButton);
        controls.setAlignment(Pos.CENTER);

        VBox content = new VBox(
                15,
                instructions,
                preview,
                controls
        );
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20));

        Dialog<Rectangle2D> dialog = new Dialog<>();
        dialog.setTitle("Crop Profile Picture");
        dialog.setHeaderText("Adjust your profile picture");

        if (owner != null) {
            dialog.initOwner(owner);
        }

        dialog.initModality(Modality.WINDOW_MODAL);

        ButtonType cropButton = new ButtonType(
                "Use This Picture",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                cropButton,
                ButtonType.CANCEL
        );

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(440);

        dialog.setResultConverter(button -> {
            if (button != cropButton) {
                return null;
            }

            double scale = minimumScale * zoomSlider.getValue();

            double cropX = -position[0] / scale;
            double cropY = -position[1] / scale;
            double cropSide = VIEW_SIZE / scale;

            return new Rectangle2D(
                    cropX,
                    cropY,
                    cropSide,
                    cropSide
            );
        });

        return dialog.showAndWait();
    }
}
