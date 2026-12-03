package klodovka.klaifmvp.render.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.M9BayonetModule;
import klodovka.klaifmvp.module.impl.visual.ViewModelModule;
import klodovka.klaifmvp.render.hands.BayonetAnimation.Bone;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BayonetRenderer {

    private static final float VIEW_SCALE = 2.1F;

    private long frames;

    private long inspectFrames;

    private PlayerRenderState offhandPlayer;

    private long holsterFrames;

    private Object player;

    private int attackVariants;

    private long armFrames;

    public static final BayonetRenderer INSTANCE = new BayonetRenderer();

    private final BayonetAnimation animation = new BayonetAnimation();

    private static final Method ARM = armMethod();

    private float swayPitch;

    private long lastFrame;

    private float lastPitch;

    private static final Matrix4f PALM_STEVE = palmMatrix(false);

    private static final Matrix4f PALM_ALEX = palmMatrix(true);

    private String phase = "idle";

    private Object offhandItem;

    private long slashFrames;

    private Object offhandRenderer;

    private float lastYaw;

    private boolean offhandPending;

    private Object lastItem;

    private float swayYaw;

    private boolean useDown;

    private long offhandArmFrames;

    private static final Vector3f PALM_RIGHT_STEVE = palm(PALM_STEVE, false);

    private static final Vector3f PALM_RIGHT_ALEX = palm(PALM_ALEX, true);

    public void heavy() {
        this.animation.heavy();
    }

    private void updateSway(Minecraft client, long lastFrame) {
        float lastYaw = client.player.getYRot();
        float lastPitch = client.player.getXRot();
        float var6 = this.lastFrame == 0L ? 0.0F : Math.clamp((float) (lastFrame - this.lastFrame) / 1.0E9F, 0.0F, 0.05F);
        if (var6 > 1.0E-4F) {
            float var7 = Mth.wrapDegrees(lastYaw - this.lastYaw) / var6;
            float var8 = (lastPitch - this.lastPitch) / var6;
            float var9 = 1.0F - (float) Math.exp(-14.0F * var6);
            this.swayYaw = lerp(this.swayYaw, Math.clamp(-var7 * 0.025F, -5.0F, 5.0F), var9);
            this.swayPitch = lerp(this.swayPitch, Math.clamp(var8 * 0.02F, -3.5F, 3.5F), var9);
        }
        this.lastYaw = lastYaw;
        this.lastPitch = lastPitch;
        this.lastFrame = lastFrame;
    }

    public String phase() {
        return this.phase;
    }

    private static Matrix4f palmMatrix(boolean var0) {
        return new Matrix4f().translate(0.64000005F, -0.6F, -0.71999997F)
            .rotateY((float) Math.toRadians(45.0))
            .translate(-1.0F, 3.6F, 3.5F)
            .rotateZ((float) Math.toRadians(120.0))
            .rotateX((float) Math.toRadians(200.0))
            .rotateY((float) Math.toRadians(-135.0))
            .translate(5.6F, 0.0F, 0.0F)
            .translate(-0.3125F, 0.125F, 0.0F)
            .rotateZ(0.1F);
    }

    // $VF: Removed empty exception range
    private static Method armMethod() {
        try {
            Method declaredMethod = FirstPersonHandsAndItemsRenderer.class.getDeclaredMethod(
                "renderPlayerArm", 
                PoseStack.class, 
                SubmitNodeCollector.class, 
                int.class, 
                float.class, 
                float.class, 
                HumanoidArm.class, 
                PlayerRenderState.class);
            declaredMethod.setAccessible(true);
            return declaredMethod;
        } catch (ReflectiveOperationException failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }

    public static boolean isSword(ItemStack stack) {
        return stack.is(ItemTags.SWORDS);
    }

    public boolean submit(
        Object offhandRenderer, 
        PlayerRenderState offhandPlayer, 
        FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, 
        float var4, 
        float var5, 
        InteractionHand interactionHand, 
        float previousAttack, 
        ItemStack stack, 
        float previousHeight, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var12) {
        if (HandsEditorScreen.active()) {
            this.reset();
            return false;
        } else if (!isAvailable()) {
            this.reset();
            return false;
        } else {
            Minecraft client = Minecraft.getInstance();
            M9BayonetModule feature = ModuleManager.INSTANCE.getFeature(M9BayonetModule.class);
            if (feature == null) {
                return false;
            } else if (interactionHand != InteractionHand.MAIN_HAND) {
                this.offhandPending = false;
                if (feature.isEnabled() && 
                    client.player != null && 
                    !firstPersonHandsAndItemsRenderState.isScoping && 
                    isSword(firstPersonHandsAndItemsRenderState.mainHandItem) && 
                    offhandPlayer.avatarRenderState != null && 
                    !offhandPlayer.avatarRenderState.isInvisible && 
                    !stack.isEmpty() && 
                    !stack.has(DataComponents.MAP_ID)) {
                    this.offhandItem = firstPersonHandsAndItemsRenderState.offHandRenderState;
                    this.offhandRenderer = offhandRenderer;
                    this.offhandPlayer = offhandPlayer;
                    this.offhandPending = true;
                }
                return false;
            } else {
                this.offhandPending = false;
                if (feature.isEnabled() && 
                    client.player != null && 
                    !firstPersonHandsAndItemsRenderState.isScoping && 
                    isSword(stack) && 
                    offhandPlayer.avatarRenderState != null) {
                    long lastFrame = System.nanoTime();
                    if (this.player != client.player || this.lastItem != stack.getItem()) {
                        this.player = client.player;
                        this.lastItem = stack.getItem();
                        this.lastFrame = 0L;
                        this.animation.reset();
                        this.lastYaw = client.player.getYRot();
                        this.lastPitch = client.player.getXRot();
                        this.swayYaw = this.swayPitch = 0.0F;
                    }
                    float var17 = this.lastFrame == 0L ? 0.016666668F : Math.clamp((float) (lastFrame - this.lastFrame) / 1.0E9F, 0.0F, 0.25F);
                    boolean useDown = client.options.keyUse.isDown();
                    if (useDown && !this.useDown && !client.player.isUsingItem() && client.player.getOffhandItem().isEmpty()) {
                        this.animation.heavy();
                    }
                    this.useDown = useDown;
                    boolean var19 = client.hitResult instanceof EntityHitResult;
                    klodovka.klaifmvp.render.hands.BayonetAnimation.Pose pose2 = this.animation.step(
                        var17, 
                        previousAttack, 
                        previousHeight, 
                        client.player.isUsingItem(), 
                        var19);
                    this.phase = this.animation.phase();
                    if (this.animation.attacking()) {
                        this.attackVariants = this.attackVariants | 1 << this.animation.variant();
                    }
                    HumanoidArm humanoidArm = offhandPlayer.avatarRenderState.mainArm;
                    float var22 = humanoidArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                    boolean var23 = offhandPlayer.avatarRenderState.skin.model() == PlayerModelType.SLIM;
                    Vector3f vector = new Vector3f(0.0F, 0.0F, 0.03453F * feature.size.getValue()
                        .floatValue()).rotate(pose2.knife()
                        .rotation())
                        .add(pose2.knife()
                        .position());
                    Vector3f vector2 = new Vector3f(0.0F, 0.0F, 0.03453F * feature.size.getValue()
                        .floatValue()).rotate(BayonetAnimation.REST.knife()
                        .rotation())
                        .add(BayonetAnimation.REST.knife()
                        .position());
                    float var26 = Math.max(0.0F, vector.y - vector2.y) * 2.1F * 0.6F;
                    this.updateSway(client, lastFrame);
                    pose.pushPose();
                    try {
                        applyViewModel(pose, humanoidArm);
                        pose.rotateDegrees(Axis.YP, var22 * this.swayYaw);
                        pose.rotateDegrees(Axis.XP, this.swayPitch);
                        float var27 = this.animation.holsterHeight(previousHeight);
                        pose.translate(var22 * 0.0635F * 2.1F, -0.14001F - 0.82F * var27 - var26, 0.2F + 0.1F * var27);
                        if (var22 < 0.0F) {
                            pose.scale(-1.0F, 1.0F, 1.0F);
                        }
                        if (!offhandPlayer.avatarRenderState.isInvisible) {
                            sourceArm(
                                offhandRenderer, 
                                pose, 
                                submitNodeCollector, 
                                var12, 
                                humanoidArm, 
                                offhandPlayer, 
                                new Bone(vector, pose2.hand()
                                .rotation()), 
                                BayonetAnimation.REST.hand(), 
                                pose2.elbow(), 
                                BayonetAnimation.REST.elbow(), 
                                var23);
                            this.armFrames++;
                        }
                        pose.pushPose();
                        try {
                            Bone bone = pose2.knife();
                            pose.translate(bone.position().x * 2.1F, bone.position().y * 2.1F, bone.position().z * 2.1F);
                            pose.rotate(bone.rotation());
                            pose.rotateDegrees(Axis.XP, 90.0F);
                            float var29 = 0.63839996F * feature.size.getValue().floatValue();
                            pose.scale(var29, var29, var29);
                            pose.translate(0.0F, 0.3536F, 0.0F);
                            int var30 = feature.skinIndex();
                            float var31 = (float) (lastFrame / 1.0E9 % 3600.0);
                            submitNodeCollector.submitCustomGeometry(pose, BayonetRenderType.TYPE, (pose3, vertexConsumer) -> BayonetMesh.draw(
                                pose3, 
                                vertexConsumer, 
                                var12, 
                                var30, 
                                var31));
                        } finally {
                            pose.popPose();
                        }
                    } finally {
                        pose.popPose();
                    }
                    this.frames++;
                    if (this.animation.inspecting()) {
                        this.inspectFrames++;
                    }
                    if (this.animation.attacking()) {
                        this.slashFrames++;
                    }
                    if (this.phase.equals("holster")) {
                        this.holsterFrames++;
                    }
                    return true;
                } else {
                    this.reset();
                    return false;
                }
            }
        }
    }

    public long slashFrames() {
        return this.slashFrames;
    }

    public long armFrames() {
        return this.armFrames;
    }

    // $VF: Removed empty exception range
    private static void sourceArm(
        Object var0, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        HumanoidArm humanoidArm, 
        PlayerRenderState playerRenderState, 
        Bone bone, 
        Bone bone2, 
        Bone bone3, 
        Bone bone4, 
        boolean var10) {
        pose.pushPose();
        try {
            boolean var11 = humanoidArm == playerRenderState.avatarRenderState.mainArm;
            float var12 = var11 ? 1.0F : -1.0F;
            float var13 = humanoidArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            pose.translate(bone.position().x * 2.1F, bone.position().y * 2.1F, bone.position().z * 2.1F);
            if (var11) {
                pose.rotate(new Quaternionf(bone.rotation()).mul(new Quaternionf(bone2.rotation()).invert()));
            } else {
                Vector3f vector = (var10 ? PALM_ALEX : PALM_STEVE).transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
                vector.x *= -1.0F;
                Vector3f vector2 = new Vector3f(bone2.position()).sub(bone4.position()).normalize();
                Quaternionf quaternionf = new Quaternionf().rotationTo(vector.normalize(), vector2);
                pose.rotate(new Quaternionf(bone3.rotation()).mul(new Quaternionf(bone4.rotation()).invert()).mul(quaternionf));
            }
            Vector3f vector3 = var10 ? PALM_RIGHT_ALEX : PALM_RIGHT_STEVE;
            float var22 = var13 * vector3.x;
            float var23 = vector3.y;
            float var17 = vector3.z;
            if (var13 != var12) {
                pose.scale(-1.0F, 1.0F, 1.0F);
            }
            pose.scale(0.8F, 0.8F, 0.8F);
            pose.translate(-var22, -var23, -var17);
            if (var11) {
                pivot(pose, var22, var23, var17, -4.0F, var13 * -8.0F, var13 * 25.0F);
            }
            drawArm(var0, pose, submitNodeCollector, var3, humanoidArm, playerRenderState);
        } finally {
            pose.popPose();
        }
    }

    public void offhand(Object var1, PoseStack pose, SubmitNodeCollector submitNodeCollector, int var4) {
        if (this.offhandPending && var1 == this.offhandItem) {
            this.offhandPending = false;
            Minecraft client = Minecraft.getInstance();
            if (M9BayonetModule.active() && 
                client.player != null && 
                !client.player.getOffhandItem()
                .isEmpty() && 
                this.offhandPlayer != null) {
                AvatarRenderState avatarRenderState = this.offhandPlayer.avatarRenderState;
                HumanoidArm opposite = avatarRenderState.mainArm.getOpposite();
                float var8 = opposite == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                boolean var9 = avatarRenderState.skin.model() == PlayerModelType.SLIM;
                Vector3f vector = var9 ? PALM_RIGHT_ALEX : PALM_RIGHT_STEVE;
                float var11 = var8 * vector.x;
                pose.pushPose();
                try {
                    AABB modelBoundingBox = ((ItemStackRenderState) var1).getModelBoundingBox();
                    float var13 = (float) ((modelBoundingBox.minX + modelBoundingBox.maxX) * 0.5) - var8 * 0.12F;
                    float var14 = (float) ((modelBoundingBox.minY + modelBoundingBox.maxY) * 0.5) - 0.03F;
                    float var15 = (float) ((modelBoundingBox.minZ + modelBoundingBox.maxZ) * 0.5) + 0.1F;
                    float var16 = 0.85F;
                    if (client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                        var13 = (float) ((modelBoundingBox.minX + modelBoundingBox.maxX) * 0.5) + var8 * 0.05F;
                        var14 = (float) ((modelBoundingBox.minY + modelBoundingBox.maxY) * 0.5 - (modelBoundingBox.maxY - modelBoundingBox.minY) * 0.25);
                        var15 = (float) ((modelBoundingBox.minZ + modelBoundingBox.maxZ) * 0.5) - 0.06F;
                        var16 = 0.75F;
                    }
                    if (client.player.getOffhandItem().is(Items.SHIELD)) {
                        var13 = 0.0F;
                        var14 = -0.14F;
                        var15 = 0.08F;
                    }
                    pose.translate(var13, var14, var15);
                    pose.scale(var16, var16, var16);
                    pose.translate(-var11, -vector.y, -vector.z);
                    drawArm(this.offhandRenderer, pose, submitNodeCollector, var4, opposite, this.offhandPlayer);
                    this.offhandArmFrames++;
                } finally {
                    pose.popPose();
                }
            }
        }
    }

    public long holsterFrames() {
        return this.holsterFrames;
    }

    private static Vector3f palm(Matrix4f matrix, boolean var1) {
        return matrix.transformPosition(new Vector3f((var1 ? -0.5F : -1.0F) / 16.0F, 0.5F, 0.0F));
    }

    public long frames() {
        return this.frames;
    }

    public void reset() {
        this.player = this.lastItem = this.offhandItem = this.offhandRenderer = null;
        this.offhandPlayer = null;
        this.offhandPending = false;
        this.lastFrame = 0L;
        this.swayYaw = this.swayPitch = 0.0F;
        this.useDown = false;
        this.animation.reset();
        this.phase = "idle";
    }

    private static void applyViewModel(PoseStack pose, HumanoidArm humanoidArm) {
        ViewModelModule enabled = ModuleManager.INSTANCE.getEnabled(ViewModelModule.class);
        if (enabled != null) {
            pose.translate(enabled.offsetX(humanoidArm), enabled.offsetY(humanoidArm), enabled.offsetZ(humanoidArm));
        }
    }

    // $VF: Removed empty exception range
    private static void drawArm(
        Object var0, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        HumanoidArm humanoidArm, 
        PlayerRenderState playerRenderState) {
        pose.pushPose();
        try {
            ARM.invoke(var0, pose, submitNodeCollector, var3, 0.0F, 0.0F, humanoidArm, playerRenderState);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot submit cosmetic grip arm", failure);
        } finally {
            pose.popPose();
        }
    }

    public void inspect() {
        this.animation.inspect();
    }

    public long offhandArmFrames() {
        return this.offhandArmFrames;
    }

    private static void pivot(PoseStack pose, float var1, float var2, float var3, float var4, float var5, float var6) {
        pose.translate(var1, var2, var3);
        pose.rotateDegrees(Axis.ZP, var6);
        pose.rotateDegrees(Axis.YP, var5);
        pose.rotateDegrees(Axis.XP, var4);
        pose.translate(-var1, -var2, -var3);
    }

    private static float lerp(float var0, float var1, float var2) {
        return var0 + (var1 - var0) * var2;
    }

    public long inspectFrames() {
        return this.inspectFrames;
    }

    public int attackVariants() {
        return this.attackVariants;
    }

    private BayonetRenderer() {
    }

    public static boolean isAvailable() {
        return BayonetAnimation.isAvailable() && BayonetMesh.faces() > 0;
    }
}
