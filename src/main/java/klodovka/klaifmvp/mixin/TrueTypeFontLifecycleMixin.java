package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import java.nio.ByteBuffer;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeFontLifecycleMixin implements TrueTypeFontLibraryAccessor {

    @Shadow
    private FT_Face face;

    @Shadow
    private ByteBuffer fontMemory;

    @Unique
    private long daamky$library;

    @Override
    public void daamky$retainLibrary(long daamky$library) {
        if (this.daamky$library == 0L) {
            FreeTypeUtil.assertError(FreeType.FT_Reference_Library(daamky$library), "Retaining asynchronous font library");
            this.daamky$library = daamky$library;
        }
    }

    @Unique
    private boolean daamky$isFontOpen() {
        return this.face != null && this.fontMemory != null;
    }

    @WrapMethod(method = "getGlyph")
    private UnbakedGlyph daamky$readLiveFont(int var1, Operation<UnbakedGlyph> operation) {
        synchronized (this) {
            UnbakedGlyph unbakedGlyph;
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                unbakedGlyph = (UnbakedGlyph) operation.call(new Object[] { var1 });
            }
            return unbakedGlyph;
        }
    }

    @WrapMethod(method = "close")
    private void daamky$closeAfterReaders(Operation<Void> operation) {
        synchronized (this) {
            try {
                if (this.face != null || this.fontMemory != null) {
                    operation.call(new Object[0]);
                }
            } finally {
                synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                    long var9 = this.daamky$library;
                    this.daamky$library = 0L;
                    if (var9 != 0L) {
                        FreeTypeUtil.assertError(FreeType.FT_Done_Library(var9), "Releasing asynchronous font library");
                    }
                }
            }
        }
    }
}
