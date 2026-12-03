package klodovka.klaifmvp.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.hrznstudio.emojiful.gui.EmojiSelectionGui", remap = false)
public abstract class EmojiSelectionGuiMixin {

    @Shadow(remap = false)
    private int selectionPointer;

    @Shadow(remap = false)
    private int categoryPointer;

    @Inject(method = "extractRenderState", at = @At("HEAD"), remap = false)
    private void daamky$clampEmptySelection(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        int var3, 
        float var4, 
        CallbackInfo callback) {
        this.selectionPointer = Math.max(0, this.selectionPointer);
        this.categoryPointer = Math.max(0, this.categoryPointer);
    }
}
