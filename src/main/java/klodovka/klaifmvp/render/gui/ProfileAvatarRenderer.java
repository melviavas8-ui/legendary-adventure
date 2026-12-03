package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import klodovka.klaifmvp.config.ConfigFiles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class ProfileAvatarRenderer {

    private static final Identifier DEFAULT_TEXTURE = Identifier.parse("daamky:textures/profile/shared_avatar.png");

    private static final Identifier CUSTOM_TEXTURE = Identifier.parse("daamky:textures/profile/custom_avatar");

    private static final Path AVA_FILE = ConfigFiles.resolve("assets/ava.png");

    private static final Path LEGACY_AVA_FILE = Path.of("C:/Daamky/assets/ava.png");

    private static DynamicTexture customDynamicTexture = null;

    private static long lastCheckTime = 0L;

    private static long lastModifiedTime = -1L;

    private static boolean hasCustom = false;

    public static void draw(float x, float y, float width, float radius, int color) {
        checkUpdate();
        if (hasCustom) {
            GuiRenderer.texture(x, y, width, width, CUSTOM_TEXTURE).managed().radius(radius).color(color).draw();
        } else {
            GuiRenderer.texture(x, y, width, width, DEFAULT_TEXTURE).radius(radius).color(color).draw();
        }
    }

    private static void checkUpdate() {
        long lastCheckTime2 = System.currentTimeMillis();
        if (lastCheckTime2 - lastCheckTime >= 1000L) {
            lastCheckTime = lastCheckTime2;
            try {
                Path path = Files.isRegularFile(AVA_FILE) ? AVA_FILE : LEGACY_AVA_FILE;
                if (!Files.exists(path)) {
                    if (hasCustom) {
                        releaseTexture();
                    }
                    return;
                }
                long lastModifiedTime2 = Files.getLastModifiedTime(path).toMillis();
                if (lastModifiedTime2 != lastModifiedTime || !hasCustom) {
                    Minecraft client = Minecraft.getInstance();
                    if (client == null || client.getTextureManager() == null) {
                        return;
                    }
                    NativeImage nativeImage = null;
                    try (InputStream inputStream = Files.newInputStream(path)) {
                        nativeImage = NativeImage.read(inputStream);
                    } catch (Throwable failure) {
                        try {
                            BufferedImage bufferedImage = ImageIO.read(path.toFile());
                            if (bufferedImage != null) {
                                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                                ImageIO.write(bufferedImage, "png", buffer);
                                nativeImage = NativeImage.read(new ByteArrayInputStream(buffer.toByteArray()));
                            }
                        } catch (Throwable failure2) {
                        }
                    }
                    if (nativeImage != null) {
                        releaseTexture();
                        customDynamicTexture = new DynamicTexture(() -> "Daamky Custom Avatar", nativeImage);
                        customDynamicTexture.upload();
                        client.getTextureManager().register(CUSTOM_TEXTURE, customDynamicTexture);
                        lastModifiedTime = lastModifiedTime2;
                        hasCustom = true;
                    }
                }
            } catch (Throwable failure3) {
                hasCustom = false;
            }
        }
    }

    public static Identifier getTexture() {
        checkUpdate();
        return hasCustom ? CUSTOM_TEXTURE : DEFAULT_TEXTURE;
    }

    public static boolean hasCustomAvatar() {
        checkUpdate();
        return hasCustom;
    }

    private static void releaseTexture() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getTextureManager() != null) {
            try {
                client.getTextureManager().release(CUSTOM_TEXTURE);
            } catch (Throwable failure) {
            }
        }
        if (customDynamicTexture != null) {
            try {
                customDynamicTexture.close();
            } catch (Throwable failure2) {
            }
            customDynamicTexture = null;
        }
        hasCustom = false;
        lastModifiedTime = -1L;
    }

    private ProfileAvatarRenderer() {
    }
}
