package klodovka.klaifmvp.module.impl.combat;

import java.util.Comparator;
import klodovka.klaifmvp.combat.ExplosionDamage;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.inventory.BorrowedHotbarSlot;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.rotation.Rotation;
import klodovka.klaifmvp.rotation.RotationController;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;

public final class ShieldBlockerModule extends Module {

    private boolean blocking;

    private static final double RANGE = 6.0;

    public final NumberSetting receivedDamage = this.register(new NumberSetting("Получаемый урон", 1.0, 1.0, 20.0, 1.0, " HP"));

    private int originalSlot = -1;

    private EndCrystal target;

    private BorrowedHotbarSlot borrowedShield;

    public ShieldBlockerModule() {
        super("ShieldBlocker", "Smoothly blocks nearby crystal explosions with a shield", ModuleCategory.COMBAT, -1);
    }

    @Override
    public void onDisable() {
        this.stop();
    }

    private static boolean validTarget(LocalPlayer player, EndCrystal endCrystal) {
        return endCrystal != null && endCrystal.isAlive() && !endCrystal.isRemoved() && player.distanceToSqr(endCrystal) <= 36.0;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.stop();
    }

    public static boolean isBlockingCrystal() {
        ShieldBlockerModule enabled = ModuleManager.INSTANCE.getEnabled(ShieldBlockerModule.class);
        return enabled != null && enabled.blocking;
    }

    private void stop() {
        Minecraft client = Minecraft.getInstance();
        this.blocking = false;
        if (client.options != null) {
            client.options.keyUse.setDown(false);
        }
        RotationController.getInstance().stopRotation();
        if (this.borrowedShield != null) {
            this.borrowedShield.release();
            if (this.borrowedShield.isDone()) {
                this.borrowedShield = null;
            }
        }
        if (client.player != null && this.originalSlot >= 0 && this.borrowedShield == null) {
            client.player.getInventory().setSelectedSlot(this.originalSlot);
        }
        if (this.borrowedShield == null) {
            this.originalSlot = -1;
        }
        this.target = null;
    }

    @Subscribe(priority = 2000)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && player.isAlive()) {
            if (!validTarget(player, this.target)) {
                this.target = client.level.getEntitiesOfClass(EndCrystal.class, player.getBoundingBox()
                    .inflate(6.0), endCrystal -> endCrystal.isAlive() && 
                    !endCrystal.isRemoved())
                    .stream()
                    .min(Comparator.comparingDouble(player::distanceToSqr))
                    .orElse(null);
            }
            if (this.target == null || player.distanceToSqr(this.target) > 36.0) {
                this.stop();
            } else if (ExplosionDamage.calculateDamage(this.target.position(), player) < this.receivedDamage.getValue().floatValue()) {
                this.stop();
            } else if (!this.equipShield(player)) {
                this.stop();
            } else {
                this.blocking = true;
                RotationController.update(
                    Rotation.fromTarget(player.getEyePosition(), this.target.position()
                    .add(0.0, 0.7, 0.0)), 
                    28.0F, 
                    180.0F, 
                    3, 
                    7);
                client.options.keyUse.setDown(true);
                if (!player.isUsingItem() && player.getMainHandItem().is(Items.SHIELD)) {
                    client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                }
            }
        } else {
            this.stop();
        }
    }

    private static int findShield(LocalPlayer player, int var1, int var2) {
        for (int index = var1; index < var2; index++) {
            if (player.getInventory().getItem(index).is(Items.SHIELD)) {
                return index;
            }
        }
        return -1;
    }

    private boolean equipShield(LocalPlayer player) {
        if (player.getMainHandItem().is(Items.SHIELD)) {
            if (this.originalSlot == -1) {
                this.originalSlot = player.getInventory().getSelectedSlot();
            }
            return true;
        } else {
            if (this.originalSlot == -1) {
                this.originalSlot = player.getInventory().getSelectedSlot();
            }
            int shield = findShield(player, 0, 9);
            if (shield >= 0) {
                player.getInventory().setSelectedSlot(shield);
                return true;
            } else if (this.borrowedShield != null) {
                return this.borrowedShield.isHeld();
            } else {
                int shield2 = findShield(player, 9, 36);
                if (shield2 >= 0 && !InventoryActionManager.isBusy()) {
                    int hotbarSlot = this.originalSlot;
                    this.borrowedShield = InventoryActionManager.borrowTool(this, shield2, hotbarSlot, () -> this.target != null && 
                        this.target.isAlive() && 
                        this.isEnabled());
                    return false;
                } else {
                    return false;
                }
            }
        }
    }
}
