package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemModelGenerator.class)
public abstract class ItemModelGeneratorMixin {

    @Redirect(method = "isTransparent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/SpriteContents;isTransparent(III)Z"))
    private static boolean daamky$matchItemAlphaCutout(SpriteContents spriteContents, int var1, int var2, int var3) {
        NativeImage nativeImage = ((SpriteContentsAccessor) spriteContents).daamky$getOriginalImage();
        if (spriteContents.isAnimated()) {
            int var5 = nativeImage.getWidth() / spriteContents.width();
            var2 += var1 % var5 * spriteContents.width();
            var3 += var1 / var5 * spriteContents.height();
        }
        return nativeImage.getPixel(var2, var3) >>> 24 < 26;
    }
}
