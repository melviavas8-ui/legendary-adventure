package klodovka.klaifmvp.module.impl.player;

import com.google.gson.JsonElement;
import java.util.EnumSet;
import java.util.Objects;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationOwner;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.inventory.BundleItemSearch;
import klodovka.klaifmvp.inventory.BundleItemSearch.Match;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

public final class ClickPearlModule extends Module implements AutomationOwner {

    private boolean releasePending;

    private int bypassTicks;

    private static final int HOTBAR_SIZE = 9;

    public final ModeSetting swapMode;

    public final MouseBindSetting key = this.register(new MouseBindSetting("Key", -1));

    private boolean throwQueued;

    private int findPearlContainerSlot(LocalPlayer player) {
        return InventoryClicks.findInventorySlot(player, stack -> this.canThrowPearl(player, stack));
    }

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    @Subscribe(priority = 900)
    public void onTick(GameTickEvent event) {
        if (this.releasePending && !InventoryActionManager.isBusy()) {
            this.releasePending = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
        boolean var2 = this.swapMode.is("Обход");
        if (var2 && (this.throwQueued || this.releasePending || InventoryActionManager.isBusy())) {
            this.stopMovement(event.getClient().player);
        }
        if (this.throwQueued || this.releasePending) {
            this.applyPearlRotation(event.getClient().player);
        }
        if (this.throwQueued) {
            if (var2 && this.bypassTicks > 0) {
                this.bypassTicks--;
            } else {
                this.throwQueued = false;
                boolean releasePending = false;
                boolean var11 = false;
                label177: {
                    label197: {
                        label198: {
                            label199: {
                                try {
                                    var11 = true;
                                    Minecraft client = event.getClient();
                                    LocalPlayer player = client.player;
                                    if (player == null) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (client.level == null) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (client.gameMode == null) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (client.gui.screen() != null) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (InventoryActionManager.isBusy()) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (GuiMoveModule.isClickPipelineBusy()) {
                                        var11 = false;
                                        break label177;
                                    }
                                    if (this.canThrowPearl(player, player.getMainHandItem())) {
                                        this.throwFromMainHand(client, player);
                                        var11 = false;
                                        break label197;
                                    }
                                    int pearlHotbarSlot = this.findPearlHotbarSlot(player);
                                    if (pearlHotbarSlot != -1) {
                                        releasePending = InventoryActionManager.useHotbarSlot(pearlHotbarSlot);
                                        this.releasePending = releasePending;
                                        var11 = false;
                                        break label198;
                                    }
                                    int pearlContainerSlot = this.findPearlContainerSlot(player);
                                    if (pearlContainerSlot != -1) {
                                        InventoryActionManager.useFromSlot(pearlContainerSlot, () -> client.player == player && 
                                            this.canThrowPearl(player, player.getMainHandItem()));
                                        releasePending = InventoryActionManager.isBusy();
                                        this.releasePending = releasePending;
                                        var11 = false;
                                        break label199;
                                    }
                                    BundlePearl pearlBundle = this.findPearlBundle(player);
                                    if (pearlBundle != null) {
                                        releasePending = InventoryActionManager.useFromBundle(pearlBundle.slot(), pearlBundle.index(), false, () -> client.player == player && 
                                            this.canThrowPearl(player, player.getMainHandItem()));
                                        this.releasePending = releasePending;
                                        if (!releasePending) {
                                            ChatMessages.error("Для жемчуга из мешка освободите один слот инвентаря и курсор.");
                                            var11 = false;
                                        } else {
                                            var11 = false;
                                        }
                                    } else {
                                        var11 = false;
                                    }
                                } finally {
                                    if (var11) {
                                        if (!releasePending) {
                                            AutomationCoordinator.INSTANCE.release(this);
                                        }
                                    }
                                }
                                if (!releasePending) {
                                    AutomationCoordinator.INSTANCE.release(this);
                                }
                                return;
                            }
                            if (!releasePending) {
                                AutomationCoordinator.INSTANCE.release(this);
                            }
                            return;
                        }
                        if (!releasePending) {
                            AutomationCoordinator.INSTANCE.release(this);
                        }
                        return;
                    }
                    AutomationCoordinator.INSTANCE.release(this);
                    return;
                }
                AutomationCoordinator.INSTANCE.release(this);
            }
        }
    }

    private boolean queueThrow() {
        Minecraft client = Minecraft.getInstance();
        if (!this.throwQueued && 
            !this.releasePending && 
            !InventoryActionManager.isBusy() && 
            !GuiMoveModule.isClickPipelineBusy() && 
            client.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            client.player != null && 
            client.level != null && 
            this.hasAvailablePearl(client.player) && 
            AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.EMERGENCY, EnumSet.of(AutomationResource.INVENTORY, AutomationResource.ROTATION))) {
            this.throwQueued = true;
            this.bypassTicks = this.swapMode.is("Обход") ? 2 : 0;
            return true;
        } else {
            return false;
        }
    }

    @Subscribe(priority = 500)
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (this.key.matches(event.getKey()) && this.handleThrowBind(event.getAction())) {
            event.cancel();
        }
    }

    private void stopMovement(LocalPlayer player) {
        if (player != null) {
            player.setSprinting(false);
        }
    }

    private boolean canThrowPearl(LocalPlayer player, ItemStack stack) {
        return stack.is(Items.ENDER_PEARL) && !player.getCooldowns().isOnCooldown(stack);
    }

    private void throwFromMainHand(Minecraft client, LocalPlayer player) {
        this.applyPearlRotation(player);
        client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    public static boolean isRotationOverrideActive() {
        return false;
    }

    @Subscribe(priority = 500)
    public void onMouseInput(MouseButtonInputEvent event) {
        if (this.key.matchesMouse(event.getButton()) && this.handleThrowBind(event.getAction())) {
            event.cancel();
        }
    }

    private boolean hasAvailablePearl(LocalPlayer player) {
        return this.findPearlHotbarSlot(player) != -1 || this.findPearlContainerSlot(player) != -1 || this.findPearlBundle(player) != null;
    }

    private int findPearlHotbarSlot(LocalPlayer player) {
        for (int index = 0; index < 9; index++) {
            if (this.canThrowPearl(player, player.getInventory().getItem(index))) {
                return index;
            }
        }
        return -1;
    }

    private boolean handleThrowBind(int var1) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null && client.gui.screen() == null && !ClickGuiManager.isOpen()) {
            if (var1 == 1) {
                this.queueThrow();
            }
            return true;
        } else {
            return false;
        }
    }

    public static boolean isFastSwapActive() {
        ClickPearlModule enabled = ModuleManager.INSTANCE.getEnabled(ClickPearlModule.class);
        return enabled != null && enabled.swapMode.is("Быстрый") && (enabled.throwQueued || enabled.releasePending);
    }

    @Override
    public void onDisable() {
        this.throwQueued = false;
        this.releasePending = false;
        this.bypassTicks = 0;
        AutomationCoordinator.INSTANCE.release(this);
    }

    public ClickPearlModule() {
        super("ClickPearl", "Quickly throws an ender pearl", ModuleCategory.PLAYER, -1);
        this.swapMode = this.register(new ModeSetting("Режим свапа", "Быстрый", "Быстрый", "Обход") {

            {
                Objects.requireNonNull(ClickPearlModule.this);
            }

            @Override
            public String readValue(JsonElement element) {
                String asString = element.getAsString();
                if (!"Обычный".equalsIgnoreCase(asString) && !"Быстрый".equalsIgnoreCase(asString)) {
                    return "Обход".equalsIgnoreCase(asString) ? "Обход" : super.readValue(element);
                } else {
                    return "Быстрый";
                }
            }
        });
    }

    @Override
    public void onAutomationRevoked(RevocationReason revocationReason) {
        this.throwQueued = false;
        this.releasePending = false;
        this.bypassTicks = 0;
    }

    private void applyPearlRotation(LocalPlayer player) {
    }

    private BundlePearl findPearlBundle(LocalPlayer player) {
        for (int index = 9; index < 45; index++) {
            Match match = BundleItemSearch.find(player.inventoryMenu.getSlot(index).getItem(), stack -> this.canThrowPearl(player, stack));
            if (match != null) {
                return new BundlePearl(index, match.index());
            }
        }
        return null;
    }

    record BundlePearl(int slot, int index) {
    }
}
