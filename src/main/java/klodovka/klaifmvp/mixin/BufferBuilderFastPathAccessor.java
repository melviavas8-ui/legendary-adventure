package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BufferBuilder.class)
public interface BufferBuilderFastPathAccessor {

    @Invoker("daamky$optimization$accepts")
    boolean daamky$optimization$accepts(VertexFormat vertexFormat);

    @Invoker("daamky$optimization$push")
    void daamky$optimization$push(long var1, int var3);
}
