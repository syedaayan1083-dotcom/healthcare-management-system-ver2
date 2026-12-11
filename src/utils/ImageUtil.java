package utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import services.DataException;

// Checks a chosen picture and turns it into a small square PNG for the database.
// Rejects: files over 2 MB, files that are not pictures, damaged pictures, absurdly large pictures.
public final class ImageUtil {

    public static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final long MAX_PIXELS = 30_000_000L;
    private static final int TARGET = 400;

    private ImageUtil() {}

    public static byte[] prepareAvatar(Path file) throws DataException {
        try {
            if (!Files.isRegularFile(file)) {
                throw new DataException("That file could not be found.");
            }
            if (Files.size(file) > MAX_BYTES) {
                throw new DataException("The photo is too large. Please choose a picture up to 2 MB.");
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
                Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
                if (readers == null || !readers.hasNext()) {
                    throw new DataException("That file is not a picture. Please choose a JPG, PNG, GIF or BMP image.");
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(in, true, true);
                    long w = reader.getWidth(0);
                    long h = reader.getHeight(0);
                    if (w <= 0 || h <= 0 || w * h > MAX_PIXELS) {
                        throw new DataException("The picture is too large in size. Please choose a smaller picture.");
                    }
                    return squarePng(reader.read(0));
                } finally {
                    reader.dispose();
                }
            }
        } catch (DataException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new DataException("The picture is damaged or in an unsupported format.");
        }
    }

    // Crops the middle square and scales it down to at most 400 x 400.
    private static byte[] squarePng(BufferedImage src) throws IOException {
        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2;
        int y = (src.getHeight() - side) / 2;
        int target = Math.min(TARGET, side);

        BufferedImage out = new BufferedImage(target, target, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, target, target, x, y, x + side, y + side, null);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(out, "png", bytes)) {
            throw new IOException("PNG writer missing");
        }
        return bytes.toByteArray();
    }
}
