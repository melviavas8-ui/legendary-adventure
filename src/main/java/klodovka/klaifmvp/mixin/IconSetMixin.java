package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.platform.IconSet;
import java.io.InputStream;
import java.util.List;
import klodovka.klaifmvp.render.WindowIcon;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IconSet.class)
public class IconSetMixin {

    @Inject(method = "getStandardIcons", at = @At("HEAD"), cancellable = true)
    private void onGetStandardIcons(PackMetadataResources packMetadataResources, CallbackInfoReturnable<List<IoSupplier<InputStream>>> callback) {
        if (!UnhookState.isActive()) {
            try {
                callback.setReturnValue(WindowIcon.createStreams());
            } catch (Exception failure) {
                System.err.println("[Daamky] Failed to create themed window icons: " + failure.getMessage());
            }
        }
    }
}
