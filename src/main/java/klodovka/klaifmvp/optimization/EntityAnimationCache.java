package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import klodovka.klaifmvp.mixin.EntityAnimationAccessor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class EntityAnimationCache {

    private static ByteBufferBuilder scratch;

    private static ByteBuffer emitBuffer;

    public static long frame;

    private static final Set<Holder> HOLDERS = Collections.newSetFromMap(new WeakHashMap<>());

    private static void emit(
        Capture capture, 
        VertexFormat vertexFormat, 
        float var2, 
        float var3, 
        float var4, 
        VertexConsumer vertexConsumer) {
        int vertexSize = vertexFormat.getVertexSize();
        int var7 = VertexOffsets.positionOffset(vertexFormat);
        int var8 = capture.count * vertexSize;
        if (emitBuffer == null) {
            emitBuffer = MemoryUtil.memAlloc(Math.max(16384, var8));
        }
        if (emitBuffer.capacity() < var8) {
            emitBuffer = MemoryUtil.memRealloc(emitBuffer, var8 * 2);
        }
        long var9 = MemoryUtil.memAddress0(emitBuffer);
        MemoryUtil.memCopy(MemoryUtil.memAddress0(capture.data), var9, var8);
        long var11 = var9 + var7;
        for (long var13 = var9 + var8; var11 < var13; var11 += vertexSize) {
            MemoryUtil.memPutFloat(var11, MemoryUtil.memGetFloat(var11) + var2);
            MemoryUtil.memPutFloat(var11 + 4L, MemoryUtil.memGetFloat(var11 + 4L) + var3);
            MemoryUtil.memPutFloat(var11 + 8L, MemoryUtil.memGetFloat(var11 + 8L) + var4);
        }
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            SodiumVertexBridge.push(vertexConsumer, memoryStack, var9, capture.count, vertexFormat);
        } catch (Throwable failure) {
            if (memoryStack != null) {
                try {
                    memoryStack.close();
                } catch (Throwable failure2) {
                    failure.addSuppressed(failure2);
                }
            }
            throw failure;
        }
        if (memoryStack != null) {
            memoryStack.close();
        }
    }

    public static void clear() {
        for (Holder holder : HOLDERS) {
            holder.captures.clear();
        }
        HOLDERS.clear();
        if (scratch != null) {
            scratch.close();
            scratch = null;
        }
        if (emitBuffer != null) {
            MemoryUtil.memFree(emitBuffer);
            emitBuffer = null;
        }
        frame = 0L;
    }

    public static boolean render(
        Entity entity, 
        Object model, 
        RenderType renderType, 
        UvMapping map, 
        Matrix4f matrix, 
        VertexConsumer vertexConsumer, 
        Consumer<VertexConsumer> consumer) {
        if (entity instanceof Avatar) {
            return false;
        } else {
            float x = matrix.m30();
            float y = matrix.m31();
            float z = matrix.m32();
            float var10 = OptimizationOptions.entityAnimDistance();
            if (!(x * x + y * y + z * z <= var10 * var10) && SodiumVertexBridge.accepts(vertexConsumer, renderType.format())) {
                EntityAnimationAccessor entityAnimationAccessor = (EntityAnimationAccessor) entity;
                Holder holder = entityAnimationAccessor.daamky$optimization$anim();
                if (holder == null) {
                    holder = new Holder();
                    entityAnimationAccessor.daamky$optimization$anim(holder);
                }
                HOLDERS.add(holder);
                Capture capture = find(holder, model, renderType, map);
                long tick = entity.level().getGameTime();
                if (capture.tick != tick) {
                    if (scratch == null) {
                        scratch = new ByteBufferBuilder(16384);
                    }
                    BufferBuilder builder = VertexOffsets.create(scratch, renderType);
                    consumer.accept(map == null ? builder : map.wrap(builder));
                    capture.count = 0;
                    try (MeshData meshData = builder.build()) {
                        if (meshData != null) {
                            ByteBuffer buffer = meshData.vertexBuffer();
                            int var19 = buffer.remaining();
                            if (capture.data == null || capture.data.capacity() < var19) {
                                capture.data = ByteBuffer.allocateDirect(var19 * 2);
                            }
                            MemoryUtil.memCopy(MemoryUtil.memAddress(buffer), MemoryUtil.memAddress0(capture.data), var19);
                            capture.count = meshData.drawState().vertexCount();
                        }
                    }
                    capture.tick = tick;
                    capture.x = x;
                    capture.y = y;
                    capture.z = z;
                }
                if (capture.count > 0) {
                    emit(capture, renderType.format(), x - capture.x, y - capture.y, z - capture.z, vertexConsumer);
                }
                return true;
            } else {
                return false;
            }
        }
    }

    private EntityAnimationCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    private static Capture find(Holder holder, Object model, RenderType type, UvMapping sprite) {
        int ordinal = 0;
        for (Capture capture : holder.captures) {
            if (capture.model == model && capture.type == type && capture.sprite == sprite && capture.usedFrame == frame) {
                ordinal++;
            }
        }
        for (Capture capture2 : holder.captures) {
            if (capture2.model == model && capture2.type == type && capture2.sprite == sprite && capture2.ordinal == ordinal) {
                capture2.usedFrame = frame;
                return capture2;
            }
        }
        Capture capture3 = new Capture();
        capture3.model = model;
        capture3.type = type;
        capture3.sprite = sprite;
        capture3.ordinal = ordinal;
        capture3.usedFrame = frame;
        holder.captures.add(capture3);
        return capture3;
    }

    static final class Capture {

        private float x;

        private RenderType type;

        private Object model;

        private long usedFrame = -1L;

        private ByteBuffer data;

        private long tick = Long.MIN_VALUE;

        private float y;

        private int ordinal;

        private int count;

        private float z;

        private UvMapping sprite;
    }

    public static final class Holder {

        private final List<Capture> captures = new ArrayList<>(4);
    }
}
