package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.EntityMoveEvent;
import klodovka.klaifmvp.event.player.PlayerMotionEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTravelEvent;
import klodovka.klaifmvp.inventory.EquipmentSelector;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleEnableException;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.ProtocolVersion;
import klodovka.klaifmvp.util.ProtocolVersion.Version;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class AirStuckModule extends Module implements MinecraftAccess {

    private double peakY;

    private static final String RW_NEW = "ReallyWorld New";

    private float rwnAnchorPitch;

    private float rwnAnchorYaw;

    private boolean pendingChestplateSwap;

    private boolean rwnHolding;

    private Vec3 rwnSavedVelocity;

    private final MouseBindSetting bmwDescend;

    private final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "1.16.5 (360)", 
        "1.16.5 (360)", 
        "1.21.11", 
        "BMW", 
        "ReallyWorld New"));

    private static final int RW_NEW_REANCHOR_TICKS = 3;

    private volatile Vec3 frozenPos;

    private boolean bmwDescending;

    private final BooleanSetting swapToChestplate;

    private volatile boolean interrupted;

    private final NumberSetting bmwGroundDistance = this.register(new NumberSetting(
        "До земли", 
        0.5, 
        0.05, 
        1.0, 
        0.05, 
        " blocks").visibleWhen(() -> this.mode.is("BMW")));

    private volatile int rwnReanchorTicks;

    private static final int CHEST_ARMOR_SLOT = 6;

    private boolean bmwRecoveryJump;

    public static AirStuckModule INSTANCE;

    private volatile boolean rwnFrozen;

    private final NumberSetting auraDistance;

    private LocalPlayer activePlayer;

    private final BooleanSetting changeAuraDistance;

    private Vec3 rwnAnchorPosition;

    private volatile boolean frozen;

    private long bmwFreezeStartedNanos;

    private final BooleanSetting catchMoment;

    private int bmwReleaseTicks;

    private final BooleanSetting bmwCriticalRecovery;

    private final ModeSetting bmwReleaseMode = this.register(new ModeSetting("Режим BMW", "Бесконечный", "Бесконечный", "Сбрасывать").visibleWhen(() -> this.mode.is("BMW")));

    private Object activeLevel;

    @Subscribe(priority = 100)
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
            if (this.isRwNew()) {
                this.onRwNewPacketReceive(event);
            } else {
                if (event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                    mc.player != null && 
                    clientboundSetEntityMotionPacket.id() == mc.player.getId() && 
                    this.frozen && 
                    clientboundSetEntityMotionPacket.movement().y > 0.05) {
                    this.frozen = false;
                    this.frozenPos = null;
                    this.peakY = mc.player.getY();
                    this.bmwRecoveryJump = false;
                }
                if (event.getPacket() instanceof ClientboundRespawnPacket || 
                    event.getPacket() instanceof ClientboundSetHealthPacket clientboundSetHealthPacket && 
                    clientboundSetHealthPacket.getHealth() <= 0.0F) {
                    this.interrupted = true;
                }
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() != klodovka.klaifmvp.event.player.PlayerTickEvent.Phase.PRE) {
            return;
        }
        if (!this.canKeepSession()) {
            this.setEnabled(false);
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || this.isRwNew()) {
            return;
        }
        if (this.mode.is("BMW") && this.bmwDescending) {
            if (player.onGround() || this.surfaceGap(player) <= this.bmwGroundDistance.getValue()) {
                this.bmwDescending = false;
                this.setEnabled(false);
                return;
            }
        }
        if (this.mode.is("BMW") && this.frozen && player.onGround() && this.bmwCriticalRecovery.getValue()) {
            this.frozen = false;
            this.frozenPos = null;
            this.bmwRecoveryJump = true;
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x, 0.42, velocity.z);
            this.peakY = player.getY();
        }
        if (this.mode.is("BMW") && this.bmwReleaseTicks > 0) {
            if (--this.bmwReleaseTicks <= 0) {
                this.freezeAtCurrentPosition();
            }
        } else {
            if (this.frozen) {
                if (this.frozenPos != null) {
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = Math.max(player.fallDistance, 0.001F);
                    player.setPos(this.frozenPos.x, this.frozenPos.y, this.frozenPos.z);
                } else {
                    this.freezeAtCurrentPosition();
                }
            }
            if (this.mode.is("BMW") && 
                this.frozen && 
                this.bmwReleaseTicks == 0 && 
                this.bmwReleaseMode.is("Сбрасывать") && 
                System.nanoTime() - this.bmwFreezeStartedNanos >= 4100000000L) {
                this.frozen = false;
                this.bmwReleaseTicks = 1;
                Vec3 velocity = player.getDeltaMovement();
                player.setDeltaMovement(velocity.x, -0.08, velocity.z);
            }
        }
        if ((this.mode.is("BMW") || this.catchMoment.getValue())) {
            double currentY = player.getY();
            if (player.onGround()) {
                if (!this.bmwRecoveryJump) {
                    this.peakY = Double.NaN;
                    this.frozen = false;
                    this.frozenPos = null;
                }
                return;
            }
            if (!this.frozen) {
                this.bmwRecoveryJump = false;
                if (Double.isNaN(this.peakY) || currentY > this.peakY) {
                    this.peakY = currentY;
                } else if (currentY < this.peakY) {
                    this.frozen = true;
                    this.freezeAtCurrentPosition();
                    this.bmwFreezeStartedNanos = System.nanoTime();
                }
            }
        }
    }

    public float getKillAuraDistance() {
        return this.isEnabled() && this.changeAuraDistance.getValue() ? this.auraDistance.getValue().floatValue() : -1.0F;
    }

    public boolean isFrozen() {
        return this.isEnabled() && (this.isRwNew() ? this.rwnFrozen : this.frozen) && this.canKeepSession();
    }

    @Subscribe
    public void onMotion(PlayerMotionEvent event) {
        if (this.isRwNew() || !this.isFrozen() || this.frozenPos == null) {
            return;
        }
        event.cancel();
        if (this.mode.is("1.16.5 (360)")) {
            float yaw = RotationManager.isActive() ? RotationManager.getServerYaw() : mc.player.getYRot();
            float pitch = RotationManager.isActive() ? RotationManager.getServerPitch() : mc.player.getXRot();
            SilentPackets.sendSilentPacket(new PosRot(this.frozenPos.x, this.frozenPos.y, this.frozenPos.z, yaw, pitch, false, false));
        } else if (this.mode.is("BMW")) {
            float yaw = RotationManager.isActive() ? RotationManager.getServerYaw() : mc.player.getYRot();
            float pitch = RotationManager.isActive() ? RotationManager.getServerPitch() : mc.player.getXRot();
            SilentPackets.sendSilentPacket(new PosRot(this.frozenPos.x, this.frozenPos.y, this.frozenPos.z, yaw, pitch, false, false));
        }
    }

    @Subscribe
    public void onTravel(PlayerTravelEvent event) {
        if (!this.isRwNew() && this.isFrozen() && event.getEntity() == mc.player) {
            event.cancel();
        }
    }

    private void tickRwNew(LocalPlayer player) {
        if (this.rwnFrozen) {
            this.rwnHold(player);
        } else if (this.rwnReanchorTicks > 0) {
            if (--this.rwnReanchorTicks == 0) {
                this.rwnAnchorPosition = player.position();
                this.rwnAnchorYaw = player.getYRot();
                this.rwnAnchorPitch = player.getXRot();
                this.rwnFrozen = true;
                this.rwnHold(player);
            }
        } else {
            this.rwnSavedVelocity = player.getDeltaMovement();
            if (isRwNewFalling(player)) {
                this.rwnFreeze(player);
            }
        }
    }

    private void rwnHold(LocalPlayer player) {
        this.rwnHolding = true;
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setPos(this.rwnAnchorPosition.x, this.rwnAnchorPosition.y, this.rwnAnchorPosition.z);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static boolean isRwNewFalling(LocalPlayer player) {
        return player.isFallFlying() || !player.onGround() && player.getDeltaMovement().y < 0.0;
    }

    private boolean swapElytraToChestplate(LocalPlayer player) {
        if (player != null && 
            player.getItemBySlot(EquipmentSlot.CHEST)
            .is(Items.ELYTRA) && 
            !InventoryActionManager.isBusy() && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty()) {
            int bestSlot = EquipmentSelector.findBestSlot(player);
            return bestSlot == -1 ? false : InventoryActionManager.swapSlots(this, bestSlot, 6, false);
        } else {
            return false;
        }
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (this.isEnabled() && this.mode.is("BMW") && event.getAction() == 1 && this.bmwDescend.matches(event.getKey())) {
            this.bmwDescending = true;
            this.frozen = false;
            this.frozenPos = null;
            this.bmwReleaseTicks = 0;
            event.cancel();
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    public AirStuckModule() {
        super("AirStuck", "Lets you freeze in the air", ModuleCategory.MOVEMENT, -1);
        this.bmwDescend = this.register(new MouseBindSetting("Спуск", -1).visibleWhen(() -> this.mode.is("BMW")));
        this.bmwCriticalRecovery = this.register(new BooleanSetting("Восстановление критического", true).visibleWhen(() -> this.mode.is("BMW")));
        this.changeAuraDistance = this.register(new BooleanSetting("Change kill aura distance", false));
        this.auraDistance = this.register(new NumberSetting(
            "Kill aura distance", 
            3.5, 
            2.0, 
            6.0, 
            0.1, 
            " blocks").visibleWhen(this.changeAuraDistance::getValue));
        this.catchMoment = this.register(new BooleanSetting("Catch the moment", true).visibleWhen(() -> !this.mode.is("ReallyWorld New")));
        this.swapToChestplate = this.register(new BooleanSetting("Свап на нагрудник", false));
        this.peakY = Double.NaN;
        this.rwnSavedVelocity = Vec3.ZERO;
        this.rwnAnchorPosition = Vec3.ZERO;
        INSTANCE = this;
    }

    private void freezeAtCurrentPosition() {
        if (mc.player != null) {
            this.frozenPos = mc.player.position();
            if (this.mode.is("BMW")) {
                this.bmwFreezeStartedNanos = System.nanoTime();
            }
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.fallDistance = Math.max(mc.player.fallDistance, 0.001F);
        }
    }

    @Subscribe
    public void onMove(EntityMoveEvent event) {
        if (!this.isRwNew() && this.isFrozen()) {
            event.setMovePos(Vec3.ZERO);
        }
    }

    private boolean hasSupportedProtocol() {
        Version version = ProtocolVersion.currentVersion();
        return version != null && (this.mode.is("1.16.5 (360)") ? version.legacyFlight() : version.protocol() == 774);
    }

    @Override
    public void onDisable() {
        boolean var1 = (this.rwnHolding || this.isRwNew()) && mc.player != null && mc.player == this.activePlayer;
        if (var1) {
            this.releaseRwNew(mc.player);
        }
        if (!var1 && mc.player != null && mc.player == this.activePlayer && !mc.player.onGround()) {
            Vec3 deltaMovement = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(deltaMovement.x, Math.min(deltaMovement.y, -0.08), deltaMovement.z);
            mc.player.fallDistance = Math.max(mc.player.fallDistance, 0.001F);
        }
        this.interrupted = false;
        this.activePlayer = null;
        this.activeLevel = null;
        this.frozen = false;
        this.frozenPos = null;
        this.peakY = Double.NaN;
        this.bmwDescending = false;
        this.bmwReleaseTicks = 0;
        this.bmwRecoveryJump = false;
        this.pendingChestplateSwap = false;
        this.rwnFrozen = false;
        this.rwnReanchorTicks = 0;
        this.rwnHolding = false;
        super.onDisable();
    }

    @Subscribe
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.isEnabled() && this.isRwNew() && (this.rwnFrozen || this.rwnReanchorTicks > 0)) {
            event.setKeyPresses(Input.EMPTY);
            event.setMoveVector(Vec2.ZERO);
        }
    }

    @Subscribe
    public void onPacket(PacketSendEvent event) {
        if (this.isFrozen() && event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE) {
            if (!this.isRwNew()) {
                if (event.getPacket() instanceof ServerboundMovePlayerPacket) {
                    event.cancel();
                }
            } else {
                if (event.getPacket() instanceof ServerboundMovePlayerPacket || 
                    event.getPacket() instanceof ServerboundClientTickEndPacket) {
                    event.cancel();
                }
            }
        }
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.setEnabled(false);
    }

    private boolean canKeepSession() {
        return !this.interrupted && 
            mc.player != null && 
            mc.player == this.activePlayer && 
            mc.level != null && 
            mc.level == this.activeLevel && 
            mc.player.isAlive() && 
            !mc.player.isDeadOrDying();
    }

    private boolean isRwNew() {
        return this.mode.is("ReallyWorld New");
    }

    private void onRwNewPacketReceive(PacketReceiveEvent event) {
        if (mc.player != null) {
            if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
                if (this.rwnFrozen) {
                    mc.execute(() -> ChatMessages.info("§e[AirStuck] Сетбэк — переанкор"));
                    this.rwnFrozen = false;
                    this.rwnReanchorTicks = 3;
                }
            } else if (event.getPacket() instanceof ClientboundRespawnPacket || event.getPacket() instanceof ClientboundLoginPacket) {
                this.interrupted = true;
            } else if (this.rwnFrozen && 
                event.getPacket() instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                mc.player.getId() == clientboundSetEntityMotionPacket.id()) {
                event.cancel();
            }
        }
    }

    @Override
    public void onEnable() {
        if (mc.player != null && mc.level != null && mc.player.isAlive() && !mc.player.isDeadOrDying()) {
            super.onEnable();
            if (!this.isRwNew() && !this.hasSupportedProtocol()) {
                ChatMessages.info("Предупреждение: " + this.protocolWarning());
            }
            this.interrupted = false;
            this.activePlayer = mc.player;
            this.activeLevel = mc.level;
            this.frozenPos = null;
            this.bmwDescending = false;
            this.bmwReleaseTicks = 0;
            this.bmwRecoveryJump = false;
            this.bmwFreezeStartedNanos = System.nanoTime();
            this.pendingChestplateSwap = this.swapToChestplate.getValue() && 
                mc.player.getItemBySlot(EquipmentSlot.CHEST)
                .is(Items.ELYTRA) && 
                EquipmentSelector.findBestSlot(mc.player) != -1;
            if (this.pendingChestplateSwap && mc.gui.screen() == null && this.swapElytraToChestplate(mc.player)) {
                this.pendingChestplateSwap = false;
            }
            this.rwnFrozen = false;
            this.rwnReanchorTicks = 0;
            this.rwnHolding = false;
            if (this.isRwNew()) {
                this.frozen = false;
                this.peakY = Double.NaN;
                this.rwnSavedVelocity = mc.player.getDeltaMovement();
                if (isRwNewFalling(mc.player)) {
                    this.rwnFreeze(mc.player);
                }
            } else if (!this.catchMoment.getValue() && !this.mode.is("BMW")) {
                this.frozen = true;
                this.freezeAtCurrentPosition();
            } else {
                this.peakY = mc.player != null && !mc.player.onGround() ? mc.player.getY() : Double.NaN;
                this.frozen = false;
            }
        } else {
            throw new ModuleEnableException("AirStuck: дождитесь возрождения игрока");
        }
    }

    private double surfaceGap(LocalPlayer player) {
        if (mc.level == null) {
            return 8.0;
        } else {
            double var2 = player.getY() - 8.0;
            MutableBlockPos pos = new MutableBlockPos();
            for (int index = player.blockPosition().getY(); index >= var2; index--) {
                pos.set(player.blockPosition().getX(), index, player.blockPosition().getZ());
                BlockState blockState = mc.level.getBlockState(pos);
                if (!blockState.isAir() && blockState.isSolid()) {
                    return player.getY() - (index + 1.0);
                }
            }
            return 8.0;
        }
    }

    public boolean sendsFrozenRotation() {
        return this.isEnabled() && (this.mode.is("1.16.5 (360)") || this.mode.is("BMW"));
    }

    private void rwnFreeze(LocalPlayer player) {
        this.rwnAnchorPosition = player.position();
        this.rwnAnchorYaw = player.getYRot();
        this.rwnAnchorPitch = player.getXRot();
        this.rwnFrozen = true;
        this.rwnHold(player);
    }

    @Subscribe
    public void onGameTick(GameTickEvent event) {
        if (!this.canKeepSession()) {
            this.setEnabled(false);
        } else {
            if (!this.swapToChestplate.getValue() || !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                this.pendingChestplateSwap = false;
            }
            if (this.pendingChestplateSwap && mc.gui.screen() == null && this.swapElytraToChestplate(mc.player)) {
                this.pendingChestplateSwap = false;
            }
            if (this.isRwNew()) {
                this.tickRwNew(mc.player);
            } else if (this.rwnHolding) {
                this.releaseRwNew(mc.player);
            }
        }
    }

    private String protocolWarning() {
        String var1 = this.mode.is("1.16.5 (360)") ? "1.16.5 или 1.17.1" : "1.21.11";
        return ProtocolVersion.isViaFabricPlusLoaded() ? "Для этого режима AirStuck выберите " + var1 + " в ViaFabricPlus и переподключитесь к серверу." : "Для этого режима AirStuck установите ViaFabricPlus и выберите " + var1 + ".";
    }

    public boolean is360Mode() {
        return this.isEnabled() && this.mode.is("1.16.5 (360)");
    }

    private void releaseRwNew(LocalPlayer player) {
        boolean var2 = this.rwnFrozen;
        this.rwnFrozen = false;
        this.rwnReanchorTicks = 0;
        this.rwnHolding = false;
        if (player != null) {
            player.noPhysics = false;
            if (var2) {
                player.setPos(this.rwnAnchorPosition.x, this.rwnAnchorPosition.y, this.rwnAnchorPosition.z);
            }
            player.setDeltaMovement(this.rwnSavedVelocity == null ? Vec3.ZERO : this.rwnSavedVelocity);
            player.setNoGravity(false);
            float yRotO = this.rwnAnchorYaw + 0.012F;
            float xRotO = Mth.clamp(this.rwnAnchorPitch + 0.012F, -90.0F, 90.0F);
            player.setYRot(yRotO);
            player.setXRot(xRotO);
            player.yRotO = yRotO;
            player.xRotO = xRotO;
        }
    }
}
