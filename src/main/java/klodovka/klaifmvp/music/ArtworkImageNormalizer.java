package klodovka.klaifmvp.music;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

public final class ArtworkImageNormalizer {

    private ArtworkImageNormalizer() {
    }

    public static String normalize(String var0) {
        if (var0 != null && !var0.isEmpty() && var0.length() <= 2800000) {
            try {
                String var6;
                try (ImageInputStream imageInputStream = ImageIO.createImageInputStream(new ByteArrayInputStream(Base64.getDecoder()
                    .decode(var0)))) {
                    var imageReaders = ImageIO.getImageReaders(imageInputStream);
                    if (!imageReaders.hasNext()) {
                        return "";
                    }
                    ImageReader imageReader = (ImageReader) imageReaders.next();
                    try {
                        imageReader.setInput(imageInputStream);
                        int width = imageReader.getWidth(0);
                        int height = imageReader.getHeight(0);
                        if (width >= 1 && height >= 1 && width <= 8192 && height <= 8192) {
                            ImageReadParam defaultReadParam = imageReader.getDefaultReadParam();
                            int var7 = Math.max(1, Math.max(width, height) / 256);
                            defaultReadParam.setSourceSubsampling(var7, var7, 0, 0);
                            BufferedImage bufferedImage = imageReader.read(0, defaultReadParam);
                            float var9 = Math.min(1.0F, 256.0F / Math.max(bufferedImage.getWidth(), bufferedImage.getHeight()));
                            BufferedImage bufferedImage2 = new BufferedImage(Math.max(1, Math.round(bufferedImage.getWidth() * var9)), Math.max(1, Math.round(bufferedImage.getHeight() * var9)), 2);
                            Graphics2D graphics = bufferedImage2.createGraphics();
                            try {
                                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                                graphics.drawImage(bufferedImage, 0, 0, bufferedImage2.getWidth(), bufferedImage2.getHeight(), null);
                            } finally {
                                graphics.dispose();
                            }
                            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                            ImageIO.write(bufferedImage2, "png", buffer);
                            return Base64.getEncoder().encodeToString(buffer.toByteArray());
                        }
                        var6 = "";
                    } finally {
                        imageReader.dispose();
                    }
                }
                return var6;
            } catch (Exception failure) {
                return "";
            }
        } else {
            return "";
        }
    }

    // $VF: Removed empty exception range
    static boolean spotifyPlaceholder(String var0) {
        if (var0.isEmpty()) {
            return false;
        } else {
            try {
                BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(var0)));
                if (bufferedImage == null) {
                    return false;
                } else {
                    long var2 = 0L;
                    for (int index = 0; index < 8; index++) {
                        for (int index2 = 0; index2 < 8; index2++) {
                            int rGB = bufferedImage.getRGB((int) ((index2 + 0.5) * bufferedImage.getWidth() / 8.0), (int) ((index + 0.5) * bufferedImage.getHeight() / 8.0));
                            int var7 = (rGB >> 16 & 0xFF) + (rGB >> 8 & 0xFF) + (rGB & 0xFF);
                            var2 = var2 << 1 | (rGB >>> 24 > 127 && var7 > 384 ? 1 : 0);
                        }
                    }
                    return Long.bitCount(var2 ^ 4359071014265257532L) <= 2;
                }
            } catch (IllegalArgumentException | IOException failure) {
                return false;
            }
        }
    }
}
