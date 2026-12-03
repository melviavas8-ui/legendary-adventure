package klodovka.klaifmvp.module.impl.misc;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.mixin.BossHealthEventsAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleEnableException;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.util.time.MillisecondTimer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class GodModeModule extends Module {

    private Stage stage;

    private Packet<?> menuPulse;

    private final MillisecondTimer recoveryDelay;

    private AbstractContainerMenu endMenu;

    private boolean pvpClicking;

    private int endSlot;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "ReallyWorld", "ReallyWorld"));

    private boolean inventoryDragging;

    private boolean menuHidden;

    private AbstractContainerMenu rootMenu;

    private int inventoryPauseTicks;

    private boolean userInterfaceOpen;

    private boolean pausedForInventoryTick;

    private boolean attackPulseThisTick;

    private boolean inventoryClickInProgress;

    private final MillisecondTimer warpDelay = new MillisecondTimer();

    private boolean recoveringMenu;

    public GodModeModule() {
        super("GodMode", "Runs the ReallyWorld warp menu sequence", ModuleCategory.MISC, -1);
        this.recoveryDelay = new MillisecondTimer();
        this.stage = Stage.ROOT;
        this.endSlot = -1;
    }

    public static boolean prepareInventoryCrafting(int var0) {
        GodModeModule enabled = ModuleManager.INSTANCE.getEnabled(GodModeModule.class);
        Minecraft client = Minecraft.getInstance();
        return enabled != null && 
            client.gui.screen() instanceof InventoryScreen && 
            enabled.ownsEndMenu(client) && 
            var0 == client.player.inventoryMenu.containerId ? enabled.releaseForInventoryClick(client, client.gameMode::handleContainerInput) : true;
    }

    private boolean shiftEquipsArmor(Player player, int var2) {
        ItemStack item = player.inventoryMenu.getSlot(var2).getItem();
        if (item.isEmpty()) {
            return false;
        } else {
            EquipmentSlot equipmentSlotForItem = player.getEquipmentSlotForItem(item);
            return equipmentSlotForItem.getType() == Type.HUMANOID_ARMOR ? !player.inventoryMenu.getSlot(8 - equipmentSlotForItem.getIndex())
                .hasItem() : equipmentSlotForItem == EquipmentSlot.OFFHAND && 
                !player.inventoryMenu.getSlot(45)
                .hasItem();
        }
    }

    private static boolean isPvpBossBarActive(Minecraft client) {
        if (client.gui.hud == null) {
            return false;
        } else {
            BossHealthEventsAccessor bossOverlay = (BossHealthEventsAccessor) client.gui.hud.getBossOverlay();
            for (LerpingBossEvent event : bossOverlay.blade$getEvents().values()) {
                String var4 = AuctionText.normalize(event.getName().getString());
                if ((var4.contains("пвп") || 
                    var4.contains("pvp") || 
                    var4.contains("режим боя")) && 
                    !var4.contains("не актив") && 
                    !var4.contains("неактив") && 
                    !var4.contains("закончил") && 
                    !var4.contains("заверш") && 
                    !var4.contains("выключ") && 
                    !var4.contains("отключ") && 
                    !var4.contains("inactive") && 
                    !var4.contains("disabled") && 
                    !var4.contains("ended")) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean onScreenOpening(Screen screen) {
        GodModeModule enabled = ModuleManager.INSTANCE.getEnabled(GodModeModule.class);
        if (enabled != null && screen != null) {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) {
                return false;
            } else if (screen instanceof InventoryScreen && enabled.ownsEndMenu(client)) {
                client.player.inventoryMenu.setCarried(enabled.endMenu.getCarried());
                return false;
            } else if (enabled.userInterfaceOpen && 
                (client.gui.screen() instanceof InventoryScreen || 
                client.gui.screen() instanceof CreativeModeInventoryScreen) && 
                !(screen instanceof CreativeModeInventoryScreen) && 
                screen instanceof AbstractContainerScreen abstractContainerScreen && 
                abstractContainerScreen.getMenu() != client.player.inventoryMenu) {
                enabled.releaseHiddenMenu(client, true);
                return true;
            } else {
                if (screen instanceof InventoryScreen || 
                    screen instanceof CreativeModeInventoryScreen || 
                    enabled.stage == Stage.READY && 
                    screen instanceof AbstractContainerScreen abstractContainerScreen2 && 
                    abstractContainerScreen2.getMenu() != enabled.endMenu) {
                    enabled.releaseHiddenMenu(Minecraft.getInstance(), screen instanceof InventoryScreen || 
                        screen instanceof CreativeModeInventoryScreen);
                    enabled.resetState();
                    enabled.userInterfaceOpen = true;
                }
                return false;
            }
        } else {
            return false;
        }
    }

    private void recoverMenu(Minecraft client) {
        if (this.recoveryDelay.finished(250L)) {
            this.sendWarpCommand(client, true);
        }
    }

    private boolean releaseForInventoryClick(Minecraft client, InventoryClick inventoryClick) {
        int var3 = -1;
        if (!this.endMenu.getCarried().isEmpty()) {
            for (int index = 9; index <= 44; index++) {
                if (client.player.inventoryMenu.getSlot(index).getItem().isEmpty()) {
                    var3 = index;
                    break;
                }
            }
            if (var3 < 0) {
                ChatMessages.info(Translations.localized("GodMode: free an inventory slot or put down the carried item", "GodMode: освободите слот инвентаря или положите предмет с курсора"));
                return false;
            }
            inventoryClick.click(this.endMenu.containerId, menuSlots(this.endMenu) + var3 - 9, 0, ContainerInput.PICKUP, client.player);
        }
        this.releaseHiddenMenu(client, false);
        this.resetState();
        this.userInterfaceOpen = true;
        if (var3 >= 0) {
            inventoryClick.click(client.player.inventoryMenu.containerId, var3, 0, ContainerInput.PICKUP, client.player);
        }
        return true;
    }

    public static boolean isManagedInventoryPacket(Packet<?> packet) {
        GodModeModule enabled = ModuleManager.INSTANCE.getEnabled(GodModeModule.class);
        return packet != null && 
            enabled != null && 
            (packet == enabled.menuPulse || 
            enabled.inventoryClickInProgress && 
            packet instanceof ServerboundContainerClickPacket);
    }

    private void sendWarpCommand(Minecraft client) {
        this.sendWarpCommand(client, false);
    }

    // $VF: Removed empty exception range
    private boolean clickSlot(Minecraft client, AbstractContainerMenu abstractContainerMenu, int var3) {
        if (abstractContainerMenu != null && 
            abstractContainerMenu == client.player.containerMenu && 
            abstractContainerMenu != client.player.inventoryMenu && 
            var3 >= 0 && 
            var3 < menuSlots(abstractContainerMenu)) {
            HashedStack hashedStack = abstractContainerMenu.getCarried()
                .isEmpty() ? HashedStack.EMPTY : HashedStack.create(abstractContainerMenu.getCarried(), client.player.connection.decoratedHashOpsGenenerator());
            this.menuPulse = new ServerboundContainerClickPacket(
                abstractContainerMenu.containerId, 
                abstractContainerMenu.getStateId(), 
                (short) var3, 
                (byte) 0, 
                ContainerInput.QUICK_MOVE, 
                Int2ObjectMaps.emptyMap(), 
                hashedStack);
            try {
                client.player.connection.send(this.menuPulse);
            } finally {
                this.menuPulse = null;
            }
            return true;
        } else {
            return false;
        }
    }

    // $VF: Removed empty exception range
    public static boolean handleInventoryClick(
        int var0, 
        int var1, 
        int var2, 
        ContainerInput containerInput, 
        Player player, 
        InventoryClick inventoryClick) {
        GodModeModule enabled = ModuleManager.INSTANCE.getEnabled(GodModeModule.class);
        Minecraft client = Minecraft.getInstance();
        if (enabled != null && 
            player == client.player && 
            client.gui.screen() instanceof InventoryScreen && 
            var0 == player.inventoryMenu.containerId && 
            enabled.ownsEndMenu(client)) {
            enabled.inventoryPauseTicks = 2;
            enabled.pausedForInventoryTick = true;
            if (containerInput == ContainerInput.QUICK_CRAFT) {
                enabled.inventoryDragging = (var2 & 3) != 2;
            } else {
                enabled.inventoryDragging = false;
            }
            enabled.inventoryClickInProgress = true;
            try {
                int var8 = menuSlots(enabled.endMenu);
                if ((var1 >= 9 && 
                    var1 <= 44 || 
                    var1 == -999) && 
                    containerInput != ContainerInput.CLONE && 
                    (containerInput != ContainerInput.PICKUP_ALL || 
                    !enabled.hasMatchingMenuIcon()) && 
                    (containerInput != ContainerInput.QUICK_MOVE || 
                    var1 < 9 || 
                    !enabled.shiftEquipsArmor(player, var1))) {
                    if (containerInput == ContainerInput.QUICK_MOVE && var1 >= 9) {
                        enabled.shiftInventoryStack(client, var1, inventoryClick);
                    } else {
                        inventoryClick.click(
                            enabled.endMenu.containerId, 
                            var1 == -999 ? var1 : var8 + var1 - 9, 
                            var2, 
                            containerInput, 
                            player);
                    }
                    player.inventoryMenu.setCarried(enabled.endMenu.getCarried());
                } else if (enabled.releaseForInventoryClick(client, inventoryClick)) {
                    inventoryClick.click(var0, var1, var2, containerInput, player);
                }
            } finally {
                enabled.inventoryClickInProgress = false;
            }
            return true;
        } else {
            return false;
        }
    }

    private void pulse(Minecraft client) {
        if (this.clickSlot(client, this.endMenu, this.endSlot) && !this.pvpClicking) {
            ChatMessages.info(Translations.localized("GodMode: PvP detected, repeating End clicks", "GodMode: ПВП обнаружен, повторяю нажатия на End"));
            this.pvpClicking = true;
        }
    }

    public static boolean shouldHideChat(Component text) {
        if (text != null && ModuleManager.INSTANCE.getEnabled(GodModeModule.class) != null) {
            String var1 = AuctionText.normalize(text.getString());
            return var1.equals("антирелог вы не можете телепортироваться в pvp режиме") || 
                var1.equals("антирелог вы не можете телепортироваться в пвп режиме") || 
                var1.equals("варпы вы успешно телепортированы на варп end");
        } else {
            return false;
        }
    }

    public static boolean onInventoryClosing(Screen screen) {
        GodModeModule enabled = ModuleManager.INSTANCE.getEnabled(GodModeModule.class);
        Minecraft client = Minecraft.getInstance();
        if (screen instanceof InventoryScreen && enabled != null && enabled.ownsEndMenu(client)) {
            enabled.inventoryDragging = false;
            if (!enabled.endMenu.getCarried().isEmpty()) {
                enabled.releaseHiddenMenu(client, false);
                enabled.resetState();
                enabled.userInterfaceOpen = true;
            }
            client.gui.setScreen(null);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void onDisable() {
        Minecraft client = Minecraft.getInstance();
        boolean var2 = client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            (abstractContainerScreen.getMenu() == this.endMenu || 
            abstractContainerScreen.getMenu() == this.rootMenu);
        this.releaseHiddenMenu(client, false);
        if (var2) {
            client.gui.setScreen(null);
        }
        this.resetState();
    }

    @Override
    public void onEnable() {
        this.resetState();
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null && client.gameMode != null && client.player.connection != null) {
            if (client.gui.screen() instanceof AbstractContainerScreen) {
                this.userInterfaceOpen = true;
            } else {
                this.sendWarpCommand(client);
            }
        } else {
            throw new ModuleEnableException(Translations.localized("Join a server to use GodMode", "Для использования GodMode зайдите на сервер"));
        }
    }

    private void releaseHiddenMenu(Minecraft client, boolean var2) {
        if (client.player != null && client.player.connection != null) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            if (abstractContainerMenu != null && abstractContainerMenu != client.player.inventoryMenu) {
                if (var2 || abstractContainerMenu == this.endMenu || abstractContainerMenu == this.rootMenu) {
                    client.player.connection.send(new ServerboundContainerClosePacket(abstractContainerMenu.containerId));
                    abstractContainerMenu.setCarried(ItemStack.EMPTY);
                    client.player.inventoryMenu.setCarried(ItemStack.EMPTY);
                    client.player.containerMenu = client.player.inventoryMenu;
                }
            }
        }
    }

    private void shiftInventoryStack(Minecraft client, int var2, InventoryClick inventoryClick) {
        if (this.endMenu.getCarried().isEmpty()) {
            int var4 = menuSlots(this.endMenu);
            int var5 = var2 < 36 ? 36 : 9;
            int var6 = var2 < 36 ? 45 : 36;
            inventoryClick.click(this.endMenu.containerId, var4 + var2 - 9, 0, ContainerInput.PICKUP, client.player);
            for (int index = 0; index < 2 && !this.endMenu.getCarried().isEmpty(); index++) {
                for (int index2 = var5; index2 < var6 && !this.endMenu.getCarried().isEmpty(); index2++) {
                    Slot slot = this.endMenu.getSlot(var4 + index2 - 9);
                    ItemStack item = slot.getItem();
                    ItemStack carried = this.endMenu.getCarried();
                    if (index == 0 ? !item.isEmpty() && 
                        ItemStack.isSameItemSameComponents(item, carried) && 
                        item.getCount() < slot.getMaxStackSize(carried) : item.isEmpty()) {
                        inventoryClick.click(this.endMenu.containerId, var4 + index2 - 9, 0, ContainerInput.PICKUP, client.player);
                    }
                }
            }
            if (!this.endMenu.getCarried().isEmpty()) {
                inventoryClick.click(this.endMenu.containerId, var4 + var2 - 9, 0, ContainerInput.PICKUP, client.player);
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null && client.gameMode != null && client.player.connection != null) {
            Screen screen = client.gui.screen();
            this.attackPulseThisTick = false;
            boolean var4 = screen instanceof InventoryScreen && this.ownsEndMenu(client);
            if (var4) {
                client.player.inventoryMenu.setCarried(this.endMenu.getCarried());
            }
            this.pausedForInventoryTick = this.inventoryPauseTicks > 0;
            if (this.pausedForInventoryTick) {
                this.inventoryPauseTicks--;
            }
            if (var4 || !(screen instanceof InventoryScreen) && !(screen instanceof CreativeModeInventoryScreen)) {
                if (this.stage == Stage.READY && 
                    screen instanceof AbstractContainerScreen abstractContainerScreen && 
                    abstractContainerScreen.getMenu() != this.endMenu && 
                    !var4) {
                    this.resetState();
                    this.userInterfaceOpen = true;
                }
                if (!this.userInterfaceOpen) {
                    boolean pvpBossBarActive = isPvpBossBarActive(client);
                    if (!pvpBossBarActive) {
                        this.pvpClicking = false;
                    }
                    AbstractContainerMenu rootMenu = client.player.containerMenu;
                    if (this.stage == Stage.ROOT) {
                        if (this.recoveringMenu || this.warpDelay.finished(500L)) {
                            int serverWarps = findServerWarps(rootMenu);
                            if (serverWarps >= 0 && this.clickSlot(client, rootMenu, serverWarps)) {
                                this.rootMenu = rootMenu;
                                this.stage = Stage.END;
                            }
                        }
                    } else {
                        if (this.stage == Stage.END) {
                            if (rootMenu == client.player.inventoryMenu && this.rootMenu != null) {
                                this.recoverMenu(client);
                                return;
                            }
                            int endSlot = findEnd(rootMenu);
                            if (endSlot < 0) {
                                return;
                            }
                            this.endMenu = rootMenu;
                            this.endSlot = endSlot;
                            this.stage = Stage.READY;
                        }
                        if (rootMenu != this.endMenu) {
                            if (rootMenu == client.player.inventoryMenu) {
                                this.recoverMenu(client);
                            }
                        } else {
                            if (!this.menuHidden && this.warpDelay.finished(900L)) {
                                if (screen instanceof AbstractContainerScreen abstractContainerScreen2 && 
                                    abstractContainerScreen2.getMenu() == this.endMenu) {
                                    client.gui.setScreen(null);
                                }
                                this.menuHidden = true;
                            }
                            if (!this.pausedForInventoryTick && !this.inventoryDragging && pvpBossBarActive) {
                                this.pulse(client);
                            }
                        }
                    }
                } else if (!(screen instanceof AbstractContainerScreen)) {
                    this.recoverMenu(client);
                }
            } else {
                if (client.player.containerMenu != client.player.inventoryMenu) {
                    this.releaseHiddenMenu(client, true);
                }
                if (!this.userInterfaceOpen) {
                    this.resetState();
                    this.userInterfaceOpen = true;
                }
            }
        }
    }

    @Subscribe(priority = -100)
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST && event.getPacket() instanceof ServerboundAttackPacket && !this.attackPulseThisTick) {
            Minecraft client = Minecraft.getInstance();
            if (client.isSameThread() && 
                client.player != null && 
                client.level != null && 
                client.player.connection != null && 
                event.getConnection() == client.player.connection.getConnection() && 
                this.ownsEndMenu(client) && 
                !this.userInterfaceOpen && 
                this.inventoryPauseTicks <= 0 && 
                !this.pausedForInventoryTick && 
                !this.inventoryDragging && 
                isPvpBossBarActive(client)) {
                this.attackPulseThisTick = true;
                this.pulse(client);
            }
        }
    }

    private static int findServerWarps(AbstractContainerMenu abstractContainerMenu) {
        if (abstractContainerMenu == null) {
            return -1;
        } else {
            for (int index = 0; index < menuSlots(abstractContainerMenu); index++) {
                String var2 = AuctionText.normalize(abstractContainerMenu.getSlot(index).getItem().getHoverName().getString());
                if (var2.contains("серверные варпы") || var2.contains("server warps")) {
                    return index;
                }
            }
            return -1;
        }
    }

    private void sendWarpCommand(Minecraft client, boolean recoveringMenu) {
        client.player.connection.sendCommand("warp");
        this.stage = Stage.ROOT;
        this.endMenu = null;
        this.rootMenu = null;
        this.endSlot = -1;
        this.menuHidden = false;
        this.userInterfaceOpen = false;
        this.inventoryPauseTicks = 0;
        this.inventoryDragging = false;
        this.recoveringMenu = recoveringMenu;
        this.pausedForInventoryTick = false;
        this.attackPulseThisTick = false;
        this.recoveryDelay.reset();
        this.warpDelay.reset();
    }

    private void resetState() {
        this.stage = Stage.ROOT;
        this.endMenu = null;
        this.rootMenu = null;
        this.endSlot = -1;
        this.menuHidden = false;
        this.pvpClicking = false;
        this.userInterfaceOpen = false;
        this.inventoryPauseTicks = 0;
        this.inventoryClickInProgress = false;
        this.inventoryDragging = false;
        this.menuPulse = null;
        this.recoveringMenu = false;
        this.pausedForInventoryTick = false;
        this.attackPulseThisTick = false;
        this.recoveryDelay.reset();
        this.warpDelay.reset();
    }

    private static int menuSlots(AbstractContainerMenu abstractContainerMenu) {
        return abstractContainerMenu instanceof ChestMenu chestMenu ? chestMenu.getRowCount() * 9 : 0;
    }

    private boolean ownsEndMenu(Minecraft client) {
        return client.player != null && 
            this.stage == Stage.READY && 
            this.endMenu instanceof ChestMenu && 
            client.player.containerMenu == this.endMenu;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.resetState();
    }

    private static int findEnd(AbstractContainerMenu abstractContainerMenu) {
        if (abstractContainerMenu == null) {
            return -1;
        } else {
            for (int index = 0; index < menuSlots(abstractContainerMenu); index++) {
                ItemStack item = abstractContainerMenu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    String var3 = AuctionText.normalize(item.getHoverName().getString());
                    if (var3.equals("end") || 
                        var3.equals("энд") || 
                        var3.equals("эндер мир") || 
                        var3.equals("варп end") || 
                        var3.equals("warp end") || 
                        var3.equals("варп энд")) {
                        return index;
                    }
                    ItemLore itemLore = item.get(DataComponents.LORE);
                    if (itemLore != null && (var3.contains("варп") || var3.contains("warp"))) {
                        for (Component text : itemLore.lines()) {
                            if (AuctionText.normalize(text.getString()).matches(".*\\bwarp end\\b.*")) {
                                return index;
                            }
                        }
                    }
                }
            }
            return -1;
        }
    }

    private boolean hasMatchingMenuIcon() {
        ItemStack carried = this.endMenu.getCarried();
        for (int index = 0; index < menuSlots(this.endMenu); index++) {
            if (ItemStack.isSameItemSameComponents(carried, this.endMenu.getSlot(index).getItem())) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    public interface InventoryClick {

        void click(int var1, int var2, int var3, ContainerInput containerInput, Player player);
    }

    static enum Stage {

        ROOT, END, READY
    }
}
