package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph.Stitcher;
import klodovka.klaifmvp.render.font.TrueTypeGlyphBitmap;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.blaze3d.font.TrueTypeGlyphProvider$Glyph")
public abstract class GlyphMixin {

    @Shadow
    @Final
    private TrueTypeGlyphProvider this$0;

    @WrapMethod(method = "bake")
    private BakedGlyph daamky$bakeLiveFont(Stitcher stitcher, Operation<BakedGlyph> operation) {
        synchronized (this.this$0) {
            BakedGlyph bakedGlyph;
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                bakedGlyph = (BakedGlyph) operation.call(new Object[] { stitcher });
            }
            return bakedGlyph;
        }
    }

    @WrapOperation(method = "bake", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/UnbakedGlyph$Stitcher;stitch(Lcom/mojang/blaze3d/font/GlyphInfo;Lcom/mojang/blaze3d/font/GlyphBitmap;)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"))
    private BakedGlyph daamky$guardDeferredUpload(Stitcher stitcher, GlyphInfo glyphInfo, GlyphBitmap glyphBitmap, Operation<BakedGlyph> operation) {
        return (BakedGlyph) operation.call(new Object[] { stitcher, glyphInfo, new TrueTypeGlyphBitmap(this.this$0, glyphBitmap) });
    }
}
