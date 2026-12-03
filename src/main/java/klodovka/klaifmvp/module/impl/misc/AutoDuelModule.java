package klodovka.klaifmvp.module.impl.misc;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.ArrayList;
import java.util.regex.Pattern;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.combat.DuelSequence;
import klodovka.klaifmvp.combat.DuelSequence.Kit;
import klodovka.klaifmvp.combat.DuelSequence.MenuKind;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class AutoDuelModule extends Module implements MinecraftAccess {

    private volatile boolean stopRequested;

    private final DuelSequence cycle;

    private String pendingStakeRetry;

    private final BooleanSetting withStake;

    private final ModeSetting mode = this.register(new ModeSetting(
        "Режим", 
        "Ball", 
        "Ball", 
        "Shield", 
        "Spikes", 
        "Netherite", 
        "CheatParadise", 
        "Bow", 
        "Classic", 
        "Totems", 
        "NoDebuff"));

    private final StringSetting wager;

    private static final Pattern PLAYER_NAME = Pattern.compile("^\\w{3,16}$");

    private long pendingStakeRetryAt;

    private final BindSetting disable;

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    @Subscribe
    public void onKey(KeyboardInputEvent event) {
        if (event.getAction() == 1 && this.disable.matches(event.getKey())) {
            this.setEnabled(false);
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && mc.getConnection() != null && event.getConnection() == mc.getConnection().getConnection()) {
            String var2 = null;
            if (event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
                var2 = clientboundSystemChatPacket.content().getString();
            } else if (event.getPacket() instanceof ClientboundDisguisedChatPacket clientboundDisguisedChatPacket) {
                var2 = clientboundDisguisedChatPacket.message().getString();
            }
            if (var2 != null && DuelSequence.shouldStop(var2)) {
                this.stopRequested = true;
            }
        }
    }

    private boolean clickDuelButton(ChestMenu chestMenu, int var2) {
        if (mc.player != null && 
            mc.player.connection != null && 
            chestMenu != null && 
            chestMenu == mc.player.containerMenu && 
            var2 >= 0 && 
            var2 < chestMenu.getRowCount() * 9) {
            HashedStack hashedStack = chestMenu.getCarried()
                .isEmpty() ? HashedStack.EMPTY : HashedStack.create(chestMenu.getCarried(), mc.player.connection.decoratedHashOpsGenenerator());
            mc.player.connection.send(new ServerboundContainerClickPacket(
                chestMenu.containerId, 
                chestMenu.getStateId(), 
                (short) var2, 
                (byte) 0, 
                ContainerInput.QUICK_MOVE, 
                Int2ObjectMaps.emptyMap(), 
                hashedStack));
            return true;
        } else {
            return false;
        }
    }

    private long extractStake(ChestMenu chestMenu) {
        ArrayList<String> list = new ArrayList();
        for (Slot slot : chestMenu.slots) {
            ItemStack item = slot.getItem();
            if (!item.isEmpty()) {
                list.add(item.getHoverName().getString());
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null) {
                    itemLore.lines().forEach(text -> list.add(text.getString()));
                }
            }
        }
        return DuelSequence.extractStake(list);
    }

    public AutoDuelModule() {
        super("AutoDuel", "Автоматически отправляет вызов на дуэль игрокам", ModuleCategory.MISC, -1);
        this.withStake = this.register(new BooleanSetting("На деньги", false));
        this.wager = this.register(new StringSetting("Сумма ставки", "10000", 19).visibleWhen(this.withStake::getValue));
        this.disable = this.register(new BindSetting("Клавиша отключения"));
        this.cycle = new DuelSequence();
    }

    private void sendDuelTo(String var1, long var2) {
        mc.player.connection.sendCommand(DuelSequence.command(var1, this.withStake.getValue(), var2));
    }

    @Subscribe
    public void onMouse(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && this.disable.matchesMouse(event.getButton())) {
            this.setEnabled(false);
        }
    }

    @Override
    public void onDisable() {
        this.cycle.reset(System.currentTimeMillis());
        this.stopRequested = false;
        this.pendingStakeRetry = null;
        super.onDisable();
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (mc.player != null && mc.level != null && mc.player.connection != null) {
                Long var2 = this.withStake.getValue() ? DuelSequence.parseAmount(this.wager.getValue()) : 0L;
                if (var2 == null) {
                    ChatMessages.error("AutoDuel: укажи целую неотрицательную сумму ставки.");
                    this.setEnabled(false);
                } else {
                    long counterAt = System.currentTimeMillis();
                    if (this.pendingStakeRetry == null) {
                        ChestMenu chestMenu = mc.player.containerMenu instanceof ChestMenu chestMenu2 && 
                            this.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
                            abstractContainerScreen.getMenu() == chestMenu2 ? chestMenu2 : null;
                        MenuKind menuKind = chestMenu == null ? MenuKind.NONE : DuelSequence.menuKind(this.screen().getTitle().getString());
                        this.cycle.observeDuelMenu(menuKind != MenuKind.NONE, counterAt);
                        if (menuKind != MenuKind.NONE) {
                            if (this.cycle.canClick(counterAt)) {
                                if (menuKind == MenuKind.KITS) {
                                    int var12 = Kit.valueOf(this.mode.getValue()).ordinal();
                                    if (this.clickDuelButton(chestMenu, var12)) {
                                        this.cycle.clicked(counterAt);
                                    }
                                } else if (this.cycle.shouldRetryStake(this.withStake.getValue(), var2, this.extractStake(chestMenu))) {
                                    String pendingStakeRetry = this.cycle.retryStake(counterAt);
                                    if (pendingStakeRetry != null) {
                                        mc.player.closeContainer();
                                        this.pendingStakeRetry = pendingStakeRetry;
                                        this.pendingStakeRetryAt = counterAt + 300L;
                                    }
                                } else if (this.clickDuelButton(chestMenu, 0)) {
                                    this.cycle.clicked(counterAt);
                                }
                            }
                        } else if (this.stopRequested) {
                            this.setEnabled(false);
                        } else if (this.screen() == null) {
                            var list = mc.player.connection.getOnlinePlayers()
                                .stream()
                                .map(playerInfo -> playerInfo.getProfile()
                                .name())
                                .filter(var0 -> PLAYER_NAME.matcher(var0)
                                .matches())
                                .toList();
                            String var15 = this.cycle.nextPlayer(list, mc.player.getGameProfile().name(), counterAt);
                            if (var15 != null) {
                                this.sendDuelTo(var15, var2);
                            }
                        }
                    } else if (counterAt >= this.pendingStakeRetryAt) {
                        if (this.screen() == null) {
                            String var5 = this.pendingStakeRetry;
                            this.pendingStakeRetry = null;
                            this.sendDuelTo(var5, var2);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onEnable() {
        this.cycle.reset(System.currentTimeMillis());
        this.stopRequested = false;
        this.pendingStakeRetry = null;
        super.onEnable();
    }
}
