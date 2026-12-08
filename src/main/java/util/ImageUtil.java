package util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public final class ImageUtil {

    private ImageUtil() {}

    public static byte[] toAvatarJpeg(File file, int size) throws IOException {

        BufferedImage src = ImageIO.read(file);

        if (src == null) {
            throw new IOException("File yang dipilih bukan gambar yang valid.");
        }

        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2;
        int y = (src.getHeight() - side) / 2;

        BufferedImage crop = src.getSubimage(x, y, side, side);

        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);

        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, size, size);
        g2.drawImage(crop, 0, 0, size, size, null);
        g2.dispose();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(out, "jpg", bos);

        return bos.toByteArray();
    }

    public static BufferedImage fromBytes(byte[] data) {

        if (data == null || data.length == 0) {
            return null;
        }

        try {
            return ImageIO.read(new ByteArrayInputStream(data));
        } catch (IOException ex) {
            return null;
        }
    }
}