package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ClientStartEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.render.hands.HoldMyItemsCompatibility;
import klodovka.klaifmvp.render.hands.HoldMyItemsPack;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

public final class SwingAnimationModule extends Module {

    public final NumberSetting swipePower;

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "Mode 1", 
        "Mode 1", 
        "Mode 2", 
        "Mode 3", 
        "Mode 4", 
        "Mode 5", 
        "Mode 6", 
        "Mode 7", 
        "Mode 8"));

    private Boolean holdMyItemsPackRequested;

    public final NumberSetting angle;

    public final NumberSetting speed = this.register(new NumberSetting("Speed", 11.0, 1.0, 20.0, 1.0, ""));

    public final NumberSetting swingDown;

    public final BooleanSetting onlyAura;

    public static boolean isHoldMyItemsActive() {
        if (!HoldMyItemsPack.isReady()) {
            return false;
        } else {
            SwingAnimationModule enabled = ModuleManager.INSTANCE.getEnabled(SwingAnimationModule.class);
            return enabled != null && 
                enabled.mode.is("Mode 8") ? HandsEditorScreen.active() || 
                !enabled.onlyAura.getValue() || 
                AuraModule.target != null : false;
        }
    }

    @Override
    public void onEnable() {
        this.syncHoldMyItems(true);
    }

    @Override
    public void onDisable() {
        HoldMyItemsCompatibility.resetTransientState();
        this.holdMyItemsPackRequested = false;
        HoldMyItemsPack.sync(false);
    }

    public static boolean keepVanillaRangedPose(Player player, ItemStack stack) {
        if (player == null || stack.isEmpty()) {
            return false;
        } else if (stack.getItem() instanceof BowItem && player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
            return true;
        } else if (!(stack.getItem() instanceof CrossbowItem)) {
            return false;
        } else {
            return CrossbowItem.isCharged(stack) ? true : player.isUsingItem() && player.getUseItem().getItem() instanceof CrossbowItem;
        }
    }

    private boolean isModePowerVisible() {
        return this.mode.is("Mode 1") || 
            this.mode.is("Mode 2") || 
            this.mode.is("Mode 3") || 
            this.mode.is("Mode 4") || 
            this.mode.is("Mode 6");
    }

    @Subscribe
    public void onClientStart(ClientStartEvent event) {
        this.syncHoldMyItems(true);
    }

    public int swingDurationTicks() {
        return this.speed.getValue().intValue();
    }

    @Override
    public void onStateChanged() {
        super.onStateChanged();
        this.syncHoldMyItems(false);
    }

    public SwingAnimationModule() {
        super("SwingAnimation", "Custom hand swing animation", ModuleCategory.VISUAL, -1);
        this.swipePower = this.register(new NumberSetting(
            "Swipe Power", 
            8.0, 
            1.0, 
            10.0, 
            1.0, 
            "").visibleWhen(() -> this.isModePowerVisible()));
        this.angle = this.register(new NumberSetting(
            "Angle", 
            100.0, 
            0.0, 
            360.0, 
            1.0, 
            "").visibleWhen(() -> this.mode.is("Mode 2") || 
            this.mode.is("Mode 4")));
        this.swingDown = this.register(new NumberSetting("Swing Down", 0.0, 0.0, 1.0, 0.1, ""));
        this.onlyAura = this.register(new BooleanSetting("Only Aura Target", false));
    }

    private void syncHoldMyItems(boolean var1) {
        boolean holdMyItemsPackRequested = this.isEnabled() && this.mode.is("Mode 8");
        if (!holdMyItemsPackRequested) {
            HoldMyItemsCompatibility.resetTransientState();
        }
        if (var1 || this.holdMyItemsPackRequested == null || this.holdMyItemsPackRequested != holdMyItemsPackRequested) {
            this.holdMyItemsPackRequested = holdMyItemsPackRequested;
            HoldMyItemsPack.sync(holdMyItemsPackRequested);
        }
    }
}
