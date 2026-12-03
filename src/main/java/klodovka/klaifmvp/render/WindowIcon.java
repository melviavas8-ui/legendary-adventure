package klodovka.klaifmvp.render;

import com.mojang.blaze3d.platform.IconSet;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.IoSupplier;

public final class WindowIcon {

    private static final int[] SIZES = new int[] { 256, 128, 48, 32, 16 };

    private static volatile int lastAppliedAccent = -1;

    private static final String RESOURCE = "/assets/daamky/textures/gui/tray_icon.png";

    private static byte[] encodePng(BufferedImage bufferedImage) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        if (!ImageIO.write(bufferedImage, "png", buffer)) {
            throw new IOException("PNG encoder is unavailable");
        } else {
            return buffer.toByteArray();
        }
    }

    private static void apply(boolean var0) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getWindow() != null) {
            int lastAppliedAccent2 = AccentColors.getAccent();
            if (var0 || lastAppliedAccent2 != lastAppliedAccent) {
                client.execute(() -> {
                    try {
                        client.getWindow()
                            .setIcon(UnhookState.isActive() ? client.getVanillaPackResources()
                            .fullResources() : null, IconSet.RELEASE);
                        lastAppliedAccent = lastAppliedAccent2;
                    } catch (Exception failure) {
                        System.err.println("[Daamky] Failed to refresh themed window icon: " + failure.getMessage());
                    }
                });
            }
        }
    }

    public static void ensureApplied() {
        apply(true);
    }

    // $VF: Removed empty exception range
    private static BufferedImage resize(BufferedImage bufferedImage, int var1) {
        BufferedImage bufferedImage2 = new BufferedImage(var1, var1, 2);
        Graphics2D graphics = bufferedImage2.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(bufferedImage, 0, 0, var1, var1, null);
        } finally {
            graphics.dispose();
        }
        return bufferedImage2;
    }

    public static void refresh() {
        apply(false);
    }

    static BufferedImage tintWhiteLogo(BufferedImage bufferedImage, int var1) {
        BufferedImage bufferedImage2 = new BufferedImage(bufferedImage.getWidth(), bufferedImage.getHeight(), 2);
        int var3 = var1 >> 16 & 0xFF;
        int var4 = var1 >> 8 & 0xFF;
        int var5 = var1 & 0xFF;
        for (int index = 0; index < bufferedImage.getHeight(); index++) {
            for (int index2 = 0; index2 < bufferedImage.getWidth(); index2++) {
                int rGB = bufferedImage.getRGB(index2, index);
                int var9 = rGB >>> 24;
                int var10 = rGB >> 16 & 0xFF;
                int var11 = rGB >> 8 & 0xFF;
                int var12 = rGB & 0xFF;
                int var13 = var10 * 54 + var11 * 183 + var12 * 19 >> 8;
                int var14 = var3 * var13 / 255;
                int var15 = var4 * var13 / 255;
                int var16 = var5 * var13 / 255;
                bufferedImage2.setRGB(index2, index, var9 << 24 | var14 << 16 | var15 << 8 | var16);
            }
        }
        return bufferedImage2;
    }

    private WindowIcon() {
    }

    public static List<IoSupplier<InputStream>> createStreams() throws IOException {
        BufferedImage bufferedImage;
        try (InputStream resourceAsStream = WindowIcon.class.getResourceAsStream("/assets/daamky/textures/gui/tray_icon.png")) {
            if (resourceAsStream == null) {
                throw new IOException("Missing icon resource /assets/daamky/textures/gui/tray_icon.png");
            }
            bufferedImage = ImageIO.read(resourceAsStream);
        }
        if (bufferedImage == null) {
            throw new IOException("Unsupported icon image /assets/daamky/textures/gui/tray_icon.png");
        } else {
            BufferedImage bufferedImage2 = tintWhiteLogo(bufferedImage, AccentColors.getAccent());
            ArrayList<IoSupplier<InputStream>> ioSuppliers = new ArrayList<>(SIZES.length);
            for (int var6 : SIZES) {
                byte[] bytes = encodePng(resize(bufferedImage2, var6));
                ioSuppliers.add(() -> new ByteArrayInputStream(bytes));
            }
            return List.copyOf(ioSuppliers);
        }
    }
}
