package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public final class NoSlowModule extends Module {

    private int fullSpeedPulses;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "ReallyWorld", "ReallyWorld", "HVH"));

    private ItemStack useItem = ItemStack.EMPTY;

    private int guardTicks;

    private boolean skipSlowdown;

    private int cycle;

    private LocalPlayer owner;

    private int useTicks;

    @Override
    public void onEnable() {
        this.reset();
    }

    private static boolean canApply(LocalPlayer player) {
        Minecraft client = Minecraft.getInstance();
        return player != null && 
            client != null && 
            client.player == player && 
            client.level != null && 
            player.isUsingItem() && 
            !player.isFallFlying() && 
            !player.isPassenger() && 
            !player.isSpectator();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private void reset() {
        this.owner = null;
        this.useTicks = 0;
        this.cycle = 0;
        this.fullSpeedPulses = 0;
        this.guardTicks = 0;
        this.useItem = ItemStack.EMPTY;
        this.skipSlowdown = false;
    }

    public NoSlowModule() {
        super("NoSlow", "Removes slowdown while using items", ModuleCategory.MOVEMENT, -1);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            LocalPlayer owner = event.getPlayer();
            if (!canApply(owner)) {
                this.reset();
            } else {
                if (this.owner != owner) {
                    this.reset();
                }
                this.owner = owner;
                this.skipSlowdown = false;
                if (this.mode.is("ReallyWorld")) {
                    if (!ItemStack.matches(this.useItem, owner.getUseItem())) {
                        this.useItem = owner.getUseItem().copy();
                        this.useTicks = 0;
                        this.cycle = 0;
                        this.fullSpeedPulses = 0;
                        this.guardTicks = 0;
                    }
                    if (this.guardTicks > 0) {
                        this.guardTicks--;
                        return;
                    }
                    byte var3 = switch(this.cycle) {
                        case 0 ->
                            2;
                        case 1, 2 ->
                            3;
                        default ->
                            4;
                    };
                    if (++this.useTicks >= var3) {
                        this.skipSlowdown = true;
                        this.useTicks = 0;
                        this.cycle = (this.cycle + 1) % 4;
                        if (++this.fullSpeedPulses >= 18) {
                            this.fullSpeedPulses = 0;
                            this.guardTicks = 2;
                        }
                    }
                }
            }
        }
    }

    public static boolean shouldRemoveSlowdown(LocalPlayer player) {
        NoSlowModule enabled = ModuleManager.INSTANCE.getEnabled(NoSlowModule.class);
        return enabled != null && canApply(player) && (enabled.mode.is("HVH") || enabled.owner == player && enabled.skipSlowdown);
    }

    @Override
    public void onStateChanged() {
        this.reset();
        super.onStateChanged();
    }
}
