package klodovka.klaifmvp.module.impl.combat;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.mixin.KeyMappingAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

public final class AutoClickerModule extends Module {

    public final BooleanSetting rightMouse;

    private boolean butterflyFast;

    public final ModeSetting clickMode;

    public final MultiSelectSetting targets;

    private long nextLeftClickAt;

    public final BooleanSetting leftMouse = this.register(new BooleanSetting("Left Mouse", true));

    private long nextRightClickAt;

    public final NumberSetting cps;

    public AutoClickerModule() {
        super("AutoClicker", "Automatic mouse clicking", ModuleCategory.COMBAT, -1);
        this.rightMouse = this.register(new BooleanSetting("Right Mouse", false));
        this.clickMode = this.register(new ModeSetting("Mode", "Normal", "Normal", "Jitter", "Butterfly"));
        this.targets = this.register(new MultiSelectSetting(
            "Targets", 
            List.of("Players", "Mobs"), 
            "Players", 
            "Mobs", 
            "Animals", 
            "Invisible"));
        this.cps = this.register(new NumberSetting("CPS", 12.0, 1.0, 20.0, 1.0, ""));
    }

    private static void click(KeyMapping map) {
        KeyMapping.click(((KeyMappingAccessor) map).getKey());
    }

    private long nextDelayNanos() {
        double var1 = 1000.0 / this.cps.getValue();
        String var5 = this.clickMode.getValue();
        double var3 = switch(var5) {
            case "Jitter" ->
                ThreadLocalRandom.current().nextDouble(0.85, 1.16);
            case "Butterfly" ->
                {
                    this.butterflyFast = !this.butterflyFast;
                    yield this.butterflyFast ? 0.65 : 1.35;
                }
            default ->
                1.0;
        };
        return Math.max(1L, Math.round(var1 * var3 * 1000000.0));
    }

    @Override
    public void onDisable() {
        this.nextLeftClickAt = 0L;
        this.nextRightClickAt = 0L;
        this.butterflyFast = false;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null && client.gui.screen() == null && !client.player.isHandsBusy()) {
            long var3 = System.nanoTime();
            if (this.leftMouse.getValue() && var3 >= this.nextLeftClickAt && this.validCrosshairTarget(client.crosshairPickEntity)) {
                click(client.options.keyAttack);
                this.nextLeftClickAt = var3 + this.nextDelayNanos();
            }
            if (this.rightMouse.getValue() && var3 >= this.nextRightClickAt) {
                click(client.options.keyUse);
                this.nextRightClickAt = var3 + this.nextDelayNanos();
            }
        }
    }

    private boolean validCrosshairTarget(Entity entity) {
        if (!(entity instanceof LivingEntity entity2 && entity2.isAlive())) {
            return false;
        } else if (entity2.isInvisible() && !this.targets.isSelected("Invisible")) {
            return false;
        } else if (entity2 instanceof Player) {
            return this.targets.isSelected("Players");
        } else {
            return entity2 instanceof AgeableMob ? this.targets.isSelected("Animals") : entity2 instanceof Mob && 
                this.targets.isSelected("Mobs");
        }
    }
}
