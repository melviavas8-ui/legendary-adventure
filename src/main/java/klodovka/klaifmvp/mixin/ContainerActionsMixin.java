package klodovka.klaifmvp.mixin;

import java.util.List;
import klodovka.klaifmvp.autobuy.AutoBuyConfig;
import klodovka.klaifmvp.autobuy.AutoBuyController;
import klodovka.klaifmvp.inventory.ChestQuickActions;
import klodovka.klaifmvp.inventory.ChestQuickActions.Action;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.AuctionHelperModule;
import klodovka.klaifmvp.module.impl.misc.AutoBuyModule;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.module.impl.misc.GodModeModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerActionsMixin extends Screen {

    private Button autobuyButton;

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void daamky$sellSlotHighlight(GuiGraphicsExtractor guiGraphicsExtractor, Slot slot, int var3, int var4, CallbackInfo callback) {
        if (AutoSellModule.isSlotHighlighted(slot)) {
            int var6 = slot.x;
            int var7 = slot.y;
            guiGraphicsExtractor.fill(var6, var7, var6 + 16, var7 + 16, 1614337126);
            guiGraphicsExtractor.fill(var6, var7, var6 + 16, var7 + 1, -10098553);
            guiGraphicsExtractor.fill(var6, var7 + 15, var6 + 16, var7 + 16, -10098553);
            guiGraphicsExtractor.fill(var6, var7, var6 + 1, var7 + 16, -10098553);
            guiGraphicsExtractor.fill(var6 + 15, var7, var6 + 16, var7 + 16, -10098553);
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"), cancellable = true)
    private void daamky$keepGodModeMenu(CallbackInfo callback) {
        if (GodModeModule.onInventoryClosing(this)) {
            callback.cancel();
        }
    }

    protected ContainerActionsMixin(Component text) {
        super(text);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addAuctionAutobuyButton(CallbackInfo callback) {
        this.autobuyButton = null;
        this.ensureAutobuyButton();
        this.addChestActionButtons();
    }

    private void addChestActionButtons() {
        if (((Object) this) instanceof ContainerScreen containerScreen) {
            if (ChestQuickActions.INSTANCE.consumePhysicalChestOpen(containerScreen)) {
                AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) (Object) (Object) this;
                byte var3 = 4;
                int var4 = Math.max(176, abstractContainerScreenAccessor.getImageWidth());
                int var5 = Math.min(110, Math.max(56, this.width - var4 - var3 - 8));
                int leftPos = abstractContainerScreenAccessor.getLeftPos();
                int var7 = leftPos + var4 + var3 + var5 + 2 - this.width;
                if (var7 > 0) {
                    leftPos = Math.max(2, leftPos - var7);
                }
                abstractContainerScreenAccessor.setLeftPos(leftPos);
                int var8 = leftPos + var4 + var3;
                int topPos = abstractContainerScreenAccessor.getTopPos();
                Button[] buttons = new Button[Action.values().length];
                for (Action action : Action.values()) {
                    Button button = Button.builder(Component.empty(), button2 -> ChestQuickActions.INSTANCE.toggle(containerScreen, action))
                        .bounds(var8, topPos + action.ordinal() * 24, var5, 20)
                        .build();
                    buttons[action.ordinal()] = button;
                    this.addRenderableWidget(button);
                }
                ChestQuickActions.INSTANCE.bindButtons(containerScreen, buttons);
            }
        }
    }

    private boolean isFunTimeAuction() {
        String var1 = AutoBuyConfig.cfg().server;
        if (var1 == null || !var1.equalsIgnoreCase("FunTime") && !var1.equalsIgnoreCase("SpookyTime")) {
            String string = this.getTitle().getString();
            if (string.contains(":")) {
                return true;
            } else {
                for (char var6 : string.toCharArray()) {
                    if (var6 >= '\ue000' && var6 <= '\uf8ff') {
                        return true;
                    }
                }
                return false;
            }
        } else {
            return true;
        }
    }

    private void ensureAutobuyButton() {
        if (this.autobuyButton == null) {
            AbstractContainerScreen abstractContainerScreen = (AbstractContainerScreen) (Object) (Object) this;
            if (AutoBuyController.isAuctionScreen(abstractContainerScreen)) {
                AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) (Object) (Object) this;
                byte var3 = 110;
                byte var4 = 20;
                int var5 = this.isFunTimeAuction() ? 56 : 24;
                int var6 = (this.width - var3) / 2;
                int var7 = Math.max(2, abstractContainerScreenAccessor.getTopPos() - var5);
                Button autobuyButton = Button.builder(autobuyButtonText(), button -> {
                    AutoBuyModule feature = ModuleManager.INSTANCE.getFeature(AutoBuyModule.class);
                    if (feature != null) {
                        feature.setEnabled(!feature.isEnabled());
                    } else {
                        AutoBuyConfig.cfg().enabled = !AutoBuyConfig.cfg().enabled;
                        AutoBuyConfig.save();
                    }
                    button.setMessage(autobuyButtonText());
                }).bounds(var6, var7, var3, var4).build();
                this.autobuyButton = autobuyButton;
                this.addRenderableWidget(autobuyButton);
            }
        }
    }

    private static Component autobuyButtonText() {
        return Component.literal("Autobuy: " + (AutoBuyConfig.cfg().enabled ? "§aON" : "§cOFF"));
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void renderAuctionRank(GuiGraphicsExtractor guiGraphicsExtractor, Slot slot, int var3, int var4, CallbackInfo callback) {
        if (slot != null) {
            if (slot.index == 0) {
                if (this.autobuyButton == null) {
                    this.ensureAutobuyButton();
                } else {
                    this.autobuyButton.setMessage(autobuyButtonText());
                    AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) (Object) (Object) this;
                    byte var7 = 110;
                    int var8 = this.isFunTimeAuction() ? 56 : 24;
                    int var9 = (this.width - var7) / 2;
                    int var10 = Math.max(2, abstractContainerScreenAccessor.getTopPos() - var8);
                    this.autobuyButton.setPosition(var9, var10);
                }
            }
            if (slot.hasItem()) {
                AbstractContainerScreen abstractContainerScreen = (AbstractContainerScreen) (Object) (Object) this;
                int var12 = AuctionHelperModule.slotOverlayColor(abstractContainerScreen, slot);
                if (var12 != 0) {
                    guiGraphicsExtractor.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, var12);
                }
            }
        }
    }

    @Inject(method = "getTooltipFromContainerItem", at = @At("RETURN"), cancellable = true)
    private void augmentAuctionTooltip(ItemStack stack, CallbackInfoReturnable<List<Component>> callback) {
        AbstractContainerScreen abstractContainerScreen = (AbstractContainerScreen) (Object) (Object) this;
        callback.setReturnValue(AuctionHelperModule.augmentTooltip(abstractContainerScreen, stack, (List<Component>) callback.getReturnValue()));
    }
}
