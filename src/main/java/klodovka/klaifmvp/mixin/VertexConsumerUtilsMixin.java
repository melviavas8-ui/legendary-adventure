package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.vertex.VertexConsumerUtils", remap = false)
public class VertexConsumerUtilsMixin {

    @Unique
    private static volatile Object daamky$optimization$lastWriter;

    @WrapMethod(method = "convertOrLog")
    private static VertexBufferWriter daamky$optimization$cachedConvert(VertexConsumer daamky$optimization$lastWriter2, Operation<VertexBufferWriter> operation) {
        if (daamky$optimization$lastWriter2 == daamky$optimization$lastWriter && OptimizationOptions.writerCache()) {
            return (VertexBufferWriter) daamky$optimization$lastWriter2;
        } else {
            VertexBufferWriter vertexBufferWriter = (VertexBufferWriter) operation.call(new Object[] { daamky$optimization$lastWriter2 });
            if (vertexBufferWriter == daamky$optimization$lastWriter2) {
                daamky$optimization$lastWriter = daamky$optimization$lastWriter2;
            }
            return vertexBufferWriter;
        }
    }
}
