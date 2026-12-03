package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class CrystalOptimizerModule extends Module implements MinecraftAccess {

    public static CrystalOptimizerModule INSTANCE;

    private final BooleanSetting dontExplosion;

    private final ModeSetting mode = this.register(new ModeSetting("Mode", "Client (No Packets)", "Client (No Packets)", "Auto Break"));

    private final NumberSetting distance = this.register(new NumberSetting(
        "Distance", 
        3.0, 
        1.0, 
        4.0, 
        0.1, 
        "").visibleWhen(() -> this.mode.is("Auto Break")));

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (this.mode.is("Auto Break") && ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class) == null) {
            if (event.getPhase() == Phase.PRE && mc.player != null && mc.level != null && mc.gameMode != null) {
                double var2 = this.distance.getValue();
                AABB bounds = mc.player.getBoundingBox().inflate(var2);
                for (EndCrystal endCrystal : mc.level.getEntitiesOfClass(EndCrystal.class, bounds, Entity::isAlive)) {
                    if (!(mc.player.distanceTo(endCrystal) > var2) && 
                        this.isLookingAtCrystal(endCrystal, 6.0) && 
                        !AutoExplosionModule.isProtectedCrystal(endCrystal)) {
                        double y = endCrystal.getY();
                        double var9 = mc.player.getY() + 0.6;
                        if (!this.dontExplosion.getValue() || y >= var9) {
                            this.attackCrystal(endCrystal);
                            break;
                        }
                    }
                }
            }
        }
    }

    public CrystalOptimizerModule() {
        super("CrystalOptimizer", "Убирает кд на крис", ModuleCategory.COMBAT, -1);
        this.dontExplosion = this.register(new BooleanSetting("Dont Explosion Self", false).visibleWhen(() -> this.mode.is("Auto Break")));
        INSTANCE = this;
    }

    public void onCrystalAttacked(EndCrystal endCrystal) {
        if (this.isEnabled() && ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class) == null) {
            endCrystal.discard();
        }
    }

    private boolean isLookingAtCrystal(EndCrystal endCrystal, double var2) {
        if (mc.player == null) {
            return false;
        } else if (mc.hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() == endCrystal) {
            return true;
        } else {
            Vec3 eyePosition = mc.player.getEyePosition();
            Vec3 viewVector = mc.player.getViewVector(1.0F);
            Vec3 vector = eyePosition.add(viewVector.scale(var2));
            AABB bounds = endCrystal.getBoundingBox().inflate(endCrystal.getPickRadius());
            return bounds.contains(eyePosition) || bounds.clip(eyePosition, vector).isPresent();
        }
    }

    private void attackCrystal(EndCrystal endCrystal) {
        if (mc.player != null && mc.gameMode != null) {
            mc.gameMode.attack(mc.player, endCrystal);
            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            endCrystal.discard();
        }
    }
}
