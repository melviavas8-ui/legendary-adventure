package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.mining.BulldozerLevel;
import klodovka.klaifmvp.automation.mining.MineServerAdapter;
import klodovka.klaifmvp.automation.mining.MineServerAdapters;
import klodovka.klaifmvp.automation.mining.MineTimer;
import klodovka.klaifmvp.automation.mining.MiningConfiguration;
import klodovka.klaifmvp.automation.mining.MiningInventory;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.AttackEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

public final class MineHelperModule extends AutomationModule {

    public final NumberSetting cleanupAtFreeSlots;

    private MineTimer currentTimer;

    public final NumberSetting dropInterval;

    private Set<String> activeTrashItems;

    private long tick;

    private final Deque<Integer> trashDropSlots;

    public final MultiSelectSetting helpers = this.register(new MultiSelectSetting(
        "Helpers", 
        Set.of("Next Mine", "Clean Inventory", "Save Pickaxe"), 
        "Next Mine", 
        "Clean Inventory", 
        "Save Pickaxe"));

    private boolean pickaxeProtected;

    private static final String NEXT_MINE = "Next Mine";

    private long lastTrashActionTick;

    private static final int TIMER_SCAN_INTERVAL_TICKS = 60;

    private TrashDropState trashDropState;

    private static final String CLEAN_INVENTORY = "Clean Inventory";

    public final StringSetting trashItems;

    private static final String SAVE_PICKAXE = "Save Pickaxe";

    private void resetRuntime() {
        this.currentTimer = null;
        this.tick = 0L;
        this.lastTrashActionTick = -4611686018427387904L;
        this.pickaxeProtected = false;
        this.trashDropSlots.clear();
        this.activeTrashItems = Set.of();
        this.trashDropState = TrashDropState.IDLE;
    }

    private void updateMineTimer(Minecraft client) {
        MineServerAdapter mineServerAdapter = MineServerAdapters.forProfile(PveManagerModule.INSTANCE.resolveServerProfile(client));
        var list = this.hologramLines(client);
        mineServerAdapter.parseMineTimer(list, System.currentTimeMillis()).ifPresent(currentTimer -> this.currentTimer = currentTimer);
    }

    public boolean isMineTimerSelected() {
        return this.helpers.isSelected("Next Mine");
    }

    private boolean shouldProtect(ItemStack stack) {
        BulldozerLevel bulldozerLevel = BulldozerLevel.detect(PveManagerModule.INSTANCE.resolveServerProfile(Minecraft.getInstance()), stack);
        return MiningInventory.isPickaxe(stack) && 
            stack.isDamageableItem() && 
            MiningInventory.remainingDurability(stack) <= bulldozerLevel.durabilityReserve(stack, PveManagerModule.INSTANCE.minimumToolDurability.getValue());
    }

    @Subscribe
    public void onAttack(AttackEvent event) {
        LocalPlayer player = event.getClient().player;
        if (this.helpers.isSelected("Save Pickaxe") && player != null && this.shouldProtect(player.getMainHandItem())) {
            this.pickaxeProtected = true;
            event.cancel();
            if (event.getClient().gameMode != null) {
                event.getClient().gameMode.stopDeklaifmvpBlock();
            }
        }
    }

    private long dropIntervalTicks() {
        return Math.max(20L, Math.round(this.dropInterval.getValue() * 20.0));
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        this.tick++;
        if (player != null && client.level != null && client.gameMode != null) {
            if (this.trashDropState != TrashDropState.IDLE) {
                this.tickTrashDrop(client, player);
            }
            if (this.helpers.isSelected("Next Mine") && (this.currentTimer == null || this.tick % 60L == 0L)) {
                this.updateMineTimer(client);
            }
            if (this.currentTimer != null && this.currentTimer.isExpired(System.currentTimeMillis())) {
                this.currentTimer = null;
            }
            this.pickaxeProtected = this.helpers.isSelected("Save Pickaxe") && this.shouldProtect(player.getMainHandItem());
            if (this.pickaxeProtected) {
                client.gameMode.stopDeklaifmvpBlock();
            }
            if (this.trashDropState == TrashDropState.IDLE && 
                this.helpers.isSelected("Clean Inventory") && 
                MiningInventory.freeSlots(player) <= this.cleanupAtFreeSlots.getValue()
                .intValue() && 
                this.tick - this.lastTrashActionTick >= this.dropIntervalTicks()) {
                this.tryClearTrash(client, player);
            }
        } else {
            this.cancelTrashDrop();
            this.pickaxeProtected = false;
        }
    }

    @Subscribe
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.trashDropState != TrashDropState.IDLE) {
            event.clearMovement(false, true);
        }
    }

    private void tickTrashDrop(Minecraft client, LocalPlayer player) {
        if (player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty() && client.gui.screen() == null) {
            client.gameMode.stopDeklaifmvpBlock();
            switch(this.trashDropState) {
                case DROPPING:
                    this.trashDropState = TrashDropState.DROPPING;
                    break;
                case SETTLING:
                    while (!this.trashDropSlots.isEmpty()) {
                        int var3 = this.trashDropSlots.removeFirst();
                        if (player.inventoryMenu.isValidSlotIndex(var3) && 
                            MiningInventory.isTrash(player.inventoryMenu.getSlot(var3)
                            .getItem(), this.activeTrashItems)) {
                            InventoryClicks.dropPlayerStack(player, var3);
                            return;
                        }
                    }
                    this.trashDropState = TrashDropState.SETTLING;
                    break;
                case IDLE:
                    this.finishTrashDrop();
            }
        } else {
            this.cancelTrashDrop();
        }
    }

    private void finishTrashDrop() {
        if (this.trashDropState != TrashDropState.IDLE) {
            this.trashDropSlots.clear();
            this.activeTrashItems = Set.of();
            this.trashDropState = TrashDropState.IDLE;
            this.lastTrashActionTick = this.tick;
            this.release(AutomationResource.INVENTORY);
        }
    }

    public boolean isPickaxeProtected() {
        return this.pickaxeProtected;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancelTrashDrop();
        this.resetRuntime();
    }

    private boolean tryClearTrash(Minecraft client, LocalPlayer player) {
        if (player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            client.gui.screen() == null && 
            this.trashDropState == TrashDropState.IDLE && 
            !InventoryActionManager.isBusy() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            this.claim(AutomationResource.INVENTORY)) {
            this.activeTrashItems = MiningConfiguration.identifiers(this.trashItems.getValue());
            this.trashDropSlots.clear();
            for (int index = 9; index < 45; index++) {
                if (MiningInventory.isTrash(player.inventoryMenu.getSlot(index).getItem(), this.activeTrashItems)) {
                    this.trashDropSlots.addLast(index);
                }
            }
            if (MiningInventory.isTrash(player.inventoryMenu.getSlot(45).getItem(), this.activeTrashItems)) {
                this.trashDropSlots.addLast(45);
            }
            if (this.trashDropSlots.isEmpty()) {
                this.lastTrashActionTick = this.tick;
                this.release(AutomationResource.INVENTORY);
                return false;
            } else {
                NavigationService.INSTANCE.cancel();
                client.gameMode.stopDeklaifmvpBlock();
                this.trashDropState = TrashDropState.PREPARING;
                return true;
            }
        } else {
            return false;
        }
    }

    private void cancelTrashDrop() {
        this.finishTrashDrop();
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime();
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.PRE && 
            this.helpers.isSelected("Save Pickaxe") && 
            event.getPacket() instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && this.shouldProtect(player.getMainHandItem())) {
                Action action = serverboundPlayerActionPacket.getAction();
                if (action == Action.START_DEKLAIFMVP_BLOCK || action == Action.STOP_DEKLAIFMVP_BLOCK) {
                    this.pickaxeProtected = true;
                    event.cancel();
                }
            }
        }
    }

    public boolean tryClearTrash() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        return player != null && this.tryClearTrash(client, player);
    }

    public MineHelperModule() {
        super("MineHelper", "Shows mine timers, removes configured trash and protects pickaxes", -1, AutomationPriority.BACKGROUND);
        this.cleanupAtFreeSlots = this.register(new NumberSetting("Cleanup At Free Slots", 2.0, 1.0, 12.0, 1.0, ""));
        this.dropInterval = this.register(new NumberSetting(
            "Drop Interval", 
            1.0, 
            1.0, 
            60.0, 
            1.0, 
            " s").visibleWhen(() -> this.helpers.isSelected("Clean Inventory")));
        this.trashItems = this.register(new StringSetting("Trash Items", "cobblestone,cobbled_deepslate,dirt,gravel,andesite,diorite,granite,tuff,netherrack,deepslate,stone", 512));
        this.trashDropSlots = new ArrayDeque<>();
        this.activeTrashItems = Set.of();
        this.trashDropState = TrashDropState.IDLE;
    }

    public Optional<MineTimer> getCurrentTimer() {
        return Optional.ofNullable(this.currentTimer);
    }

    private List<String> hologramLines(Minecraft client) {
        if (client.level == null) {
            return List.of();
        } else {
            ArrayList<ArmorStand> armorStands = new ArrayList();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof ArmorStand armorStand && armorStand.hasCustomName() && armorStand.getCustomName() != null) {
                    armorStands.add(armorStand);
                }
            }
            armorStands.sort(Comparator.<ArmorStand>comparingDouble(armorStand2 -> armorStand2.getY()).reversed());
            return armorStands.stream().map(armorStand3 -> armorStand3.getCustomName().getString()).toList();
        }
    }

    @Override
    protected void onPveDisable() {
        this.cancelTrashDrop();
        this.resetRuntime();
    }

    static enum TrashDropState {

        IDLE, PREPARING, DROPPING, SETTLING
    }
}
