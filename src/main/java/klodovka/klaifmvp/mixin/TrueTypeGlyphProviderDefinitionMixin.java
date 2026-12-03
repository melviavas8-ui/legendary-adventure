package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphProvider;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class TrueTypeGlyphProviderDefinitionMixin {

    @WrapMethod(method = "load")
    private GlyphProvider daamky$retainLibraryDuringLoad(ResourceManager resourceManager, Operation<GlyphProvider> operation) {
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            GlyphProvider glyphProvider = (GlyphProvider) operation.call(new Object[] { resourceManager });
            ((TrueTypeFontLibraryAccessor) glyphProvider).daamky$retainLibrary(FreeTypeUtil.getLibrary());
            return glyphProvider;
        }
    }
}
