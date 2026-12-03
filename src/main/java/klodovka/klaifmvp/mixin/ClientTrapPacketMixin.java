package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.module.impl.misc.ServerHelperModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.module.impl.visual.SmoothCameraModule;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientTrapPacketMixin {

    @Unique
    private float daamky$savedYaw;

    @Unique
    private float daamky$savedPitch;

    @Unique
    private boolean daamky$shouldRestoreRotation;

    @Unique
    private LocalPlayer daamky$teleportPlayer;

    @Unique
    private Vec3 daamky$beforeTeleport;

    @Unique
    private Vec3 daamky$beforeTeleportCamera;

    @Unique
    private void daamky$captureTrapPacket(Packet<?> packet) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread() && client.getConnection() == (Object) (Object) (Object) this) {
            ServerHelperModule enabled = ModuleManager.INSTANCE.getEnabled(ServerHelperModule.class);
            if (enabled != null) {
                enabled.captureTrapPacket(packet);
            }
        }
    }

    @Inject(method = "handleBlockUpdate", at = @At("HEAD"))
    private void daamky$trapBlock(ClientboundBlockUpdatePacket clientboundBlockUpdatePacket, CallbackInfo callback) {
        this.daamky$captureTrapPacket(clientboundBlockUpdatePacket);
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("HEAD"))
    private void daamky$trapSection(ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket, CallbackInfo callback) {
        this.daamky$captureTrapPacket(clientboundSectionBlocksUpdatePacket);
    }

    @Inject(method = "handleSoundEvent", at = @At("HEAD"))
    private void daamky$trapSound(ClientboundSoundPacket clientboundSoundPacket, CallbackInfo callback) {
        this.daamky$captureTrapPacket(clientboundSoundPacket);
    }

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void daamky$sellContent(ClientboundContainerSetContentPacket clientboundContainerSetContentPacket, CallbackInfo callback) {
        AutoSellModule.serverMenuUpdated(clientboundContainerSetContentPacket.containerId(), true);
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void daamky$sellSlot(ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket, CallbackInfo callback) {
        AutoSellModule.serverMenuUpdated(clientboundContainerSetSlotPacket.getContainerId(), false);
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void daamky$captureTeleport(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread()) {
            this.daamky$teleportPlayer = null;
            if (SmoothCameraModule.getEnabled() != null && 
                !FreeCamModule.isActive() && 
                client.player != null && 
                client.player.tickCount >= 5) {
                Camera camera = client.gameRenderer.mainCamera();
                if (camera.isInitialized() && camera.entity() == client.player) {
                    this.daamky$teleportPlayer = client.player;
                    this.daamky$beforeTeleport = client.player.position();
                    this.daamky$beforeTeleportCamera = camera.position();
                }
            }
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void daamky$animateTeleport(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = this.daamky$teleportPlayer;
        this.daamky$teleportPlayer = null;
        SmoothCameraModule enabled = SmoothCameraModule.getEnabled();
        if (enabled != null && 
            player != null && 
            player == client.player && 
            this.daamky$beforeTeleport.distanceToSqr(player.position()) >= 0.25) {
            enabled.onTeleport(player, this.daamky$beforeTeleportCamera);
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void daamky$captureRotationOnSetback(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket, CallbackInfo callback) {
        if (NoClipModule.isReallyWorldFlyActive()) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                this.daamky$savedYaw = client.player.getYRot();
                this.daamky$savedPitch = client.player.getXRot();
                this.daamky$shouldRestoreRotation = true;
            }
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void daamky$restoreRotationOnSetback(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket, CallbackInfo callback) {
        if (this.daamky$shouldRestoreRotation) {
            this.daamky$shouldRestoreRotation = false;
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                client.player.setYRot(this.daamky$savedYaw);
                client.player.setXRot(this.daamky$savedPitch);
                client.player.yRotO = this.daamky$savedYaw;
                client.player.xRotO = this.daamky$savedPitch;
                client.player.yHeadRot = this.daamky$savedYaw;
                client.player.yHeadRotO = this.daamky$savedYaw;
                client.player.yBodyRot = this.daamky$savedYaw;
                client.player.yBodyRotO = this.daamky$savedYaw;
            }
        }
    }

    @Inject(method = "handleRotatePlayer", at = @At("HEAD"), cancellable = true)
    private void daamky$cancelForcedRotation(ClientboundPlayerRotationPacket clientboundPlayerRotationPacket, CallbackInfo callback) {
        if (NoClipModule.isReallyWorldFlyActive()) {
            callback.cancel();
        }
    }
}
