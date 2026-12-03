package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.texture.atlas.SpriteSource.Output;
import net.minecraft.client.renderer.texture.atlas.sources.DirectoryLister;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DirectoryLister.class)
public abstract class DirectoryListerMixin {

    @Shadow
    @Final
    private String sourcePath;

    @Shadow
    @Final
    private String idPrefix;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void daamky$safeRun(ResourceManager resourceManager, Output output, CallbackInfo callback) {
        callback.cancel();
        try {
            String var4 = this.sourcePath;
            String var5 = this.idPrefix;
            String var6 = null;
            if (var4 != null && var4.contains(":")) {
                int var7 = var4.indexOf(58);
                var6 = var4.substring(0, var7);
                var4 = var4.substring(var7 + 1);
            }
            if (var5 != null && var5.contains(":")) {
                var5 = var5.substring(var5.indexOf(58) + 1);
            }
            String var11 = var5 != null ? var5 : "";
            String var8 = var6;
            FileToIdConverter fileToIdConverter = new FileToIdConverter("textures/" + var4, ".png");
            fileToIdConverter.listMatchingResources(resourceManager).forEach((identifier, resource) -> {
                if (var8 == null || identifier.getNamespace().equalsIgnoreCase(var8)) {
                    output.add(fileToIdConverter.fileToId(identifier).withPrefix(var11), resource);
                }
            });
        } catch (Throwable failure) {
        }
    }
}
