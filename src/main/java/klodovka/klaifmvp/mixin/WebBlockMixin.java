package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.movement.NoWebModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WebBlock.class)
public abstract class WebBlockMixin {

    @Inject(method = "entityInside", at = @At("HEAD"))
    private void daamky$markWeb(
        BlockState blockState, 
        Level level, 
        BlockPos pos, 
        Entity entity, 
        InsideBlockEffectApplier insideBlockEffectApplier, 
        boolean var6, 
        CallbackInfo callback) {
        ((EntityWebStateAccessor) entity).daamky$setInWeb(true);
    }

    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;makeStuckInBlock(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/phys/Vec3;)V"))
    private void daamky$preserveConfiguredBypasses(
        Entity entity, 
        BlockState blockState, 
        Vec3 vector, 
        Operation<Void> operation, 
        BlockState blockState2, 
        Level level, 
        BlockPos pos, 
        Entity entity2, 
        InsideBlockEffectApplier insideBlockEffectApplier, 
        boolean var10) {
        NoWebModule enabled = ModuleManager.INSTANCE.getEnabled(NoWebModule.class);
        if (enabled != null && entity2 == Minecraft.getInstance().player && enabled.usesReallyWorld1211Bypass()) {
            if (!enabled.shouldIgnoreWebSlowdown()) {
                operation.call(new Object[] { entity, blockState, vector });
            } else if (!enabled.isTestMode()) {
                enabled.reallyWorldBypass(pos);
            }
        } else if (enabled != null && entity2 == Minecraft.getInstance().player && enabled.isGrim75Mode()) {
            if (!enabled.onGrim75WebContact(pos.immutable())) {
                operation.call(new Object[] { entity, blockState, vector });
            }
        } else {
            operation.call(new Object[] { entity, blockState, vector });
        }
    }
}
