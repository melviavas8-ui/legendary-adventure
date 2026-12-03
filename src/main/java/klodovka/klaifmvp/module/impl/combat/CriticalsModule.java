package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.combat.CombatInteractions;
import klodovka.klaifmvp.combat.MovementPacketBatch;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class CriticalsModule extends Module {

    private static final double ACCELERATION_MIN_Y = -0.15;

    private static final double ACCELERATION_MAX_Y = -0.085;

    private static final double POSITION_OFFSET = 1.0E-9;

    private int clientTick;

    private boolean movementSentThisTick;

    private boolean sendingSyntheticMovement;

    private double lastSentMovementY;

    private static final float ACCELERATION_RANGE = 2.5F;

    private static final float CRITICAL_FALL_DISTANCE = 0.001F;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "ReallyWorld", "ReallyWorld").configKey("Режим"));

    private static final float ACCELERATION_TIMER = 0.6F;

    private final MovementPacketBatch<Packet<?>> packetState;

    private int lastSentMovementTick;

    private final BooleanSetting boost = this.register(new BooleanSetting("Boost", false));

    public static boolean isInWeb(LocalPlayer player) {
        return player != null && player.level() != null && isInsideCobweb(player);
    }

    public static void onAttackPreStatic(Entity entity) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null) {
            enabled.onAttackPre(entity);
        }
    }

    private static void ensureCriticalFallDistance(LocalPlayer player) {
        if (player.fallDistance <= 0.0) {
            player.fallDistance = 0.001F;
        }
    }

    public float timerSpeedOverride() {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && 
            client.player != null && 
            !client.player.isFallFlying() && 
            !client.player.isInWater() && 
            !client.player.isInLava() && 
            this.boost.getValue() && 
            this.usesSlowFallingMode(client.player) && 
            client.player.hasEffect(MobEffects.SLOW_FALLING) && 
            !client.player.onGround()) {
            LivingEntity entity = AuraModule.target;
            if (entity != null && !(entity.distanceTo(client.player) > 2.5F)) {
                double var3 = client.player.getDeltaMovement().y;
                return var3 <= -0.085 && var3 >= -0.15 ? 0.6F : Float.NaN;
            } else {
                return Float.NaN;
            }
        } else {
            return Float.NaN;
        }
    }

    public static boolean criticalWindow(LocalPlayer player) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled == null || player == null || !validAttackEnvironment(player) || player.onGround() || player.isSprinting()) {
            return false;
        } else {
            return enabled.usesSlowFallingMode(player) && 
                player.hasEffect(MobEffects.SLOW_FALLING) ? player.fallDistance > 0.0 && 
                (player.getDeltaMovement().y < -1.0E-4 || 
                player.getY() < player.yo - 1.0E-4) : (player.getDeltaMovement().y < -1.0E-4 || 
                player.getY() < player.yo - 1.0E-4) && 
                player.fallDistance > 0.0;
        }
    }

    @Override
    public void onDisable() {
        this.flushDeferredPackets();
        this.resetPacketState();
        this.sendingSyntheticMovement = false;
        this.movementSentThisTick = false;
    }

    @Override
    public void onEnable() {
        this.resetPacketState();
        this.sendingSyntheticMovement = false;
        this.movementSentThisTick = false;
    }

    public void beforeSilentPacket(Packet<?> packet) {
        if (packet instanceof ServerboundPongPacket) {
            this.packetState.flushPongs(SilentPackets::sendSilentPacket);
        }
    }

    // $VF: Removed empty exception range
    private void sendSyntheticMovement(Packet<?> packet) {
        if (!this.sendingSyntheticMovement) {
            this.sendingSyntheticMovement = true;
            try {
                SilentPackets.sendSilentPacket(packet);
            } finally {
                this.sendingSyntheticMovement = false;
            }
        }
    }

    private void flushDeferredPackets() {
        this.packetState.flush(SilentPackets::sendSilentPacket);
    }

    public void onAttackPre(Entity entity) {
        if (this.isEnabled() && entity instanceof LivingEntity) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && 
                client.level != null && 
                player.connection != null && 
                player.connection.getConnection()
                .isConnected() && 
                !player.isFallFlying() && 
                !player.isInWater()) {
                double x = player.getX();
                double y = player.getY();
                double z = player.getZ();
                if (isInsideCobweb(player)) {
                    this.sendSyntheticMovement(new Pos(x, y - 1.0E-9, z, false, player.horizontalCollision));
                    ensureCriticalFallDistance(player);
                }
            }
        }
    }

    public boolean usesSlowFallingMode(Player player) {
        return this.isEnabled() && player != null && player.hasEffect(MobEffects.SLOW_FALLING) && !player.isFallFlying();
    }

    public static boolean validAttackEnvironment(LocalPlayer player) {
        return player != null && 
            !player.hasEffect(MobEffects.LEVITATION) && 
            !player.hasEffect(MobEffects.BLINDNESS) && 
            !player.isEyeInFluid(FluidTags.WATER) && 
            !player.isEyeInFluid(FluidTags.LAVA) && 
            !isInWeb(player) && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.onClimbable() && 
            !player.isPassenger();
    }

    public static boolean ready(LocalPlayer player, long var1, boolean var3, boolean var4, boolean var5) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null && player != null) {
            float attackStrengthScale = player.getAttackStrengthScale(var5 ? ServerTickClock.INSTANCE.reallyWorldAttackAdjustTicks() : 0.5F);
            if (var1 >= 450L && !(attackStrengthScale <= 0.9F)) {
                Minecraft client = Minecraft.getInstance();
                if (CombatInteractions.isJumpBlockedByCeiling(client, player)) {
                    return true;
                } else if (isInWeb(player)) {
                    return true;
                } else {
                    boolean var9 = validAttackEnvironment(player);
                    boolean var10 = player.input != null && player.input.keyPresses.jump() || !player.onGround();
                    return !var3 || !var9 || var4 && !var10 || criticalWindow(player);
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isMovementKeyDown() {
        Minecraft client = Minecraft.getInstance();
        return client.options.keyUp.isDown() || 
            client.options.keyDown.isDown() || 
            client.options.keyLeft.isDown() || 
            client.options.keyRight.isDown() || 
            client.options.keyJump.isDown();
    }

    public void onPacketSent(Packet<?> packet) {
        if (this.isEnabled()) {
            if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket && serverboundMovePlayerPacket.hasPosition()) {
                double lastSentMovementY = serverboundMovePlayerPacket.getY(Double.NaN);
                if (Double.isFinite(lastSentMovementY)) {
                    this.lastSentMovementY = lastSentMovementY;
                    this.lastSentMovementTick = this.clientTick;
                }
                this.movementSentThisTick = true;
            }
            if (packet instanceof ServerboundClientTickEndPacket) {
                this.packetState.endTick(SilentPackets::sendSilentPacket);
            }
        }
    }

    @Subscribe
    public void onGameTick(GameTickEvent event) {
        this.onClientTickStart();
    }

    public void onAttackPost(Entity entity) {
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.flushDeferredPackets();
        this.resetPacketState();
    }

    private void resetPacketState() {
        this.packetState.reset();
        this.lastSentMovementY = Double.NaN;
        this.lastSentMovementTick = Integer.MIN_VALUE;
        this.movementSentThisTick = false;
    }

    public CriticalsModule() {
        super("Criticals", "Наносит критические удары без надобности прыгать", ModuleCategory.COMBAT, -1);
        this.lastSentMovementY = Double.NaN;
        this.lastSentMovementTick = Integer.MIN_VALUE;
        this.packetState = new MovementPacketBatch<>();
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            this.onPlayerPreTick();
        }
    }

    public static void onAttackPostStatic(Entity entity) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null) {
            enabled.onAttackPost(entity);
        }
    }

    private static boolean isInsideCobweb(Player player) {
        if (player != null && player.level() != null) {
            AABB boundingBox = player.getBoundingBox();
            int var2 = Mth.floor(boundingBox.minX);
            int var3 = Mth.floor(boundingBox.minY);
            int var4 = Mth.floor(boundingBox.minZ);
            int var5 = Mth.floor(boundingBox.maxX);
            int var6 = Mth.floor(boundingBox.maxY);
            int var7 = Mth.floor(boundingBox.maxZ);
            MutableBlockPos pos = new MutableBlockPos();
            for (int index = var2; index <= var5; index++) {
                for (int index2 = var3; index2 <= var6; index2++) {
                    for (int index3 = var4; index3 <= var7; index3++) {
                        if (player.level().getBlockState(pos.set(index, index2, index3)).is(Blocks.COBWEB)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } else {
            return false;
        }
    }

    public boolean allowsAuraCritical(Player player) {
        if (!this.isEnabled() || player == null) {
            return false;
        }
        if (isInsideCobweb(player)) {
            return true;
        }
        return this.usesSlowFallingMode(player) && 
            !player.onGround() && 
            !player.isInWater() && 
            !player.isInLava() && 
            player.fallDistance > 0.0;
    }

    @Subscribe(priority = 3)
    public void onPacketSend(PacketSendEvent event) {
        if (this.isEnabled() && !event.isCancelled() && event.getPhase() == Phase.PRE) {
            Packet packet = event.getPacket();
            if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                this.packetState.movement(
                    serverboundMovePlayerPacket.hasPosition(), 
                    serverboundMovePlayerPacket.getX(Double.NaN), 
                    serverboundMovePlayerPacket.getY(Double.NaN), 
                    serverboundMovePlayerPacket.getZ(Double.NaN), 
                    this.clientTick);
            } else if (packet instanceof ServerboundAttackPacket) {
                if (this.packetState.interaction(packet, false, this.shouldDeferSlowFallingPackets())) {
                    event.cancel();
                }
            } else {
                if (packet instanceof ServerboundPongPacket && 
                    this.packetState.pong(packet, this.isMovementKeyDown() && 
                    this.shouldDeferSlowFallingPackets(), SilentPackets::sendSilentPacket)) {
                    event.cancel();
                }
            }
        }
    }

    public void onPlayerPreTick() {
        if (this.isEnabled() && !this.shouldDeferSlowFallingPackets()) {
            this.flushDeferredPackets();
        }
    }

    public static void onPacketSentStatic(Packet<?> packet) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null) {
            enabled.onPacketSent(packet);
        }
    }

    public static void beforeSilentPacketStatic(Packet<?> packet) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null) {
            enabled.beforeSilentPacket(packet);
        }
    }

    private boolean shouldDeferSlowFallingPackets() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (!this.usesSlowFallingMode(player) || 
            player == null || 
            player.connection == null || 
            player.onGround() || 
            player.isInWater() || 
            player.isInLava() || 
            AuraModule.target == null || 
            !this.packetState.descending() || 
            isInsideCobweb(player)) {
            return false;
        } else {
            return this.movementSentThisTick ? false : this.isMovementKeyDown() || this.packetState.recentSmallMovement(this.clientTick);
        }
    }

    public void onClientTickStart() {
        if (this.isEnabled()) {
            this.clientTick++;
            this.movementSentThisTick = false;
            this.packetState.flushPongs(SilentPackets::sendSilentPacket);
        }
    }

    public static boolean active() {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        return enabled != null && (enabled.mode.is("ReallyWorld") || enabled.mode.is("Reallyworld"));
    }
}
