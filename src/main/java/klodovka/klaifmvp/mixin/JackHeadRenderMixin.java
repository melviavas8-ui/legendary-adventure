package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.render.JackHeadRenderItem;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public class JackHeadRenderMixin {

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack daamky$renderWornJackHeadAsPumpkin(ItemStack stack) {
        return JackHeadRenderItem.visibleStack(stack);
    }
}
