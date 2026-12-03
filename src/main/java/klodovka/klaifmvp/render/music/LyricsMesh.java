package klodovka.klaifmvp.render.music;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.music.ExtrudedLyricsGeometry;
import klodovka.klaifmvp.music.LyricsImage;
import klodovka.klaifmvp.music.LyricsImage.Image;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.system.MemoryUtil;

final class LyricsMesh implements AutoCloseable {

    final float aspect;

    final int vertexCount;

    final GpuBuffer mesh;

    final float[] wordCenters;

    final List<float[]> fragments = new ArrayList<>();

    final DynamicTexture texture;

    final float[] wordRanges;

    @Override
    public void close() {
        this.texture.close();
        this.mesh.close();
    }

    LyricsMesh(String var1) {
        Image image = LyricsImage.create(var1);
        this.wordCenters = LyricsImage.wordCenters(var1);
        this.wordRanges = LyricsImage.wordRanges(var1);
        Random random = new Random(var1.hashCode());
        for (int index = 0; index < this.wordRanges.length / 2; index++) {
            for (int index2 = 0; index2 < 18; index2++) {
                for (int index3 = 0; index3 < 60; index3++) {
                    int var7 = Math.clamp((long) ((int) ((this.wordRanges[index * 2] + random.nextFloat() * (this.wordRanges[index * 2 + 1] - this.wordRanges[index * 2])) * image.width())), 0, image.width() - 1);
                    int var8 = random.nextInt(image.height());
                    if ((image.pixels()[var8 * image.width() + var7] >>> 16 & 0xFF) > 160) {
                        this.fragments.add(new float[] { index, (float) var7 / image.width() - 0.5F, 0.5F - (float) var8 / image.height(), random.nextFloat() });
                        break;
                    }
                }
            }
        }
        NativeImage nativeImage = new NativeImage(Format.RGBA, image.width(), image.height(), false);
        for (int index4 = 0; index4 < image.height(); index4++) {
            for (int index5 = 0; index5 < image.width(); index5++) {
                nativeImage.setPixel(index5, index4, image.pixels()[index4 * image.width() + index5]);
            }
        }
        float[] values = ExtrudedLyricsGeometry.create(image);
        this.vertexCount = values.length / 12;
        ByteBuffer buffer = MemoryUtil.memAlloc(values.length * 4);
        try {
            for (float var10 : values) {
                buffer.putFloat(var10);
            }
            buffer.flip();
            this.mesh = RenderSystem.getDevice().createBuffer(() -> "Extruded lyric glyph", 32, buffer);
        } finally {
            MemoryUtil.memFree(buffer);
        }
        this.texture = new DynamicTexture(() -> "Lyrics word", nativeImage);
        this.aspect = (float) image.width() / image.height();
    }
}
