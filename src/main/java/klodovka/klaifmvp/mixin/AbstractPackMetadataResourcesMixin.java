package klodovka.klaifmvp.mixin;

import java.io.IOException;
import net.minecraft.server.packs.AbstractPackMetadataResources;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractPackMetadataResources.class)
public abstract class AbstractPackMetadataResourcesMixin {

    @Shadow
    private ResourceMetadata metadata;

    @Inject(method = "getMetadataSection", at = @At("HEAD"), cancellable = true)
    private <T> void daamky$safeGetMetadataSection(MetadataSectionType<T> metadataSectionType, CallbackInfoReturnable<T> callback) throws IOException {
        if (metadataSectionType != null) {
            if (!"pack".equals(metadataSectionType.name())) {
                try {
                    if (this.metadata == null) {
                        this.metadata = AbstractPackMetadataResources.loadMetadata((PackMetadataResources) (Object) (Object) (Object) this);
                    }
                    if (this.metadata != null) {
                        try {
                            callback.setReturnValue(this.metadata.getSection(metadataSectionType).orElse(null));
                        } catch (Throwable failure) {
                            callback.setReturnValue(null);
                        }
                    }
                } catch (Throwable failure2) {
                    callback.setReturnValue(null);
                }
            }
        }
    }
}
