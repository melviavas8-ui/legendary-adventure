package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class VelocityModule extends Module implements MinecraftAccess {

    public final BooleanSetting jump;

    private Vec3 knockback;

    private int knockbackTick;

    public final ModeSetting mode = this.register(new ModeSetting("Мод", "Обычный", "Обычный", "Легит"));

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre() && this.mode.is("Легит")) {
            LocalPlayer player = this.player();
            if (player == null || player.hurtTime <= 0) {
                this.knockback = Vec3.ZERO;
                this.knockbackTick = -1;
            }
        }
    }

    public VelocityModule() {
        super("Velocity", "Управление отдачей", ModuleCategory.COMBAT, -1);
        this.jump = this.register(new BooleanSetting("Прыгать", true));
        this.knockback = Vec3.ZERO;
        this.knockbackTick = -1;
        this.jump.visibleWhen(() -> this.mode.is("Легит"));
    }

    @Override
    public void onDisable() {
        this.knockback = Vec3.ZERO;
        this.knockbackTick = -1;
    }

    @Subscribe
    public void onInput(KeyboardMovementEvent event) {
        LocalPlayer player = this.player();
        if (player != null && 
            this.isEnabled() && 
            this.mode.is("Легит") && 
            !(this.knockback.lengthSqr() < 1.0E-6) && 
            player.hurtTime > 0 && 
            player.tickCount - this.knockbackTick <= 3) {
            double var3 = Math.hypot(this.knockback.x, this.knockback.z);
            if (!(var3 < 1.0E-5)) {
                float var5 = (float) Math.toDegrees(Math.atan2(-this.knockback.x, this.knockback.z));
                float var6 = Mth.wrapDegrees(var5 - player.getYRot());
                double var7 = Math.toRadians(var6);
                float var9 = (float) Math.cos(var7);
                float var10 = (float) Math.sin(var7);
                Input keyPresses = event.getKeyPresses();
                event.setMoveVector(new Vec2(var10, var9));
                event.setKeyPresses(new Input(
                    var9 > 0.1F, 
                    var9 < -0.1F, 
                    var10 < -0.1F, 
                    var10 > 0.1F, 
                    keyPresses.jump(), 
                    keyPresses.shift(), 
                    keyPresses.sprint()));
                if (this.jump.getValue() && player.onGround()) {
                    event.setJump(true);
                }
            }
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            LocalPlayer player = this.player();
            if (player != null && this.level() != null) {
                MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                if (enabled == null || !enabled.isUsingWindCharge() && !enabled.isWindLaunching()) {
                    if (this.mode.is("Обычный")) {
                        if (event.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket && 
                            clientboundExplodePacket.playerKnockback()
                            .isPresent()) {
                            event.cancel();
                        } else if (event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                            clientboundSetEntityMotionPacket.id() == player.getId()) {
                            event.cancel();
                        }
                    } else if (event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket2 && 
                        clientboundSetEntityMotionPacket2.id() == player.getId()) {
                        this.knockback = clientboundSetEntityMotionPacket2.movement();
                        this.knockbackTick = player.tickCount;
                    }
                }
            }
        }
    }
}
