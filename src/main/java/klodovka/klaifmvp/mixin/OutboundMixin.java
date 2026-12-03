package klodovka.klaifmvp.mixin;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.PendingWriteQueue;
import io.netty.handler.codec.EncoderException;
import java.nio.channels.ClosedChannelException;
import net.minecraft.network.PacketEncoder;
import net.minecraft.network.UnconfiguredPipelineHandler.Outbound;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Outbound.class)
public abstract class OutboundMixin extends ChannelOutboundHandlerAdapter {

    @Unique
    private PendingWriteQueue daamky$keepAlives;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void daamky$waitForEncoder(ChannelHandlerContext channelHandlerContext, Object var2, ChannelPromise channelPromise, CallbackInfo callback) {
        if (var2 instanceof ServerboundKeepAlivePacket) {
            callback.cancel();
            if (!channelHandlerContext.channel().isActive()) {
                channelPromise.tryFailure(new ClosedChannelException());
            } else {
                if (this.daamky$keepAlives == null) {
                    this.daamky$keepAlives = new PendingWriteQueue(channelHandlerContext);
                }
                if (this.daamky$keepAlives.size() >= 32) {
                    channelPromise.tryFailure(new EncoderException("Too many KeepAlive replies during protocol transition"));
                } else {
                    this.daamky$keepAlives.add(var2, channelPromise);
                }
            }
        }
    }

    public void handlerRemoved(ChannelHandlerContext channelHandlerContext) throws Exception {
        PendingWriteQueue pendingWriteQueue = this.daamky$keepAlives;
        this.daamky$keepAlives = null;
        if (pendingWriteQueue != null) {
            if (channelHandlerContext.channel().isActive() && channelHandlerContext.pipeline().get("encoder") instanceof PacketEncoder) {
                pendingWriteQueue.removeAndWriteAll();
                channelHandlerContext.flush();
            } else {
                pendingWriteQueue.removeAndFailAll(new ClosedChannelException());
            }
        }
        super.handlerRemoved(channelHandlerContext);
    }
}
