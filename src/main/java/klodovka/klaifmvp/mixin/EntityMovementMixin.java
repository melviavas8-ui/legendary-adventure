package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.player.EntityMoveEvent;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.HitBoxesModule;
import klodovka.klaifmvp.module.impl.combat.MaceHelperModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.player.NoPushModule;
import klodovka.klaifmvp.movement.NoClipState;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMovementMixin implements EntityWebStateAccessor {

    @Shadow
    protected Vec3 stuckSpeedMultiplier;

    @Unique
    private boolean daamky$stuckInCobweb;

    @Unique
    private boolean daamky$inWeb;

    @Unique
    private boolean daamky$webContact;

    @Override
    public void daamky$clearWebSlowdown() {
        if (this.daamky$stuckInCobweb) {
            this.stuckSpeedMultiplier = Vec3.ZERO;
            this.daamky$stuckInCobweb = false;
        }
    }

    @Override
    public boolean daamky$isInWeb() {
        return this.daamky$inWeb;
    }

    @Override
    public void daamky$setInWeb(boolean daamky$inWeb) {
        this.daamky$inWeb = daamky$inWeb;
        if (daamky$inWeb) {
            this.daamky$webContact = true;
        }
    }

    @Override
    public boolean daamky$consumeWebContact() {
        boolean var1 = this.daamky$webContact;
        this.daamky$webContact = false;
        return var1;
    }

    @Inject(method = "makeStuckInBlock", at = @At("TAIL"))
    private void daamky$trackStuckBlock(BlockState blockState, Vec3 vector, CallbackInfo callback) {
        this.daamky$stuckInCobweb = blockState.is(Blocks.COBWEB);
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void daamky$resetWebState(MoverType moverType, Vec3 vector, CallbackInfo callback) {
        this.daamky$inWeb = false;
    }

    @Shadow
    private static Vec3 collideWithShapes(Vec3 vector, AABB bounds, List<VoxelShape> voxelShapes) {
        throw new AssertionError();
    }

    @WrapMethod(method = "collide")
    private Vec3 daamky$rwOpeningMovement(Vec3 vector, Operation<Vec3> operation) {
        Entity entity = (Entity) (Object) (Object) this;
        if (!NoClipModule.hasRwPredictedPassage(entity)) {
            return (Vec3) operation.call(new Object[] { vector });
        } else {
            AABB boundingBox = entity.getBoundingBox();
            Level level = entity.level();
            return daamky$rwCollide(
                entity, 
                vector, 
                boundingBox, 
                level, 
                level.getEntityCollisions(entity, boundingBox.expandTowards(vector)));
        }
    }

    @WrapMethod(method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;")
    private static Vec3 daamky$rwOpeningBox(
        Entity entity, 
        Vec3 vector, 
        AABB bounds, 
        Level level, 
        List<VoxelShape> voxelShapes, 
        Operation<Vec3> operation) {
        return !NoClipModule.hasRwPredictedPassage(entity) ? (Vec3) operation.call(new Object[] { entity, vector, bounds, level, voxelShapes }) : daamky$rwCollide(
            entity, 
            vector, 
            bounds, 
            level, 
            voxelShapes);
    }

    private static Vec3 daamky$rwCollide(Entity entity, Vec3 vector, AABB bounds, Level level, List<VoxelShape> voxelShapes) {
        AABB bounds2 = bounds.expandTowards(vector);
        ArrayList<VoxelShape> voxelShapes2 = new ArrayList(voxelShapes);
        WorldBorder worldBorder = level.getWorldBorder();
        if (worldBorder.isInsideCloseToBorder(entity, bounds2)) {
            voxelShapes2.add(worldBorder.getCollisionShape());
        }
        for (VoxelShape voxelShape : NoClipModule.filterRwBlockCollisions(entity, level.getBlockCollisions(entity, bounds2))) {
            voxelShapes2.add(voxelShape);
        }
        return collideWithShapes(vector, bounds, voxelShapes2);
    }

    @Redirect(method = "moveRelative", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getYRot()F"))
    private float daamky$clientOnlyMovementYaw(Entity entity) {
        return entity instanceof LocalPlayer && RotationManager.isClientOnly() ? RotationManager.getFreeYaw() : entity.getYRot();
    }

    @WrapMethod(method = "move")
    private void daamky$blockMove(MoverType moverType, Vec3 vector, Operation<Void> operation) {
        Entity entity = (Entity) (Object) (Object) this;
        if (entity instanceof LocalPlayer player) {
            Vec3 vector2 = vector;
            if (EventBus.hasListeners(EntityMoveEvent.class)) {
                EntityMoveEvent event = new EntityMoveEvent(vector);
                EventBus.call(event);
                if (event.isCancelled()) {
                    vector2 = Vec3.ZERO;
                } else if (event.getMovePos() != null) {
                    vector2 = event.getMovePos();
                }
            }
            if (!NoClipState.isActive(player)) {
                operation.call(new Object[] { moverType, vector2 });
            } else {
                boolean noPhysics = entity.noPhysics;
                entity.noPhysics = true;
                try {
                    operation.call(new Object[] { moverType, vector2 });
                    entity.setOnGround(false);
                } finally {
                    entity.noPhysics = noPhysics;
                }
            }
        } else {
            operation.call(new Object[] { moverType, vector });
        }
    }

    @Inject(method = "getViewXRot", at = @At("HEAD"), cancellable = true)
    private void customLocalPlayerViewPitch(float var1, CallbackInfoReturnable<Float> callback) {
        if (((Object) this) instanceof LocalPlayer player) {
            MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
            if (enabled != null) {
                float var5 = enabled.windChargeCameraPitch(player);
                if (Float.isFinite(var5)) {
                    callback.setReturnValue(var5);
                    return;
                }
            }
            if (RotationManager.isActive()) {
                AuraModule enabled2 = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                if (enabled2 != null && enabled2.clientLook.getValue() && enabled2.getTarget() != null) {
                    LivingEntity target = enabled2.getTarget();
                    Vec3 eyePosition = player.getEyePosition(var1);
                    Vec3 vector = target.getPosition(var1).add(0.0, target.getBbHeight() * 0.5, 0.0);
                    double var9 = Math.hypot(vector.x - eyePosition.x, vector.z - eyePosition.z);
                    float var11 = (float) Mth.clamp(-Math.toDegrees(Math.atan2(vector.y - eyePosition.y, var9)), -90.0, 90.0);
                    if (!enabled2.componentMode.is("Плавный") && 
                        !enabled2.componentMode.is("Smooth") && 
                        !enabled2.componentMode.is("HVH")) {
                        Vec3 eyePosition2 = player.getEyePosition(1.0F);
                        Vec3 vector2 = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                        double var14 = Math.hypot(vector2.x - eyePosition2.x, vector2.z - eyePosition2.z);
                        float var16 = (float) Mth.clamp(-Math.toDegrees(Math.atan2(vector2.y - eyePosition2.y, var14)), -90.0, 90.0);
                        Vec3 vector3 = new Vec3(player.xo, player.yo + player.getEyeHeight(), player.zo);
                        Vec3 vector4 = new Vec3(target.xo, target.yo + target.getBbHeight() * 0.5, target.zo);
                        double var19 = Math.hypot(vector4.x - vector3.x, vector4.z - vector3.z);
                        float var21 = (float) Mth.clamp(-Math.toDegrees(Math.atan2(vector4.y - vector3.y, var19)), -90.0, 90.0);
                        float var22 = Mth.lerp(var1, player.xRotO - var21, player.getXRot() - var16);
                        callback.setReturnValue(Mth.clamp(var11 + var22, -90.0F, 90.0F));
                    } else {
                        callback.setReturnValue(var11);
                    }
                } else {
                    callback.setReturnValue(RotationManager.getFreePitch());
                }
            }
        }
    }

    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void cancelEntityPush(Entity entity, CallbackInfo callback) {
        if (NoPushModule.shouldCancelEntityPush((Entity) (Object) (Object) this, entity)) {
            callback.cancel();
        }
    }

    @Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true)
    private void expandPickRadius(CallbackInfoReturnable<Float> callback) {
        HitBoxesModule enabled = HitBoxesModule.getEnabled();
        if (enabled != null && enabled.appliesTo((Entity) (Object) (Object) this)) {
            callback.setReturnValue((Float) callback.getReturnValue() + (float) enabled.getHorizontalExpansion());
        }
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void onMove(MoverType moverType, Vec3 vector, CallbackInfo callback) {
        if (((Object) this) instanceof LocalPlayer) {
            NoClipModule enabled = ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
            if (enabled != null && enabled.mode.is("Vanilla")) {
                ((Entity) (Object) (Object) this).noPhysics = true;
            }
        }
    }
}
