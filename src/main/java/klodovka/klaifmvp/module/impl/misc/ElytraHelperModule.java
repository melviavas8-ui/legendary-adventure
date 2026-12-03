package klodovka.klaifmvp.module.impl.misc;

import com.google.gson.JsonElement;
import java.util.Objects;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.util.ProtocolVersion;
import klodovka.klaifmvp.util.ProtocolVersion.Version;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

public final class ElytraHelperModule extends Module implements MinecraftAccess {

    private int rememberedChestplateSlot;

    public final BooleanSetting removeOnLand;

    public final ModeSetting autoFlyMode;

    private int pendingArmorTo;

    private int fallFlyingTicks;

    private boolean fireworkUsed;

    private int airborneTicks;

    public final BooleanSetting notifications;

    public final MouseBindSetting fireworkKey;

    private boolean modernLaunchAttempted;

    private static final int CHEST_ARMOR_SLOT = 6;

    public final ModeSetting swapMode;

    private int pendingArmorFrom;

    private int freezeTicks;

    private boolean protocolWarningShown;

    public final BooleanSetting legitUse;

    public final MouseBindSetting swapKey = this.register(new MouseBindSetting("Кнопка свапа", -1));

    private boolean wasInElytraFlight;

    private static final int MODERN_FIREWORK_DELAY_TICKS = 3;

    public final BooleanSetting useFirework;

    public final BooleanSetting autoFly;

    private boolean modernJumpReleased;

    private static final int BYPASS_STILL_TICKS = 2;

    private boolean wasOnGround;

    private boolean useFireworkFromInventory() {
        LocalPlayer player = this.player();
        if (player != null && 
            player.isFallFlying() && 
            player.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA) && 
            !InventoryActionManager.isBusy()) {
            int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.FIREWORK_ROCKET));
            if (playerMenuSlot == -1) {
                return false;
            } else if (!this.legitUse.getValue()) {
                return this.useFireworkPacket(player, playerMenuSlot);
            } else {
                InventoryActionManager.useFromSlot(playerMenuSlot, () -> {
                    LocalPlayer player2 = this.player();
                    return player2 != null && player2.isFallFlying() && player2.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
                });
                return InventoryActionManager.isBusy();
            }
        } else {
            return false;
        }
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (event.getAction() == 1 && MinecraftAccess.mc.gui.screen() == null) {
            if (this.swapKey.matches(event.getKey())) {
                this.requestSwap();
                event.cancel();
            } else if (this.fireworkKey.matches(event.getKey()) && this.useFireworkFromInventory()) {
                event.cancel();
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player != null && event.getClient().level != null) {
            if (this.pendingArmorFrom != -1 && !InventoryActionManager.isBusy()) {
                if (this.freezeTicks > 0) {
                    this.freezeTicks--;
                    player.setSprinting(false);
                }
                if (this.freezeTicks <= 0) {
                    int var3 = this.pendingArmorFrom;
                    int var4 = this.pendingArmorTo;
                    this.pendingArmorFrom = -1;
                    this.pendingArmorTo = -1;
                    if (!AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
                        this.moveStackDance(player, var3, var4);
                    }
                }
            }
            boolean var6 = this.autoFly.getValue() && this.hasTakeoffProtocol();
            if (this.autoFly.getValue() && !var6) {
                this.modernJumpReleased = false;
                this.modernLaunchAttempted = false;
                if (!this.protocolWarningShown) {
                    String var7 = this.autoFlyMode.is("1.17.1") ? "1.16.5 или 1.17.1" : "1.21 или новее";
                    ChatMessages.error("Автовзлёт: требуется протокол " + var7 + (ProtocolVersion.isViaFabricPlusLoaded() ? ". Выберите его в ViaFabricPlus и переподключитесь к серверу." : ". Для старых протоколов установите ViaFabricPlus."));
                    this.protocolWarningShown = true;
                }
            } else {
                this.protocolWarningShown = false;
            }
            if (player.onGround()) {
                this.airborneTicks = 0;
                if (var6 && this.autoFlyMode.is("1.21")) {
                    this.fireworkUsed = false;
                }
            } else {
                this.airborneTicks++;
            }
            if (player.isFallFlying()) {
                this.fallFlyingTicks++;
                this.wasInElytraFlight = true;
                if (var6 && 
                    this.useFirework.getValue() && 
                    !this.fireworkUsed && 
                    (this.autoFlyMode.is("1.17.1") || 
                    this.fallFlyingTicks >= 3)) {
                    this.fireworkUsed = this.useFireworkFromInventory();
                }
            } else {
                this.fallFlyingTicks = 0;
            }
            if (this.removeOnLand.getValue() && 
                player.onGround() && 
                !this.wasOnGround && 
                this.wasInElytraFlight && 
                player.getItemBySlot(EquipmentSlot.CHEST)
                .is(Items.ELYTRA)) {
                int rememberedChestplateSlot = this.getRememberedChestplateSlot(player);
                if (rememberedChestplateSlot != -1) {
                    this.queueArmorMove(rememberedChestplateSlot, 6);
                } else {
                    int emptySlot = findEmptySlot(player);
                    if (emptySlot != -1) {
                        this.queueArmorMove(6, emptySlot);
                    }
                }
                this.wasInElytraFlight = false;
            }
            this.wasOnGround = player.onGround();
            if (var6 && 
                this.autoFlyMode.is("1.17.1") && 
                isUsableElytra(player.getItemBySlot(EquipmentSlot.CHEST)) && 
                !player.isFallFlying() && 
                !player.onGround()) {
                player.startFallFlying();
                player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
                this.wasInElytraFlight = true;
            } else if (player.onGround() && 
                var6 && 
                this.autoFlyMode.is("1.17.1") && 
                player.getItemBySlot(EquipmentSlot.CHEST)
                .is(Items.ELYTRA)) {
                player.jumpFromGround();
                this.fireworkUsed = false;
            }
        } else {
            this.pendingArmorFrom = -1;
            this.pendingArmorTo = -1;
            this.freezeTicks = 0;
            this.airborneTicks = 0;
            this.fallFlyingTicks = 0;
            this.modernJumpReleased = false;
            this.modernLaunchAttempted = false;
            this.protocolWarningShown = false;
        }
    }

    private boolean hasTakeoffProtocol() {
        Version version = ProtocolVersion.currentVersion();
        return version != null && (this.autoFlyMode.is("1.17.1") ? version.legacyFlight() : version.modernFlight());
    }

    private void requestSwap() {
        LocalPlayer player = this.player();
        if (player != null && 
            !InventoryActionManager.isBusy() && 
            this.pendingArmorFrom == -1 && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
            int rememberedChestplateSlot;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                rememberedChestplateSlot = this.getRememberedChestplateSlot(player);
            } else {
                rememberedChestplateSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.ELYTRA));
            }
            if (rememberedChestplateSlot != -1) {
                if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                    this.rememberedChestplateSlot = rememberedChestplateSlot;
                }
                this.queueArmorMove(rememberedChestplateSlot, 6);
            }
        }
    }

    private static int findEmptySlot(LocalPlayer player) {
        for (int index = 9; index < 45; index++) {
            if (player.inventoryMenu.getSlot(index).getItem().isEmpty()) {
                return index;
            }
        }
        return -1;
    }

    private static boolean isChestplateSlot(LocalPlayer player, int var1) {
        return var1 >= 0 && player.inventoryMenu.isValidSlotIndex(var1) && isChestplate(player.inventoryMenu.getSlot(var1).getItem());
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && MinecraftAccess.mc.gui.screen() == null) {
            if (this.swapKey.matchesMouse(event.getButton())) {
                this.requestSwap();
                event.cancel();
            } else if (this.fireworkKey.matchesMouse(event.getButton()) && this.useFireworkFromInventory()) {
                event.cancel();
            }
        }
    }

    private void moveStackDance(LocalPlayer player, int var2, int var3) {
        if (player.containerMenu == player.inventoryMenu && 
            mc.gameMode != null && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            player.inventoryMenu.isValidSlotIndex(var2) && 
            player.inventoryMenu.isValidSlotIndex(var3) && 
            !player.inventoryMenu.getSlot(var2)
            .getItem()
            .isEmpty()) {
            ItemStack stack = player.getItemBySlot(EquipmentSlot.CHEST).copy();
            this.clickSlot(player, var2);
            if (!player.inventoryMenu.getCarried().isEmpty()) {
                this.clickSlot(player, var3);
                if (!player.inventoryMenu.getCarried().isEmpty()) {
                    this.clickSlot(player, var2);
                }
                ItemStack itemBySlot = player.getItemBySlot(EquipmentSlot.CHEST);
                if (this.notifications.getValue() && player.inventoryMenu.getCarried().isEmpty() && !ItemStack.matches(stack, itemBySlot)) {
                    NotificationsHud.item(itemBySlot);
                }
            }
        }
    }

    public boolean useFireworkPacketForFlight() {
        LocalPlayer player = this.player();
        if (player != null && 
            player.isFallFlying() && 
            player.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA) && 
            !InventoryActionManager.isBusy()) {
            int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.FIREWORK_ROCKET));
            return playerMenuSlot != -1 && this.useFireworkPacket(player, playerMenuSlot);
        } else {
            return false;
        }
    }

    @Subscribe(priority = -100)
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.isEnabled()) {
            if (!this.swapMode.is("Обход") || this.freezeTicks <= 0 && this.pendingArmorFrom == -1) {
                if (this.autoFly.getValue() && this.autoFlyMode.is("1.21") && this.hasTakeoffProtocol()) {
                    LocalPlayer player = this.player();
                    if (player != null && 
                        mc.gui.screen() == null && 
                        isUsableElytra(player.getItemBySlot(EquipmentSlot.CHEST)) && 
                        !player.isPassenger() && 
                        !player.getAbilities().flying && 
                        !player.onClimbable() && 
                        !player.isInWater() && 
                        !player.isInLava()) {
                        if (player.onGround()) {
                            this.modernJumpReleased = false;
                            this.modernLaunchAttempted = false;
                            event.setJump(true);
                        } else if (!player.isFallFlying()) {
                            if (this.modernJumpReleased && !this.modernLaunchAttempted && this.airborneTicks >= 2) {
                                event.setJump(true);
                                this.modernLaunchAttempted = true;
                            } else {
                                event.setJump(false);
                                this.modernJumpReleased = true;
                            }
                        }
                    } else {
                        this.modernJumpReleased = false;
                        this.modernLaunchAttempted = false;
                    }
                } else {
                    this.modernJumpReleased = false;
                    this.modernLaunchAttempted = false;
                }
            } else {
                event.clearMovement(false, false);
            }
        }
    }

    @Override
    public void onDisable() {
        this.pendingArmorFrom = -1;
        this.pendingArmorTo = -1;
        this.freezeTicks = 0;
        this.airborneTicks = 0;
        this.fallFlyingTicks = 0;
        this.modernJumpReleased = false;
        this.modernLaunchAttempted = false;
        this.fireworkUsed = false;
        this.protocolWarningShown = false;
    }

    private static boolean isUsableElytra(ItemStack stack) {
        return stack.is(Items.ELYTRA) && stack.getDamageValue() < stack.getMaxDamage() - 1;
    }

    private static boolean isChestplate(ItemStack stack) {
        if (!stack.isEmpty() && !stack.is(Items.ELYTRA)) {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            return equippable != null && equippable.slot() == EquipmentSlot.CHEST;
        } else {
            return false;
        }
    }

    public boolean useFireworkForFlight() {
        return this.useFireworkFromInventory();
    }

    private void queueArmorMove(int pendingArmorFrom, int pendingArmorTo) {
        this.pendingArmorFrom = pendingArmorFrom;
        this.pendingArmorTo = pendingArmorTo;
        this.freezeTicks = this.swapMode.is("Обход") ? 2 : 0;
    }

    private int getRememberedChestplateSlot(LocalPlayer player) {
        if (isChestplateSlot(player, this.rememberedChestplateSlot)) {
            return this.rememberedChestplateSlot;
        } else {
            int rememberedChestplateSlot = InventoryClicks.findPlayerMenuSlot(player, ElytraHelperModule::isChestplate);
            if (rememberedChestplateSlot != -1) {
                this.rememberedChestplateSlot = rememberedChestplateSlot;
                return rememberedChestplateSlot;
            } else {
                return -1;
            }
        }
    }

    public ElytraHelperModule() {
        super("ElytraHelper", "Быстрый свап элитры и нагрудника, автовзлёт", ModuleCategory.MISC, -1);
        this.removeOnLand = this.register(new BooleanSetting("Снимать элитры при приземлении", false));
        this.fireworkKey = this.register(new MouseBindSetting("Кнопка фейера", -1));
        this.legitUse = this.register(new BooleanSetting("Легитно использовать", true));
        this.autoFly = this.register(new BooleanSetting("Автовзлёт", false));
        this.autoFlyMode = this.register(new ModeSetting("Режим автовзлёта", "1.17.1", "1.17.1", "1.21").visibleWhen(this.autoFly::getValue));
        this.useFirework = this.register(new BooleanSetting("Феерверк при взлёте", false).visibleWhen(this.autoFly::getValue));
        this.swapMode = this.register(new ModeSetting("Режим свапа", "Быстрый", "Быстрый", "Обход") {

            @Override
            public String readValue(JsonElement element) {
                String asString = element.getAsString();
                if ("Обычный".equalsIgnoreCase(asString) || "Быстрый".equalsIgnoreCase(asString)) {
                    return "Быстрый";
                } else {
                    return !"Обход".equalsIgnoreCase(asString) && !"Обход".equalsIgnoreCase(asString) ? super.readValue(element) : "Обход";
                }
            }

            {
                Objects.requireNonNull(ElytraHelperModule.this);
            }
        });
        this.notifications = this.register(new BooleanSetting("Notifications", true));
        this.pendingArmorFrom = -1;
        this.pendingArmorTo = -1;
        this.freezeTicks = 0;
        this.rememberedChestplateSlot = -1;
    }

    private boolean useFireworkPacket(LocalPlayer player, int var2) {
        if (mc.level != null && 
            mc.gameMode != null && 
            player.connection != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !InventoryActionManager.isToolSwapInProgress() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            this.pendingArmorFrom == -1 && 
            !GuiMoveModule.isClickPipelineBusy() && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            GameModeBlockAccessor gameModeBlockAccessor = (GameModeBlockAccessor) mc.gameMode;
            gameModeBlockAccessor.daamky$syncCarriedItem();
            if (var2 >= 36 && var2 < 45) {
                int var5 = var2 - 36;
                if (var5 != selectedSlot) {
                    player.connection.send(new ServerboundSetCarriedItemPacket(var5));
                }
                try {
                    gameModeBlockAccessor.daamky$startPrediction(mc.level, var1x -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var1x, player.getYRot(), player.getXRot()));
                } finally {
                    if (var5 != selectedSlot) {
                        player.connection.send(new ServerboundSetCarriedItemPacket(selectedSlot));
                    }
                }
            } else {
                InventoryClickCoordinator.click(
                    mc.gameMode, 
                    player.inventoryMenu.containerId, 
                    var2, 
                    selectedSlot, 
                    ContainerInput.SWAP, 
                    player);
                try {
                    gameModeBlockAccessor.daamky$startPrediction(mc.level, var1x -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var1x, player.getYRot(), player.getXRot()));
                } finally {
                    InventoryClickCoordinator.click(
                        mc.gameMode, 
                        player.inventoryMenu.containerId, 
                        var2, 
                        selectedSlot, 
                        ContainerInput.SWAP, 
                        player);
                }
            }
            return true;
        } else {
            return false;
        }
    }

    private void clickSlot(LocalPlayer player, int var2) {
        InventoryClickCoordinator.pickup(mc.gameMode, player.inventoryMenu.containerId, var2, 0, ContainerInput.PICKUP, player);
    }
}
