package klodovka.klaifmvp.module.impl.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.ElytraHelperModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class ElytraResolverModule extends Module implements MinecraftAccess {

    private boolean replaying;

    public final NumberSetting retreatTicksSetting;

    public final NumberSetting targetDistance;

    public final NumberSetting lagDelay;

    public final NumberSetting postHitDelay;

    public final NumberSetting retreatDistance;

    private int retreatTicks;

    public final NumberSetting hitDistance = this.register(new NumberSetting("Дистанция удара", 3.0, 2.0, 5.0, 0.1, " blocks"));

    private long retreatUntilMillis;

    private final Deque<DelayedPacket> delayedMovement;

    public final BooleanSetting autoFirework;

    private LivingEntity lastTarget;

    public static ElytraResolverModule INSTANCE;

    public final NumberSetting retreatAngle = this.register(new NumberSetting("Угол отлёта", 35.0, 10.0, 70.0, 1.0, "°"));

    public final BooleanSetting testLags;

    private long nextFireworkMillis;

    private long lastAttackMillis;

    // $VF: Removed empty exception range
    private void releaseExpired(LocalPlayer player) {
        if (player != null && player.connection != null && !this.delayedMovement.isEmpty()) {
            long var2 = System.nanoTime();
            this.replaying = true;
            try {
                while (!this.delayedMovement.isEmpty() && this.delayedMovement.peekFirst().releaseAt <= var2) {
                    player.connection.send(this.delayedMovement.removeFirst().packet);
                }
            } finally {
                this.replaying = false;
            }
        }
    }

    public ElytraResolverModule() {
        super("ElytraResolver", "Flick Elytra resolver: prediction, anti-aim and leave logic", ModuleCategory.COMBAT, -1);
        this.retreatTicksSetting = this.register(new NumberSetting("Тики отлёта", 5.0, 1.0, 15.0, 1.0, " ticks"));
        this.targetDistance = this.register(new NumberSetting("Дальность поиска", 100.0, 6.0, 100.0, 1.0, " blocks"));
        this.retreatDistance = this.register(new NumberSetting("Дальность отлёта", 8.0, 7.0, 9.0, 0.5, " blocks"));
        this.postHitDelay = this.register(new NumberSetting("Задержка после удара", 1000.0, 500.0, 2000.0, 50.0, " ms"));
        this.autoFirework = this.register(new BooleanSetting("Автофейерверк", true));
        this.testLags = this.register(new BooleanSetting("Test Lags", false));
        this.lagDelay = this.register(new NumberSetting(
            "Задержка лагов", 
            300.0, 
            100.0, 
            1000.0, 
            25.0, 
            " ms").visibleWhen(this.testLags::getValue));
        this.delayedMovement = new ArrayDeque<>();
        this.lastAttackMillis = -1L;
        INSTANCE = this;
    }

    private boolean isFlying() {
        return mc.player != null && 
            mc.level != null && 
            mc.player.isFallFlying() && 
            mc.player.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA);
    }

    @Subscribe(priority = 1000)
    public void onPacketSend(PacketSendEvent event) {
        if (this.testLags.getValue() && 
            !this.replaying && 
            event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
            event.getPacket() instanceof ServerboundMovePlayerPacket && 
            this.isFlying()) {
            this.delayedMovement.addLast(new DelayedPacket(event.getPacket(), System.nanoTime() + this.lagDelayNanos()));
            event.cancel();
        }
    }

    @Subscribe(priority = -100)
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.player.PlayerTickEvent.Phase.PRE) {
            LocalPlayer player = mc.player;
            if (player != null && mc.level != null && player.isFallFlying() && player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                AuraModule auraModule;
                LivingEntity entity;
                label76: {
                    auraModule = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                    if (auraModule != null) {
                        LivingEntity target = auraModule.getTarget();
                        if (target instanceof LivingEntity) {
                            entity = target;
                            break label76;
                        }
                    }
                    entity = null;
                }
                LivingEntity lastTarget = entity;
                if (lastTarget != null && lastTarget.isAlive() && !lastTarget.isRemoved()) {
                    ElytraTargetModule enabled = ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
                    if (enabled != null && enabled.isBravo()) {
                        enabled.bravo().rotate(lastTarget);
                    } else {
                        if (lastTarget != this.lastTarget) {
                            this.retreatTicks = 0;
                            this.lastTarget = lastTarget;
                            this.lastAttackMillis = auraModule.getLastAttackMillis();
                            this.retreatUntilMillis = 0L;
                        }
                        long lastAttackMillis = auraModule.getLastAttackMillis();
                        if (lastAttackMillis > this.lastAttackMillis) {
                            this.lastAttackMillis = lastAttackMillis;
                            this.retreatUntilMillis = lastAttackMillis + this.postHitDelay.getValue().longValue();
                            this.retreatTicks = this.retreatTicksSetting.getValue().intValue();
                        }
                        if (this.autoFirework.getValue() && System.currentTimeMillis() >= this.nextFireworkMillis) {
                            ElytraHelperModule feature = ModuleManager.INSTANCE.getFeature(ElytraHelperModule.class);
                            if (feature != null && feature.useFireworkPacketForFlight()) {
                                this.nextFireworkMillis = System.currentTimeMillis() + 500L;
                            }
                        }
                        Vec3 vector = lastTarget.getEyePosition().add(lastTarget.getDeltaMovement().scale(1.5));
                        Vec3 vector2 = vector.subtract(player.getEyePosition());
                        if (System.currentTimeMillis() < this.retreatUntilMillis && 
                            player.distanceTo(lastTarget) < this.retreatDistance.getValue()) {
                            Vec3 vector3 = player.getEyePosition().subtract(vector);
                            Vec3 vector4 = new Vec3(vector3.x, 0.0, vector3.z);
                            if (vector4.lengthSqr() < 1.0E-5) {
                                Vec3 lookAngle = player.getLookAngle();
                                vector4 = new Vec3(lookAngle.x, 0.0, lookAngle.z);
                            }
                            double var17 = Math.tan(Math.toRadians(this.retreatAngle.getValue()));
                            Vec3 vector5 = vector4.lengthSqr() > 1.0E-5 ? new Vec3(vector4.x, vector4.length() * var17, vector4.z).normalize() : new Vec3(0.0, 1.0, 0.0);
                            this.setRotation(vector5);
                            if (this.retreatTicks > 0) {
                                this.retreatTicks--;
                            }
                        } else if (vector2.lengthSqr() > 1.0E-5) {
                            this.setRotation(vector2);
                        }
                    }
                } else {
                    this.retreatTicks = 0;
                    this.lastTarget = null;
                }
            } else {
                this.retreatTicks = 0;
                this.lastTarget = null;
            }
        }
    }

    private long lagDelayNanos() {
        return Math.max(1L, this.lagDelay.getValue().longValue()) * 1000000L;
    }

    @Override
    public void onEnable() {
        this.retreatTicks = 0;
        this.lastTarget = null;
        this.delayedMovement.clear();
        this.replaying = false;
        this.lastAttackMillis = -1L;
        this.retreatUntilMillis = 0L;
        this.nextFireworkMillis = 0L;
    }

    @Override
    public void onDisable() {
        this.flushMovement();
        this.retreatTicks = 0;
        this.lastTarget = null;
        this.replaying = false;
        this.lastAttackMillis = -1L;
        this.retreatUntilMillis = 0L;
    }

    @Subscribe(priority = 1000)
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && this.isFlying()) {
            if (event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                mc.player != null && 
                clientboundSetEntityMotionPacket.id() == mc.player.getId()) {
                event.cancel();
            } else if (event.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket && 
                clientboundExplodePacket.playerKnockback()
                .isPresent()) {
                event.cancel();
            }
        }
    }

    private void setRotation(Vec3 vector) {
        if (vector != null && !(vector.lengthSqr() < 1.0E-5) && mc.player != null) {
            float var2 = (float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0F;
            float var3 = (float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z))));
            RotationManager.setRotation(var2, var3);
        }
    }

    // $VF: Removed empty exception range
    private void flushMovement() {
        if (mc.player != null && mc.player.connection != null) {
            this.replaying = true;
            try {
                while (!this.delayedMovement.isEmpty()) {
                    mc.player.connection.send(this.delayedMovement.removeFirst().packet);
                }
            } finally {
                this.replaying = false;
            }
        } else {
            this.delayedMovement.clear();
        }
    }

    @Subscribe(priority = 1000)
    public void onGameTick(GameTickEvent event) {
        this.releaseExpired(event.getClient().player);
    }

    record DelayedPacket(Packet<?> packet, long releaseAt) {
    }
}
