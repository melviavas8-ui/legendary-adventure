package klodovka.klaifmvp.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPositionResolverMixin {

    @Shadow
    private ClientLevel level;

    @Inject(method = "handleMoveEntity", at = @At("TAIL"))
    private void daamky$resolveMove(ClientboundMoveEntityPacket clientboundMoveEntityPacket, CallbackInfo callback) {
        Entity entity = clientboundMoveEntityPacket.getEntity(this.level);
        if (entity instanceof Player) {
            InterpolationHandler interpolation = entity.getInterpolation();
            PositionAndRotation positionAndRotation = interpolation == null ? null : interpolation.target();
            float var6 = clientboundMoveEntityPacket.hasRotation() ? clientboundMoveEntityPacket.getYRot() : (positionAndRotation != null ? positionAndRotation.yRot() : entity.getYRot());
            float var7 = clientboundMoveEntityPacket.hasRotation() ? clientboundMoveEntityPacket.getXRot() : (positionAndRotation != null ? positionAndRotation.xRot() : entity.getXRot());
            ((EntityRotationAccessor) entity).daamky$resolve(var6, var7);
        }
    }

    @Inject(method = "handleEntityPositionSync", at = @At("TAIL"))
    private void daamky$resolveSync(ClientboundEntityPositionSyncPacket clientboundEntityPositionSyncPacket, CallbackInfo callback) {
        Entity entity = this.level.getEntity(clientboundEntityPositionSyncPacket.id());
        if (entity instanceof Player) {
            ((EntityRotationAccessor) entity).daamky$resolve(clientboundEntityPositionSyncPacket.yRot(), clientboundEntityPositionSyncPacket.xRot());
        }
    }
}
