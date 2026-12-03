package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EntityRenderDispatcher.class)
public interface EntityGlowInvoker {

    @Invoker("submitForGlow")
    <S extends EntityRenderState> void submitForGlow(
        S var1, 
        CameraRenderState cameraRenderState, 
        double var3, 
        double var5, 
        double var7, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector);
}
