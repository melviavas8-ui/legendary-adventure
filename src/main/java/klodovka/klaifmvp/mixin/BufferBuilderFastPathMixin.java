package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BufferBuilder.class)
public class BufferBuilderFastPathMixin implements BufferBuilderFastPathAccessor {

    @Shadow
    private int vertices;

    @Shadow
    @Final
    private int vertexSize;

    @Shadow
    private long vertexPointer;

    @Shadow
    @Final
    private ByteBufferBuilder buffer;

    @Shadow
    private int elementsToFill;

    @Shadow
    @Final
    private VertexFormat format;

    @Override
    public boolean daamky$optimization$accepts(VertexFormat vertexFormat) {
        return vertexFormat == this.format;
    }

    @Override
    public void daamky$optimization$push(long var1, int var3) {
        int var4 = var3 * this.vertexSize;
        long var5 = this.buffer.reserve(var4);
        MemoryUtil.memCopy(var1, var5, var4);
        this.vertices += var3;
        this.vertexPointer = var5 + var4 - this.vertexSize;
        this.elementsToFill = 0;
    }
}
