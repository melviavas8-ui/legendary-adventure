package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.player.AutoToolModule;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class AutoToolHandItemMixin {

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack showOriginalAutoToolItem(ItemStack stack) {
        if (BotManager.INSTANCE.background()) {
            return stack;
        } else {
            AutoToolModule enabled = ModuleManager.INSTANCE.getEnabled(AutoToolModule.class);
            if (enabled == null) {
                return stack;
            } else {
                ItemStack stack2 = enabled.firstPersonVisibleItem();
                return stack2 == null ? stack : stack2;
            }
        }
    }
}
