package klodovka.klaifmvp.dance;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.CosmeticRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class DanceDigitRenderer {

    public static final float HEIGHT = 0.34F;

    public static final float LIFT = 0.2F;

    private static final int FULL_BRIGHT = 15728880;

    private static final int TEXTURE = 256;

    private static final Map<String, Digit> DIGITS = new HashMap<>();

    public static final float REACH = 0.56F;

    public static void submit(PoseStack pose, SubmitNodeCollector submitNodeCollector, String var2, float var3) {
        Digit digit = DIGITS.computeIfAbsent(var2, Digit::new);
        float var5 = 0.17F;
        float var6 = var5 * digit.aspect;
        int var7 = Math.round(255.0F * Math.clamp(var3, 0.0F, 1.0F)) << 24 | 16777215;
        submitNodeCollector.submitCustomGeometry(pose, CosmeticRenderTypes.material(digit.texture), (pose2, vertexConsumer) -> {
            vertex(vertexConsumer, pose2, -var6, -var5, 0.0F, 1.0F, var7);
            vertex(vertexConsumer, pose2, var6, -var5, 1.0F, 1.0F, var7);
            vertex(vertexConsumer, pose2, var6, var5, 1.0F, 0.0F, var7);
            vertex(vertexConsumer, pose2, -var6, var5, 0.0F, 0.0F, var7);
            vertex(vertexConsumer, pose2, -var6, var5, 0.0F, 0.0F, var7);
            vertex(vertexConsumer, pose2, var6, var5, 1.0F, 0.0F, var7);
            vertex(vertexConsumer, pose2, var6, -var5, 1.0F, 1.0F, var7);
            vertex(vertexConsumer, pose2, -var6, -var5, 0.0F, 1.0F, var7);
        });
    }

    private DanceDigitRenderer() {
    }

    private static void vertex(VertexConsumer vertexConsumer, Pose pose, float var2, float var3, float var4, float var5, int var6) {
        vertexConsumer.addVertex(pose, var2, var3, 0.0F)
            .setColor(var6)
            .setUv(var4, var5)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    public static String rightHandDigit() {
        return "6";
    }

    public static String leftHandDigit() {
        return "7";
    }

    static final class Digit {

        final Identifier texture;

        final float aspect;

        Digit(String var1) {
            Font font = new Font("Arial", 1, 190);
            if (!font.getFamily().equalsIgnoreCase("Arial")) {
                font = new Font("SansSerif", 1, 190);
            }
            BufferedImage bufferedImage = new BufferedImage(256, 256, 2);
            Graphics2D graphics = bufferedImage.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            TextLayout textLayout = new TextLayout(var1, font, graphics.getFontRenderContext());
            Rectangle2D bounds = textLayout.getBounds();
            Shape outline = textLayout.getOutline(AffineTransform.getTranslateInstance(128.0 - bounds.getCenterX(), 128.0 - bounds.getCenterY()));
            graphics.setStroke(new BasicStroke(22.0F, 1, 1));
            graphics.setColor(new Color(26, 26, 26));
            graphics.draw(outline);
            graphics.setColor(Color.WHITE);
            graphics.fill(outline);
            graphics.dispose();
            this.aspect = 1.0F;
            NativeImage nativeImage = new NativeImage(Format.RGBA, 256, 256, false);
            for (int index = 0; index < 256; index++) {
                for (int index2 = 0; index2 < 256; index2++) {
                    int rGB = bufferedImage.getRGB(index2, index);
                    int var12 = rGB >>> 24;
                    int var13 = rGB & 0xFF;
                    nativeImage.setPixel(index2, index, var12 < 8 ? 0 : 0xFF000000 | var13 << 16 | var13 << 8 | var13);
                }
            }
            this.texture = Identifier.fromNamespaceAndPath("daamky", "dynamic/dance_digit_" + var1);
            Minecraft.getInstance()
                .getTextureManager()
                .register(this.texture, new DynamicTexture(() -> "Dance digit " + var1, nativeImage));
        }
    }
}
