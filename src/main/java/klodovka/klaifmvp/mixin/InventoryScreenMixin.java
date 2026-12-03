package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.autosell.AutoSellInventoryScreen;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends Screen {

    protected InventoryScreenMixin(Component text) {
        super(text);
    }

    @WrapOperation(method = "containerTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;containerTick()V"))
    private void daamky$tickInitializedInventory(InventoryScreen inventoryScreen, Operation<Void> operation) {
        if (this.minecraft.player != null && !this.minecraft.player.hasInfiniteMaterials()) {
            operation.call(new Object[] { inventoryScreen });
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addDropAllButton(CallbackInfo callback) {
        if (!(((Object) this) instanceof AutoSellInventoryScreen)) {
            if (this.minecraft.gui.screen() == (Object) (Object) this) {
                AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) (Object) (Object) this;
                Button button = Button.builder(Component.literal(Translations.ui("Drop All")), button2 -> InventoryCleanup.toggle((InventoryScreen) (Object) (Object) this))
                    .bounds((this.width - 110) / 2, Math.max(4, abstractContainerScreenAccessor.getTopPos() - 24), 110, 20)
                    .build();
                this.addRenderableWidget(button);
                InventoryCleanup.bindButton(button);
            }
        }
    }
}
