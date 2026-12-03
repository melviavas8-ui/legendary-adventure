package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TrueTypeGlyphProvider.class)
public interface TrueTypeFontLibraryAccessor {

    @Invoker("daamky$retainLibrary")
    void daamky$retainLibrary(long var1);
}
