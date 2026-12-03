package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;

public final class SkinAtlas {

    public static final Identifier ID = Identifier.fromNamespaceAndPath("daamky", "skin_atlas");

    private static long frame;

    private static final int PER_ROW = 16;

    private static NativeImage placeholder;

    private static final int SKIN = 64;

    private static final Map<Identifier, Slot> SLOTS = new LinkedHashMap<>(64, 0.75F, true);

    private static final ArrayDeque<Integer> FREE = new ArrayDeque<>();

    private static final int SIZE = 1024;

    private static Texture texture;

    private SkinAtlas() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    private static Slot allocate(Identifier identifier) {
        Integer index = FREE.poll();
        if (index == null) {
            var iterator = SLOTS.entrySet().iterator();
            Slot slot = (Slot) ((Entry) iterator.next()).getValue();
            if (slot.lastFrame == frame) {
                return null;
            }
            iterator.remove();
            index = slot.index;
        }
        int var5 = index % 16 * 64;
        int var6 = index / 16 * 64;
        Slot slot2 = new Slot(index, new Sprite(new SpriteContents(identifier, new FrameSize(64, 64), placeholder), var5, var6));
        SLOTS.put(identifier, slot2);
        return slot2;
    }

    public static void clear() {
        SLOTS.clear();
        FREE.clear();
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(ID);
            texture = null;
        }
        if (placeholder != null) {
            placeholder.close();
            placeholder = null;
        }
        frame = 0L;
    }

    public static TextureAtlasSprite sprite(Identifier identifier) {
        AbstractTexture texture2 = Minecraft.getInstance().getTextureManager().getTexture(identifier);
        GpuTexture source = texture2.getTexture();
        NativeImage nativeImage = texture2 instanceof DynamicTexture dynamicTexture ? dynamicTexture.getPixels() : null;
        boolean var9 = source != null && (source.usage() & 2) != 0;
        if (source != null && 
            source.getWidth(0) == 64 && 
            source.getHeight(0) == 64 && 
            !source.isClosed() && 
            source.getFormat() == GpuFormat.RGBA8_UNORM && 
            (nativeImage != null || 
            var9)) {
            if (texture == null) {
                texture = new Texture();
                Minecraft.getInstance().getTextureManager().register(ID, texture);
                placeholder = new NativeImage(1, 1, false);
                for (int index = 0; index < 256; index++) {
                    FREE.add(index);
                }
            }
            Slot slot = SLOTS.get(identifier);
            if (slot == null) {
                slot = allocate(identifier);
                if (slot == null) {
                    return null;
                }
            }
            if (slot.source != source) {
                int var6 = slot.index % 16 * 64;
                int var7 = slot.index / 16 * 64;
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                if (var9) {
                    commandEncoder.copyTextureToTexture(source, texture.getTexture(), 0, 0, 0, var6, var7, 64, 64);
                } else {
                    commandEncoder.writeToTexture(texture.getTexture(), nativeImage, 0, 0, var6, var7);
                }
                slot.source = source;
            }
            slot.lastFrame = frame;
            return slot.sprite;
        } else {
            return null;
        }
    }

    public static void endFrame() {
        frame++;
    }

    static final class Slot {

        long lastFrame;

        GpuTexture source;

        final int index;

        final TextureAtlasSprite sprite;

        Slot(int index, TextureAtlasSprite sprite) {
            this.index = index;
            this.sprite = sprite;
        }
    }

    static final class Sprite extends TextureAtlasSprite {

        Sprite(SpriteContents spriteContents, int var2, int var3) {
            super(SkinAtlas.ID, spriteContents, 1024, 1024, var2, var3, 0);
        }
    }

    static final class Texture extends AbstractTexture {

        Texture() {
            GpuDevice device = RenderSystem.getDevice();
            this.texture = FastGpuTextures.createRgba(device, "daamky$optimization skin atlas", 13, 1024, 1024);
            this.textureView = device.createTextureView(this.texture);
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
            FastGpuTextures.clear(device, this.texture);
        }
    }
}
