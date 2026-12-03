package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityGroundMixin implements ItemEntityGroundAccessor {

    @Unique
    private boolean onGround;

    @Override
    public boolean isOnGround() {
        return this.onGround;
    }

    @Override
    public void setOnGround(boolean var1) {
    }
}
