package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import klodovka.klaifmvp.staff.StaffPacketCapture;
import net.minecraft.network.PacketDecoder;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PacketDecoder.class)
public abstract class PacketDecoderMixin {

    @WrapMethod(method = "decode")
    private void daamky$discardFailedFrame(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> list, Operation<Void> operation) throws Exception {
        int var5 = byteBuf.readerIndex();
        int var6 = list.size();
        try {
            operation.call(new Object[] { channelHandlerContext, byteBuf, list });
        } catch (Exception failure) {
            byteBuf.skipBytes(byteBuf.readableBytes());
            throw failure;
        }
        try {
            if (!StaffPacketCapture.watching(channelHandlerContext.channel().remoteAddress())) {
                return;
            }
            for (int index = var6; index < list.size(); index++) {
                if (list.get(index) instanceof ClientboundCustomPayloadPacket clientboundCustomPayloadPacket && 
                    clientboundCustomPayloadPacket.payload() instanceof DiscardedPayload discardedPayload) {
                    StaffPacketCapture.capture(
                        channelHandlerContext.channel()
                        .remoteAddress(), 
                        discardedPayload.id()
                        .toString(), 
                        byteBuf, 
                        var5, 
                        byteBuf.readerIndex() - var5);
                }
            }
        } catch (LinkageError | RuntimeException failure2) {
        }
    }
}
