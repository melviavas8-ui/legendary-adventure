package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.Blaze3D;
import java.net.URI;
import java.nio.file.Path;
import klodovka.klaifmvp.util.UnhookState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Blaze3D.class)
public abstract class Blaze3DMixin {

    @ModifyVariable(method = "openPath", at = @At("HEAD"), argsOnly = true)
    private static Path daamky$packFolder(Path path) {
        return UnhookState.folderToOpen(path);
    }

    @ModifyVariable(method = "openUri", at = @At("HEAD"), argsOnly = true)
    private static URI daamky$packFolderUri(URI uRI) {
        return UnhookState.folderUriToOpen(uRI);
    }
}
