package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.DecoderException;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.event.PacketEventDispatcher;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.module.impl.combat.CriticalsModule;
import klodovka.klaifmvp.module.impl.movement.GrimGlideModule;
import klodovka.klaifmvp.rotation.SentMovementState;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionMixin {

    @Unique
    private volatile boolean daamky$silentPacketsUnavailable;

    @Unique
    private volatile boolean daamky$sendEventsUnavailable;

    @Unique
    private volatile boolean daamky$receiveEventsUnavailable;

    @Unique
    private volatile boolean daamky$movementTrackingUnavailable;

    @Unique
    private volatile boolean daamky$grimGlideUnavailable;

    private static final int MAX_SUPPRESSED_TRANSFER_ERRORS = 25;

    @Unique
    private volatile int daamky$suppressedTransferErrors;

    @Shadow
    public abstract PacketListener getPacketListener();

    @Unique
    private boolean daamky$isStatusConnection() {
        PacketListener packetListener = this.getPacketListener();
        return packetListener != null && packetListener.protocol() == ConnectionProtocol.STATUS;
    }

    @Unique
    private static void daamky$reportPacketHookFailure(String var0, LinkageError failure) {
        LoggerFactory.getLogger("DaamkyNetwork")
            .error("Disabled Daamky {} for this connection because a required class could not load; vanilla networking continues", var0, failure);
    }

    @Unique
    private Packet<?> daamky$replaceGrimGlidePacket(Packet<?> packet) {
        if (!this.daamky$grimGlideUnavailable && packet instanceof ServerboundMovePlayerPacket) {
            try {
                Minecraft client = Minecraft.getInstance();
                if (client.isSameThread() && 
                    client.getConnection() != null && 
                    client.getConnection()
                    .getConnection() == (Object) (Object) (Object) this) {
                    GrimGlideModule enabled = GrimGlideModule.getEnabled();
                    return enabled == null ? packet : enabled.outgoing(packet);
                } else {
                    return packet;
                }
            } catch (LinkageError failure) {
                this.daamky$grimGlideUnavailable = true;
                daamky$reportPacketHookFailure("GrimGlide packet replacement", failure);
                return packet;
            }
        } else {
            return packet;
        }
    }

    @WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V")
    private void wrapSend(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean var3, Operation<Void> operation) {
        if (!(packet instanceof ServerboundAttackPacket serverboundAttackPacket && serverboundAttackPacket.entityId() == -99999)) {
            if (!BotManager.INSTANCE.allowsPacketEvents((Connection) (Object) (Object) (Object) this)) {
                operation.call(new Object[] { packet, channelFutureListener, var3 });
            } else if (this.daamky$isStatusConnection()) {
                operation.call(new Object[] { packet, channelFutureListener, var3 });
            } else {
                boolean var17 = false;
                if (!this.daamky$silentPacketsUnavailable) {
                    try {
                        var17 = SilentPackets.consumeSilent(packet);
                    } catch (LinkageError failure) {
                        this.daamky$silentPacketsUnavailable = true;
                        daamky$reportPacketHookFailure("silent packet tracking", failure);
                    }
                }
                if (var17) {
                    try {
                        CriticalsModule.beforeSilentPacketStatic(packet);
                    } catch (LinkageError failure2) {
                    }
                }
                Packet packet2 = this.daamky$replaceGrimGlidePacket(packet);
                Packet packet3 = packet2;
                boolean var7 = false;
                if (!var17 && !this.daamky$sendEventsUnavailable) {
                    try {
                        if (PacketEventDispatcher.hasSendListeners()) {
                            PacketSendEvent event = PacketEventDispatcher.callSendPre((Connection) (Object) (Object) (Object) this, packet2);
                            if (event.isCancelled()) {
                                return;
                            }
                            packet3 = event.getPacket();
                            var7 = true;
                        }
                    } catch (LinkageError failure3) {
                        this.daamky$sendEventsUnavailable = true;
                        daamky$reportPacketHookFailure("outgoing packet events", failure3);
                    }
                }
                operation.call(new Object[] { packet3, channelFutureListener, var3 });
                try {
                    SentSprintState.recordSent(packet3);
                } catch (LinkageError failure4) {
                }
                try {
                    CriticalsModule.onPacketSentStatic(packet3);
                } catch (LinkageError failure5) {
                }
                if (!this.daamky$movementTrackingUnavailable) {
                    try {
                        SentMovementState.recordSent((Connection) (Object) (Object) (Object) this, packet3);
                    } catch (LinkageError failure6) {
                        this.daamky$movementTrackingUnavailable = true;
                        daamky$reportPacketHookFailure("Daamky movement tracking", failure6);
                    }
                }
                if (var7 && !this.daamky$sendEventsUnavailable) {
                    try {
                        PacketEventDispatcher.callSendPost((Connection) (Object) (Object) (Object) this, packet3);
                    } catch (LinkageError failure7) {
                        this.daamky$sendEventsUnavailable = true;
                        daamky$reportPacketHookFailure("outgoing packet events", failure7);
                    }
                }
            }
        }
    }

    @Inject(method = "setupInboundProtocol", at = @At("HEAD"))
    private void daamky$resetTransferErrorBudget(ProtocolInfo<?> protocolInfo, PacketListener packetListener, CallbackInfo callback) {
        this.daamky$suppressedTransferErrors = 0;
    }

    @WrapMethod(method = "exceptionCaught(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Throwable;)V")
    private void wrapExceptionCaught(ChannelHandlerContext channelHandlerContext, Throwable failure, Operation<Void> operation) {
        if (!this.isBenignTransferDecodeError(failure)) {
            operation.call(new Object[] { channelHandlerContext, failure });
        }
    }

    private boolean isBenignTransferDecodeError(Throwable failure) {
        PacketListener packetListener = this.getPacketListener();
        if (packetListener == null || packetListener.protocol() != ConnectionProtocol.CONFIGURATION) {
            this.daamky$suppressedTransferErrors = 0;
            return false;
        } else if (!isTransferDecodeError(failure)) {
            return false;
        } else if (this.daamky$suppressedTransferErrors >= 25) {
            return false;
        } else {
            this.daamky$suppressedTransferErrors++;
            if (this.daamky$suppressedTransferErrors == 1) {
                LoggerFactory.getLogger("DaamkyNetwork")
                    .warn("Discarded a malformed frame during configuration/server transfer: {}", failure.toString());
            }
            return true;
        }
    }

    private static boolean isTransferDecodeError(Throwable failure) {
        for (Throwable failure2 = failure; failure2 != null; failure2 = failure2.getCause()) {
            if (failure2 instanceof DecoderException) {
                String message = failure2.getMessage();
                if (message != null && 
                    (message.contains("Received unknown packet id") || 
                    message.contains("Failed to decode packet") || 
                    message.contains("Not enough bytes in buffer"))) {
                    return true;
                }
            }
        }
        return false;
    }

    @WrapMethod(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V")
    private void wrapReceive(ChannelHandlerContext channelHandlerContext, Packet<?> packet, Operation<Void> operation) {
        boolean var4 = false;
        if (!this.daamky$isStatusConnection() && 
            !this.daamky$receiveEventsUnavailable && 
            BotManager.INSTANCE.allowsPacketEvents((Connection) (Object) (Object) (Object) this)) {
            try {
                if (PacketEventDispatcher.hasReceiveListeners()) {
                    if (PacketEventDispatcher.callReceivePre((Connection) (Object) (Object) (Object) this, packet)) {
                        return;
                    }
                    var4 = true;
                }
            } catch (LinkageError failure) {
                this.daamky$receiveEventsUnavailable = true;
                daamky$reportPacketHookFailure("incoming packet events", failure);
            }
        }
        operation.call(new Object[] { channelHandlerContext, packet });
        if (var4 && !this.daamky$receiveEventsUnavailable) {
            try {
                PacketEventDispatcher.callReceivePost((Connection) (Object) (Object) (Object) this, packet);
            } catch (LinkageError failure2) {
                this.daamky$receiveEventsUnavailable = true;
                daamky$reportPacketHookFailure("incoming packet events", failure2);
            }
        }
    }
}
