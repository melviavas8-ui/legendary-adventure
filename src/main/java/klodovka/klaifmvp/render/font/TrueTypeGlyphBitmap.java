package klodovka.klaifmvp.render.font;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;

public final class TrueTypeGlyphBitmap implements GlyphBitmap {

    private final TrueTypeGlyphProvider provider;

    private final GlyphBitmap bitmap;

    @Override
    public void upload(int var1, int var2, GpuTexture gpuTexture) {
        synchronized (this.provider) {
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                this.bitmap.upload(var1, var2, gpuTexture);
            }
        }
    }

    @Override
    public float getOversample() {
        return this.bitmap.getOversample();
    }

    @Override
    public float getBottom() {
        return this.bitmap.getBottom();
    }

    @Override
    public float getBearingLeft() {
        return this.bitmap.getBearingLeft();
    }

    public TrueTypeGlyphBitmap(TrueTypeGlyphProvider provider, GlyphBitmap bitmap) {
        this.provider = provider;
        this.bitmap = bitmap;
    }

    @Override
    public float getBearingTop() {
        return this.bitmap.getBearingTop();
    }

    @Override
    public float getLeft() {
        return this.bitmap.getLeft();
    }

    @Override
    public boolean isColored() {
        return this.bitmap.isColored();
    }

    @Override
    public float getRight() {
        return this.bitmap.getRight();
    }

    @Override
    public float getTop() {
        return this.bitmap.getTop();
    }

    @Override
    public int getPixelHeight() {
        return this.bitmap.getPixelHeight();
    }

    @Override
    public int getPixelWidth() {
        return this.bitmap.getPixelWidth();
    }
}
