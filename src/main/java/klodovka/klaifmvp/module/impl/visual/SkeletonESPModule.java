package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.combat.AntiBotModule;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SkeletonESPModule extends Module implements MinecraftAccess {

    public final ColorSetting color = this.register(new ColorSetting("Цвет", -1));

    public final NumberSetting thickness;

    private static final float RAD_TO_DEG = 180.0F / (float) Math.PI;

    public final ColorSetting friendColor = this.register(new ColorSetting("Цвет друзей", -16711936));

    private static boolean shouldRender(Minecraft client, Player player) {
        if (!player.isAlive() || player.isRemoved()) {
            return false;
        } else {
            return AntiBotModule.isBot(player) ? false : player != client.player || !client.options.getCameraType().isFirstPerson();
        }
    }

    public SkeletonESPModule() {
        super("SkeletonESP", "Рендерит скелет игроков линиями", ModuleCategory.VISUAL, -1);
        this.thickness = this.register(new NumberSetting("Толщина", 1.5, 0.5, 3.0, 0.5));
    }

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        Minecraft client = event.getClient();
        if (client.level != null && client.player != null && client.levelRenderer != null) {
            float gameTimeDeltaPartialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            ArrayList list = new ArrayList();
            for (Player player : client.level.players()) {
                if (shouldRender(client, player)) {
                    this.addSkeleton(list, player, gameTimeDeltaPartialTick);
                }
            }
            if (!list.isEmpty()) {
                SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
                try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                    Gizmos.addGizmo(new SkeletonGizmo(list, this.thickness.getValue().floatValue())).setAlwaysOnTop();
                }
                client.levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
            }
        }
    }

    private void addSkeleton(List<Segment> segments, Player player, float var3) {
        Vec3 vector = new Vec3(Mth.lerp((double) var3, player.xo, player.getX()), Mth.lerp((double) var3, player.yo, player.getY()), Mth.lerp((double) var3, player.zo, player.getZ()));
        float var5 = player.isBaby() ? 0.5F : 1.05F;
        double var6 = 1.6 * var5;
        double var8 = 1.2 * var5;
        double var10 = 0.6 * var5;
        double var12 = 0.33F;
        double var14 = 0.8 * var5;
        double var16 = 0.15 * var5;
        double var18 = 0.0;
        boolean var20 = player.isVisuallySwimming() || player.isSwimming();
        boolean fallFlying = player.isFallFlying();
        boolean var22 = EntityRenderGeometry.crouching(player);
        boolean var23 = player.isVisuallyCrawling() && !var22;
        if (var20) {
            var6 = 1.5 * var5;
            var8 = 1.2 * var5;
            var10 = 0.6 * var5;
            var14 = 0.8 * var5;
            var18 = 0.1 * var5;
            var12 = 0.33F;
            var16 = 0.25 * var5;
        } else if (var22) {
            var6 = 1.25 * var5;
            var8 = 0.95 * var5;
            var10 = 0.45 * var5;
            var14 = 0.55 * var5;
            var18 = -0.1 * var5;
        } else if (fallFlying) {
            var6 = 1.5 * var5;
            var8 = 1.2 * var5;
            var10 = 0.6 * var5;
            var14 = 0.8 * var5;
            var18 = 0.1 * var5;
            var12 = 0.33F;
        } else if (var23) {
            var6 = 1.5 * var5;
            var8 = 1.2 * var5;
            var10 = 0.6 * var5;
            var14 = 0.8 * var5;
            var18 = 0.1 * var5;
            var12 = 0.33F;
        }
        int color = FriendManager.INSTANCE.isFriend(player.getName().getString()) ? this.friendColor.getValue() : this.color.getValue();
        float var25 = Mth.rotLerp(var3, player.yBodyRotO, player.yBodyRot);
        float var26 = Mth.rotLerp(var3, player.yHeadRotO, player.yHeadRot);
        float var27 = Mth.clamp(Mth.lerp(var3, player.xRotO, player.getXRot()), -50.0F, 50.0F);
        float var28 = var26 - var25;
        float var29 = player.walkAnimation.position(var3);
        float var30 = player.walkAnimation.speed(var3);
        if (player.isBaby()) {
            var29 *= 3.0F;
            var30 *= 0.8F;
        }
        if (var30 > 1.0F) {
            var30 = 1.0F;
        }
        float var31 = 0.0F;
        float var32 = 0.0F;
        float var33 = 0.0F;
        float var34 = 0.0F;
        boolean var35 = !var20 && !fallFlying && !var23;
        if (var35) {
            var31 = Mth.cos(var29 * 0.6662F + (float) Math.PI) * 2.0F * var30 * 0.5F;
            var32 = Mth.cos(var29 * 0.6662F) * 2.0F * var30 * 0.5F;
            var33 = Mth.cos(var29 * 0.6662F) * 1.4F * var30;
            var34 = Mth.cos(var29 * 0.6662F + (float) Math.PI) * 1.4F * var30;
        }
        MatrixStack matrixStack = new MatrixStack();
        Lines lines = new Lines(segments, vector, color);
        matrixStack.pushPose();
        matrixStack.rotateY(-var25);
        if (!var35) {
            matrixStack.rotateX(var27 + 90.0F);
        } else if (var22) {
            matrixStack.translate(0.0F, -0.1F * var5, 0.0F);
            matrixStack.rotateX(4.0F);
        }
        matrixStack.pushPose();
        matrixStack.translate(0.0F, (float) var8, 0.0F);
        matrixStack.rotateY(-var28);
        if (var35) {
            matrixStack.rotateX(var27 * 0.5F);
        }
        lines.add(matrixStack, 0.0F, 0.0F, 0.0F, 0.0F, (float) (var6 - var8), 0.0F);
        matrixStack.popPose();
        lines.add(matrixStack, 0.0F, (float) var8, 0.0F, 0.0F, (float) var10, 0.0F);
        matrixStack.pushPose();
        matrixStack.translate((float) (-var12), (float) var8, 0.0F);
        matrixStack.rotateX(-var32 * (180.0F / (float) Math.PI));
        lines.add(matrixStack, 0.0F, 0.0F, 0.0F, 0.0F, (float) (var14 - var8), 0.0F);
        matrixStack.popPose();
        lines.add(matrixStack, 0.0F, (float) var8, 0.0F, (float) (-var12), (float) var8, 0.0F);
        matrixStack.pushPose();
        matrixStack.translate((float) var12, (float) var8, 0.0F);
        matrixStack.rotateX(-var31 * (180.0F / (float) Math.PI));
        lines.add(matrixStack, 0.0F, 0.0F, 0.0F, 0.0F, (float) (var14 - var8), 0.0F);
        matrixStack.popPose();
        lines.add(matrixStack, 0.0F, (float) var8, 0.0F, (float) var12, (float) var8, 0.0F);
        matrixStack.pushPose();
        matrixStack.translate((float) (-var16), (float) var10, 0.0F);
        matrixStack.rotateX(-var34 * (180.0F / (float) Math.PI));
        lines.add(matrixStack, 0.0F, 0.0F, 0.0F, 0.0F, (float) (var18 - var10), 0.0F);
        matrixStack.popPose();
        lines.add(matrixStack, 0.0F, (float) var10, 0.0F, (float) (-var16), (float) var10, 0.0F);
        matrixStack.pushPose();
        matrixStack.translate((float) var16, (float) var10, 0.0F);
        matrixStack.rotateX(-var33 * (180.0F / (float) Math.PI));
        lines.add(matrixStack, 0.0F, 0.0F, 0.0F, 0.0F, (float) (var18 - var10), 0.0F);
        matrixStack.popPose();
        lines.add(matrixStack, 0.0F, (float) var10, 0.0F, (float) var16, (float) var10, 0.0F);
        matrixStack.popPose();
    }

    record Lines(List<Segment> out, Vec3 origin, int color) {

        void add(MatrixStack matrixStack, float var2, float var3, float var4, float var5, float var6, float var7) {
            Matrix4f matrix = matrixStack.last();
            Vector3f vector = matrix.transformPosition(var2, var3, var4, new Vector3f());
            Vector3f vector2 = matrix.transformPosition(var5, var6, var7, new Vector3f());
            this.out.add(new Segment(this.origin.add(vector.x, vector.y, vector.z), this.origin.add(vector2.x, vector2.y, vector2.z), this.color));
        }
    }

    static final class MatrixStack {

        private final ArrayDeque<Matrix4f> stack = new ArrayDeque<>();

        private Matrix4f current = new Matrix4f();

        void popPose() {
            this.current = this.stack.pop();
        }

        private MatrixStack() {
        }

        void pushPose() {
            this.stack.push(new Matrix4f(this.current));
        }

        Matrix4f last() {
            return this.current;
        }

        void translate(float var1, float var2, float var3) {
            this.current.translate(var1, var2, var3);
        }

        void rotateX(float var1) {
            this.current.rotateX((float) Math.toRadians(var1));
        }

        void rotateY(float var1) {
            this.current.rotateY((float) Math.toRadians(var1));
        }
    }

    record Segment(Vec3 from, Vec3 to, int color) {
    }

    record SkeletonGizmo(List<Segment> segments, float width) implements Gizmo {

        @Override
        public void emit(GizmoPrimitives gizmoPrimitives, float var2) {
            for (Segment segment : this.segments) {
                gizmoPrimitives.addLine(segment.from(), segment.to(), segment.color(), this.width);
            }
        }
    }
}
