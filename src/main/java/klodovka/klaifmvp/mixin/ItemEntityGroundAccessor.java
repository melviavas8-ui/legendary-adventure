package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemEntityRenderState.class)
public interface ItemEntityGroundAccessor {

    @Invoker("isOnGround")
    boolean isOnGround();

    @Invoker("setOnGround")
    void setOnGround(boolean var1);
}
