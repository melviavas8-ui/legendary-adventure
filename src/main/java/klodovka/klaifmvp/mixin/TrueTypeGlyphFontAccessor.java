package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import java.nio.ByteBuffer;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TrueTypeGlyphProvider.class)
public interface TrueTypeGlyphFontAccessor {

    @Accessor("face")
    FT_Face daamky$getFontFace();

    @Accessor("fontMemory")
    ByteBuffer daamky$getFontMemory();
}
