package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import klodovka.klaifmvp.mixin.ModelPartCubeCollectionAccessor;
import klodovka.klaifmvp.optimization.RenderWorkerPool.Stream;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ModelVertexStream {

    public static final VertexFormat FORMAT = PackedModelVertexFormat.FORMAT;

    private static int page;

    private static final int STRIDE = FORMAT.getVertexSize();

    private static Stream stream;

    private static final int PAGE = 1048576;

    private static int pageUsed;

    private static final Map<ModelPart, Flat> FLATS = new WeakHashMap<>();

    private static final List<Job> BUILT = new ArrayList<>();

    private static final ThreadLocal<PoseStack> STACKS = ThreadLocal.withInitial(PoseStack::new);

    private static final int FIELDS = 9;

    private static final ThreadLocal<float[]> CORNERS = ThreadLocal.withInitial(() -> new float[24]);

    public static final int MIN_SUBMITS = 24;

    private static final List<Long> PAGES = new ArrayList<>();

    private static final List<Integer> PAGE_SIZES = new ArrayList<>();

    public static void end() {
        Throwable failure = stream.finish(BUILT.size());
        stream = null;
        if (failure != null) {
            throw new RuntimeException("daamky$optimization parallel models", failure);
        }
    }

    public static void begin() {
        BUILT.clear();
        page = 0;
        pageUsed = 0;
        stream = RenderWorkerPool.stream(var0 -> build(BUILT.get(var0)));
    }

    // $VF: Removed empty exception range
    public static boolean emit(Job job, VertexConsumer vertexConsumer, MemoryStack memoryStack) {
        if (job.vertices == 0) {
            return true;
        } else if (!SodiumVertexBridge.accepts(vertexConsumer, FORMAT)) {
            return false;
        } else {
            memoryStack.push();
            try {
                SodiumVertexBridge.push(vertexConsumer, memoryStack, job.address, job.vertices, FORMAT);
            } finally {
                memoryStack.pop();
            }
            return true;
        }
    }

    private ModelVertexStream() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    private static int part(Job job, PoseStack pose, int index, long[] values) {
        Flat flat = job.flat;
        int var5 = flat.end[index];
        if ((job.flags[index] & 1) != 0 && !flat.empty[index]) {
            float[] values2 = job.pose;
            int index2 = index * 9;
            pose.pushPose();
            pose.translate(values2[index2] / 16.0F, values2[index2 + 1] / 16.0F, values2[index2 + 2] / 16.0F);
            if (values2[index2 + 3] != 0.0F || values2[index2 + 4] != 0.0F || values2[index2 + 5] != 0.0F) {
                pose.rotate(new Quaternionf().rotationZYX(values2[index2 + 5], values2[index2 + 4], values2[index2 + 3]));
            }
            if (values2[index2 + 6] != 1.0F || values2[index2 + 7] != 1.0F || values2[index2 + 8] != 1.0F) {
                pose.scale(values2[index2 + 6], values2[index2 + 7], values2[index2 + 8]);
            }
            if ((job.flags[index] & 2) == 0) {
                Pose pose2 = pose.last();
                Matrix4f matrix = pose2.pose();
                Vector3f vector = new Vector3f();
                UvMapping map = job.sprite;
                for (klodovka.klaifmvp.optimization.ModelVertexStream.Cube cube : flat.cubes[index]) {
                    float[] values3 = CORNERS.get();
                    if (values3.length < cube.corners.length) {
                        values3 = new float[cube.corners.length];
                        CORNERS.set(values3);
                    }
                    for (byte index3 = 0; index3 < cube.corners.length; index3 += 3) {
                        matrix.transformPosition(cube.corners[index3], cube.corners[index3 + 1], cube.corners[index3 + 2], vector);
                        values3[index3] = vector.x();
                        values3[index3 + 1] = vector.y();
                        values3[index3 + 2] = vector.z();
                    }
                    int index4 = 0;
                    for (int index5 = 0; index5 < cube.sizes.length; index5++) {
                        Vector3f vector2 = pose2.transformNormal(cube.normals[index5 * 3], cube.normals[index5 * 3 + 1], cube.normals[index5 * 3 + 2], vector);
                        int var20 = normal(vector2.x()) | normal(vector2.y()) << 8 | normal(vector2.z()) << 16;
                        for (int index6 = index4 + cube.sizes[index5]; index4 < index6; index4++) {
                            int index7 = cube.index[index4] * 3;
                            float var23 = cube.uv[index4 * 2];
                            float var24 = cube.uv[index4 * 2 + 1];
                            if (map != null) {
                                var23 = map.getU(var23);
                                var24 = map.getV(var24);
                            }
                            long var25 = values[0];
                            MemoryUtil.memPutFloat(var25, values3[index7]);
                            MemoryUtil.memPutFloat(var25 + 4L, values3[index7 + 1]);
                            MemoryUtil.memPutFloat(var25 + 8L, values3[index7 + 2]);
                            MemoryUtil.memPutInt(var25 + 12L, job.color);
                            MemoryUtil.memPutFloat(var25 + 16L, var23);
                            MemoryUtil.memPutFloat(var25 + 20L, var24);
                            MemoryUtil.memPutInt(var25 + 24L, job.overlay);
                            MemoryUtil.memPutInt(var25 + 28L, job.light);
                            MemoryUtil.memPutInt(var25 + 32L, var20);
                            values[0] += STRIDE;
                        }
                    }
                }
            }
            int index8 = index + 1;
            while (index8 < var5) {
                index8 = part(job, pose, index8, values);
            }
            pose.popPose();
            return var5;
        } else {
            return var5;
        }
    }

    private static int normal(float var0) {
        return (int) (Mth.clamp(var0, -1.0F, 1.0F) * 127.0F) & 0xFF;
    }

    private static long reserve(int var0) {
        if (page < PAGES.size() && pageUsed + var0 > PAGE_SIZES.get(page)) {
            page++;
            pageUsed = 0;
        }
        if (page == PAGES.size()) {
            int var1 = Math.max(1048576, var0);
            PAGES.add(MemoryUtil.nmemAlloc(var1));
            PAGE_SIZES.add(var1);
        } else if (var0 > PAGE_SIZES.get(page)) {
            MemoryUtil.nmemFree(PAGES.get(page));
            PAGES.set(page, MemoryUtil.nmemAlloc(var0));
            PAGE_SIZES.set(page, var0);
        }
        long var3 = PAGES.get(page) + pageUsed;
        pageUsed += var0;
        return var3;
    }

    public static boolean enabled() {
        return OptimizationOptions.parallelModels() && !OptimizationOptions.entityAnimFreeze();
    }

    public static Job add(Model model, Object var1, Pose pose, int light, int overlay, int var5, UvMapping map) {
        model.setupAnim(var1);
        Flat flat = FLATS.get(model.root());
        if (flat == null || !flat.matches()) {
            flat = new Flat(model.root());
            FLATS.put(model.root(), flat);
        }
        if (!flat.vanilla) {
            return null;
        } else {
            int var8 = flat.parts.length;
            Job job = new Job(
                flat, 
                pose, 
                light, 
                overlay, 
                Integer.reverseBytes(Integer.rotateLeft(var5, 8)), 
                map, 
                new float[var8 * 9], 
                new byte[var8]);
            int vertices = 0;
            for (int index = 0; index < var8; index++) {
                ModelPart modelPart = flat.parts[index];
                int index2 = index * 9;
                job.pose[index2] = modelPart.x;
                job.pose[index2 + 1] = modelPart.y;
                job.pose[index2 + 2] = modelPart.z;
                job.pose[index2 + 3] = modelPart.xRot;
                job.pose[index2 + 4] = modelPart.yRot;
                job.pose[index2 + 5] = modelPart.zRot;
                job.pose[index2 + 6] = modelPart.xScale;
                job.pose[index2 + 7] = modelPart.yScale;
                job.pose[index2 + 8] = modelPart.zScale;
                job.flags[index] = (byte) ((modelPart.visible ? 1 : 0) | (modelPart.skipDraw ? 2 : 0));
            }
            int index3 = 0;
            while (index3 < var8) {
                if ((job.flags[index3] & 1) == 0) {
                    index3 = flat.end[index3];
                } else {
                    if ((job.flags[index3] & 2) == 0) {
                        vertices += flat.vertices[index3];
                    }
                    index3++;
                }
            }
            job.vertices = vertices;
            job.address = reserve(vertices * STRIDE);
            BUILT.add(job);
            stream.publish(BUILT.size());
            return job;
        }
    }

    public static void clear() {
        if (stream != null) {
            end();
        }
        BUILT.clear();
        FLATS.clear();
        for (long var1 : PAGES) {
            MemoryUtil.nmemFree(var1);
        }
        PAGES.clear();
        PAGE_SIZES.clear();
        page = 0;
        pageUsed = 0;
    }

    private static void build(Job job) {
        PoseStack pose = STACKS.get();
        pose.last().set(job.matrix);
        long[] values = new long[] { job.address };
        int index = 0;
        while (index < job.flat.parts.length) {
            index = part(job, pose, index, values);
        }
    }

    static final class Cube {

        final int[] sizes;

        final float[] normals;

        final float[] corners;

        final int[] index;

        final float[] uv;

        Cube(net.minecraft.client.model.geom.ModelPart.Cube cube) {
            ArrayList<Float> list = new ArrayList();
            ArrayList<Integer> list2 = new ArrayList();
            ArrayList<Float> list3 = new ArrayList();
            this.normals = new float[cube.polygons.length * 3];
            this.sizes = new int[cube.polygons.length];
            for (int index = 0; index < cube.polygons.length; index++) {
                Polygon polygon = cube.polygons[index];
                this.normals[index * 3] = polygon.normal().x();
                this.normals[index * 3 + 1] = polygon.normal().y();
                this.normals[index * 3 + 2] = polygon.normal().z();
                this.sizes[index] = polygon.vertices().length;
                for (Vertex vertex : polygon.vertices()) {
                    int var11 = -1;
                    for (byte var12 = 0; var12 < list.size(); var12 += 3) {
                        if ((Float) list.get(var12) == vertex.worldX() && 
                            (Float) list.get(var12 + 1) == vertex.worldY() && 
                            (Float) list.get(var12 + 2) == vertex.worldZ()) {
                            var11 = var12 / 3;
                            break;
                        }
                    }
                    if (var11 < 0) {
                        var11 = list.size() / 3;
                        list.add(vertex.worldX());
                        list.add(vertex.worldY());
                        list.add(vertex.worldZ());
                    }
                    list2.add(var11);
                    list3.add(vertex.u());
                    list3.add(vertex.v());
                }
            }
            this.corners = new float[list.size()];
            for (int index2 = 0; index2 < this.corners.length; index2++) {
                this.corners[index2] = (Float) list.get(index2);
            }
            this.index = list2.stream().mapToInt(Integer::intValue).toArray();
            this.uv = new float[list3.size()];
            for (int index3 = 0; index3 < this.uv.length; index3++) {
                this.uv[index3] = (Float) list3.get(index3);
            }
        }
    }

    static final class Flat {

        final klodovka.klaifmvp.optimization.ModelVertexStream.Cube[][] cubes;

        final int[] vertices;

        final boolean[] empty;

        boolean vanilla = true;

        final Object[][] sources;

        final int[] childCounts;

        final ModelPart[] parts;

        final int[] end;

        Flat(ModelPart modelPart) {
            ArrayList<ModelPart> modelParts = new ArrayList<>();
            ArrayList<Integer> list = new ArrayList<>();
            this.add(modelPart, modelParts, list);
            int var4 = modelParts.size();
            this.parts = modelParts.toArray(new ModelPart[0]);
            this.end = new int[var4];
            this.vertices = new int[var4];
            this.empty = new boolean[var4];
            this.cubes = new klodovka.klaifmvp.optimization.ModelVertexStream.Cube[var4][];
            this.sources = new Object[var4][];
            this.childCounts = new int[var4];
            for (int index = 0; index < var4; index++) {
                ModelPartCubeCollectionAccessor modelPartCubeCollectionAccessor = (ModelPartCubeCollectionAccessor) (Object) this.parts[index];
                this.end[index] = (Integer) list.get(index);
                var cubes = modelPartCubeCollectionAccessor.daamky$optimization$cubes();
                this.sources[index] = cubes.toArray();
                this.childCounts[index] = modelPartCubeCollectionAccessor.daamky$optimization$children().size();
                this.cubes[index] = new klodovka.klaifmvp.optimization.ModelVertexStream.Cube[cubes.size()];
                for (int index2 = 0; index2 < this.cubes[index].length; index2++) {
                    if (((net.minecraft.client.model.geom.ModelPart.Cube) cubes.get(index2)).getClass() != net.minecraft.client.model.geom.ModelPart.Cube.class) {
                        this.vanilla = false;
                    } else {
                        this.cubes[index][index2] = new klodovka.klaifmvp.optimization.ModelVertexStream.Cube((net.minecraft.client.model.geom.ModelPart.Cube) cubes.get(index2));
                        this.vertices[index] = this.vertices[index] + this.cubes[index][index2].index.length;
                    }
                }
                this.empty[index] = this.cubes[index].length == 0 && 
                    modelPartCubeCollectionAccessor.daamky$optimization$children()
                    .isEmpty();
            }
        }

        private void add(ModelPart modelPart, List<ModelPart> modelParts, List<Integer> list) {
            int var4 = modelParts.size();
            modelParts.add(modelPart);
            list.add(0);
            for (ModelPart modelPart2 : ((ModelPartCubeCollectionAccessor) (Object) modelPart).daamky$optimization$children().values()) {
                this.add(modelPart2, modelParts, list);
            }
            list.set(var4, modelParts.size());
        }

        boolean matches() {
            for (int index = 0; index < this.parts.length; index++) {
                ModelPartCubeCollectionAccessor modelPartCubeCollectionAccessor = (ModelPartCubeCollectionAccessor) (Object) this.parts[index];
                var cubes = modelPartCubeCollectionAccessor.daamky$optimization$cubes();
                if (cubes.size() != this.sources[index].length || 
                    modelPartCubeCollectionAccessor.daamky$optimization$children()
                    .size() != this.childCounts[index]) {
                    return false;
                }
                for (int index2 = 0; index2 < cubes.size(); index2++) {
                    if (cubes.get(index2) != this.sources[index][index2]) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    public static final class Job {

        long address;

        final Pose matrix;

        final float[] pose;

        int vertices;

        final int overlay;

        final Flat flat;

        final UvMapping sprite;

        final int light;

        final int color;

        final byte[] flags;

        Job(Flat flat, Pose matrix, int light, int overlay, int color, UvMapping sprite, float[] pose, byte[] flags) {
            this.flat = flat;
            this.matrix = matrix;
            this.light = light;
            this.overlay = overlay;
            this.color = color;
            this.sprite = sprite;
            this.pose = pose;
            this.flags = flags;
        }
    }
}
