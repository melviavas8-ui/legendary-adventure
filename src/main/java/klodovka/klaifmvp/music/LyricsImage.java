package klodovka.klaifmvp.music;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextHitInfo;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricsImage {

    private LyricsImage() {
    }

    public static float[] wordCenters(String var0) {
        Font font = new Font("Arial", 0, 80).deriveFont(AffineTransform.getScaleInstance(1.05, 0.82));
        BufferedImage bufferedImage = new BufferedImage(1, 1, 2);
        Graphics2D graphics = bufferedImage.createGraphics();
        graphics.setFont(font);
        FontMetrics fontMetrics = graphics.getFontMetrics();
        float var5 = fontMetrics.stringWidth(var0) + 64;
        TextLayout textLayout = new TextLayout(var0, font, graphics.getFontRenderContext());
        Matcher matcher = Pattern.compile("\\S+").matcher(var0);
        ArrayList<Float> list = new ArrayList();
        while (matcher.find()) {
            float var9 = textLayout.getCaretInfo(TextHitInfo.leading(matcher.start()))[0];
            float var10 = textLayout.getCaretInfo(TextHitInfo.trailing(matcher.end() - 1))[0];
            list.add((32.0F + (var9 + var10) * 0.5F) / var5 - 0.5F);
        }
        graphics.dispose();
        float[] values = new float[list.size()];
        for (int index = 0; index < values.length; index++) {
            values[index] = (Float) list.get(index);
        }
        return values;
    }

    public static float[] wordRanges(String var0) {
        Font font = new Font("Arial", 0, 80).deriveFont(AffineTransform.getScaleInstance(1.05, 0.82));
        Graphics2D graphics = new BufferedImage(1, 1, 2).createGraphics();
        graphics.setFont(font);
        float var3 = graphics.getFontMetrics().stringWidth(var0) + 64;
        TextLayout textLayout = new TextLayout(var0, font, graphics.getFontRenderContext());
        Matcher matcher = Pattern.compile("\\S+").matcher(var0);
        ArrayList<Float> list = new ArrayList();
        while (matcher.find()) {
            list.add((32.0F + textLayout.getCaretInfo(TextHitInfo.leading(matcher.start()))[0]) / var3);
            list.add((32.0F + textLayout.getCaretInfo(TextHitInfo.trailing(matcher.end() - 1))[0]) / var3);
        }
        graphics.dispose();
        float[] values = new float[list.size()];
        for (byte index = 0; index < values.length; index += 2) {
            values[index] = index == 0 ? 0.0F : ((Float) list.get(index - 1) + (Float) list.get(index)) * 0.5F;
            values[index + 1] = index + 2 == values.length ? 1.0F : ((Float) list.get(index + 1) + (Float) list.get(index + 2)) * 0.5F;
        }
        return values;
    }

    public static Image create(String var0) {
        Font font = new Font("Arial", 0, 80).deriveFont(AffineTransform.getScaleInstance(1.05, 0.82));
        BufferedImage bufferedImage = new BufferedImage(1, 1, 2);
        Graphics2D graphics = bufferedImage.createGraphics();
        graphics.setFont(font);
        FontMetrics fontMetrics = graphics.getFontMetrics();
        int width = fontMetrics.stringWidth(var0) + 64;
        short height = 160;
        graphics.dispose();
        BufferedImage bufferedImage2 = new BufferedImage(width, height, 2);
        Graphics2D graphics2 = bufferedImage2.createGraphics();
        graphics2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics2.setFont(font);
        graphics2.setColor(Color.WHITE);
        TextLayout textLayout = new TextLayout(var0, font, graphics2.getFontRenderContext());
        Shape outline = textLayout.getOutline(AffineTransform.getTranslateInstance(32.0, 112.0));
        graphics2.fill(outline);
        graphics2.dispose();
        ArrayList<Float> list = new ArrayList();
        PathIterator pathIterator = outline.getPathIterator(null, 0.45);
        float[] values = new float[6];
        float var14 = 0.0F;
        float var15 = 0.0F;
        float var16 = 0.0F;
        for (float var17 = 0.0F; !pathIterator.isDone(); pathIterator.next()) {
            int var18 = pathIterator.currentSegment(values);
            if (var18 == 0) {
                var14 = var16 = values[0];
                var15 = var17 = values[1];
            } else if (var18 == 1 || var18 == 4) {
                float var19 = var18 == 4 ? var14 : values[0];
                float var20 = var18 == 4 ? var15 : values[1];
                if (Math.abs(var19 - var16) + Math.abs(var20 - var17) > 0.001) {
                    list.add(var16 / width - 0.5F);
                    list.add(0.5F - var17 / height);
                    list.add(var19 / width - 0.5F);
                    list.add(0.5F - var20 / height);
                }
                var16 = var19;
                var17 = var20;
            }
        }
        float[] values2 = new float[list.size()];
        for (int index = 0; index < values2.length; index++) {
            values2[index] = (Float) list.get(index);
        }
        float[] values3 = new float[width * height];
        for (int index2 = 0; index2 < height; index2++) {
            for (int index3 = 0; index3 < width; index3++) {
                values3[index2 * width + index3] = (bufferedImage2.getRGB(index3, index2) >>> 24) / 255.0F;
            }
        }
        float[] values4 = blur(values3, width, height, 3);
        float[] values5 = blur(blur(values3, width, height, 9), width, height, 9);
        int[] values6 = new int[width * height];
        for (int index4 = 0; index4 < values6.length; index4++) {
            values6[index4] = 0xFF000000 | Math.round(values3[index4] * 255.0F) << 16 | Math.round(values4[index4] * 255.0F) << 8 | Math.round(values5[index4] * 255.0F);
        }
        return new Image(width, height, values6, values2);
    }

    private static float[] blur(float[] values, int var1, int var2, int var3) {
        float[] values2 = new float[values.length];
        float[] values3 = new float[values.length];
        for (int index = 0; index < var2; index++) {
            float var7 = 0.0F;
            for (int index2 = -var3; index2 < var1 + var3; index2++) {
                if (index2 + var3 < var1 && index2 + var3 >= 0) {
                    var7 += values[index * var1 + index2 + var3];
                }
                if (index2 - var3 - 1 >= 0 && index2 - var3 - 1 < var1) {
                    var7 -= values[index * var1 + index2 - var3 - 1];
                }
                if (index2 >= 0 && index2 < var1) {
                    values2[index * var1 + index2] = var7 / (var3 * 2 + 1);
                }
            }
        }
        for (int index3 = 0; index3 < var1; index3++) {
            float var10 = 0.0F;
            for (int index4 = -var3; index4 < var2 + var3; index4++) {
                if (index4 + var3 < var2 && index4 + var3 >= 0) {
                    var10 += values2[(index4 + var3) * var1 + index3];
                }
                if (index4 - var3 - 1 >= 0 && index4 - var3 - 1 < var2) {
                    var10 -= values2[(index4 - var3 - 1) * var1 + index3];
                }
                if (index4 >= 0 && index4 < var2) {
                    values3[index4 * var1 + index3] = var10 / (var3 * 2 + 1);
                }
            }
        }
        return values3;
    }

    public record Image(int width, int height, int[] pixels, float[] contour) {
    }
}
