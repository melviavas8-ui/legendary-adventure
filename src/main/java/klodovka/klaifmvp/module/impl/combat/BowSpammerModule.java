package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.combat.BowDrawTimer;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.UseItemEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

public final class BowSpammerModule extends Module {

    private InteractionHand restartHand;

    private boolean awaitingRestartBoundary;

    private final BowDrawTimer drawTiming = new BowDrawTimer();

    private LocalPlayer trackedPlayer;

    private final int minimumDrawTicks = minimumDrawTicks();

    private void reset() {
        this.drawTiming.reset();
        this.trackedPlayer = null;
        this.restartHand = null;
        this.awaitingRestartBoundary = false;
    }

    @Subscribe(priority = 200)
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player == this.trackedPlayer) {
                if (event.getPacket() instanceof ServerboundUseItemPacket serverboundUseItemPacket && 
                    player.getItemInHand(serverboundUseItemPacket.hand())
                    .getItem() instanceof BowItem) {
                    this.drawTiming.start(System.nanoTime());
                } else if (event.getPacket() instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket && 
                    serverboundPlayerActionPacket.getAction() == Action.RELEASE_USE_ITEM && 
                    player.isUsingItem() && 
                    player.getUseItem()
                    .getItem() instanceof BowItem) {
                    this.awaitingRestartBoundary = true;
                    this.restartHand = player.getUsedItemHand();
                    this.drawTiming.reset();
                } else if (this.awaitingRestartBoundary && this.isTickBoundary(event)) {
                    this.awaitingRestartBoundary = false;
                }
            }
        }
    }

    public BowSpammerModule() {
        super("BowSpammer", "Быстро стреляет из лука при удержании ПКМ", ModuleCategory.COMBAT, -1);
    }

    private boolean isTickBoundary(PacketSendEvent event) {
        return event.getPacket() instanceof ServerboundClientTickEndPacket;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    @Subscribe(priority = 1000)
    public void onItemUse(UseItemEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (this.awaitingRestartBoundary && 
            player != null && 
            player == this.trackedPlayer && 
            (player.getMainHandItem()
            .getItem() instanceof BowItem || 
            player.getOffhandItem()
            .getItem() instanceof BowItem)) {
            event.cancel();
        }
    }

    @Subscribe(priority = -100)
    public void onTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer trackedPlayer = client.player;
            if (this.trackedPlayer != trackedPlayer) {
                this.reset();
                this.trackedPlayer = trackedPlayer;
            }
            if (!client.options.keyUse.isDown()) {
                this.restartHand = null;
            }
            if (trackedPlayer == null || 
                client.level == null || 
                client.gameMode == null || 
                client.gui.screen() != null || 
                ClickGuiManager.isOpen() || 
                trackedPlayer.isDeadOrDying() || 
                trackedPlayer.isSpectator() || 
                trackedPlayer.isHandsBusy() || 
                !client.options.keyUse.isDown()) {
                this.drawTiming.reset();
            } else if (!this.awaitingRestartBoundary) {
                if (!trackedPlayer.isUsingItem()) {
                    this.drawTiming.reset();
                    if (!ServerTickClock.INSTANCE.isFrozen()) {
                        InteractionHand interactionHand;
                        if (this.restartHand != null && trackedPlayer.getItemInHand(this.restartHand).getItem() instanceof BowItem) {
                            interactionHand = this.restartHand;
                        } else if (trackedPlayer.getMainHandItem().getItem() instanceof BowItem) {
                            interactionHand = InteractionHand.MAIN_HAND;
                        } else {
                            if (!(trackedPlayer.getOffhandItem().getItem() instanceof BowItem)) {
                                return;
                            }
                            interactionHand = InteractionHand.OFF_HAND;
                        }
                        ItemStack itemInHand = trackedPlayer.getItemInHand(interactionHand);
                        if (itemInHand.getItem() instanceof BowItem && 
                            !trackedPlayer.getCooldowns()
                            .isOnCooldown(itemInHand) && 
                            (trackedPlayer.hasInfiniteMaterials() || 
                            !trackedPlayer.getProjectile(itemInHand)
                            .isEmpty())) {
                            client.gameMode.useItem(trackedPlayer, interactionHand);
                        }
                    }
                } else if (!(trackedPlayer.getUseItem().getItem() instanceof BowItem)) {
                    this.drawTiming.reset();
                } else {
                    long lastSample = System.nanoTime();
                    if (!this.drawTiming.isDrawing()) {
                        this.drawTiming.start(lastSample);
                    }
                    if (this.drawTiming.ready(lastSample, ServerTickClock.INSTANCE.tickNanos(), trackedPlayer.getTicksUsingItem(), this.minimumDrawTicks)) {
                        this.restartHand = trackedPlayer.getUsedItemHand();
                        this.awaitingRestartBoundary = true;
                        client.gameMode.releaseUsingItem(trackedPlayer);
                    }
                }
            }
        }
    }

    private static int minimumDrawTicks() {
        int var0 = 1;
        while (BowItem.getPowerForTime(var0) < 0.1F) {
            var0++;
        }
        return var0;
    }

    public boolean isRestartingBow(LocalPlayer player) {
        if (player != null && player == this.trackedPlayer && this.restartHand != null && Minecraft.getInstance().options.keyUse.isDown()) {
            ItemStack itemInHand = player.getItemInHand(this.restartHand);
            return itemInHand.getItem() instanceof BowItem && 
                (this.awaitingRestartBoundary || 
                !player.isUsingItem()) && 
                (player.hasInfiniteMaterials() || 
                !player.getProjectile(itemInHand)
                .isEmpty());
        } else {
            return false;
        }
    }

    @Override
    public void onEnable() {
        this.reset();
    }
}
