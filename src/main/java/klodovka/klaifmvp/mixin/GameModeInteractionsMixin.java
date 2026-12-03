package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.player.BlockAttackEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayer;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.CriticalsModule;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import klodovka.klaifmvp.module.impl.combat.CrystalOptimizerModule;
import klodovka.klaifmvp.module.impl.combat.MaceHelperModule;
import klodovka.klaifmvp.module.impl.combat.NoFriendDamageModule;
import klodovka.klaifmvp.module.impl.misc.FastBreakModule;
import klodovka.klaifmvp.module.impl.misc.GodModeModule;
import klodovka.klaifmvp.module.impl.visual.HitEffectModule;
import klodovka.klaifmvp.neuro.RotationDatasetRecorder;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeInteractionsMixin {

    @Inject(method = { "startDeklaifmvpBlock", "continueDeklaifmvpBlock" }, at = @At("HEAD"))
    private void daamky$fastBreak(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> callback) {
        FastBreakModule.beforeDeklaifmvpBlock((MultiPlayerGameMode) (Object) (Object) (Object) this);
    }

    @Inject(method = "handlePlaceRecipe", at = @At("HEAD"), cancellable = true)
    private void daamky$godModeCrafting(int var1, RecipeDisplayId recipeDisplayId, boolean var3, CallbackInfo callback) {
        if (!GodModeModule.prepareInventoryCrafting(var1)) {
            callback.cancel();
        }
    }

    @WrapMethod(method = "handleContainerInput")
    private void daamky$godModeInventoryInput(
        int var1, 
        int var2, 
        int var3, 
        ContainerInput containerInput, 
        Player player, 
        Operation<Void> operation) {
        if (!GodModeModule.handleInventoryClick(
            var1, 
            var2, 
            var3, 
            containerInput, 
            player, 
            (var1x, var2x, var3x, containerInput2, player2) -> operation.call(new Object[] { var1x, var2x, var3x, containerInput2, player2 }))) {
            operation.call(new Object[] { var1, var2, var3, containerInput, player });
        }
    }

    @WrapMethod(method = "useItem")
    private InteractionResult daamky$trackWindCharge(Player player, InteractionHand interactionHand, Operation<InteractionResult> operation) {
        boolean var4 = player.getItemInHand(interactionHand).is(Items.WIND_CHARGE);
        InteractionResult interactionResult = (InteractionResult) operation.call(new Object[] { player, interactionHand });
        if (var4 && interactionResult.consumesAction() && player instanceof LocalPlayer player2) {
            MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
            if (enabled != null) {
                enabled.onWindChargeUsed(player2);
            }
        }
        return interactionResult;
    }

    @WrapMethod(method = "useItemOn")
    private InteractionResult daamky$onUseItemOn(LocalPlayer player, InteractionHand interactionHand, BlockHitResult blockHitResult, Operation<InteractionResult> operation) {
        ItemStack itemInHand = player.getItemInHand(interactionHand);
        Item item = itemInHand.getItem();
        InteractionResult interactionResult = (InteractionResult) operation.call(new Object[] { player, interactionHand, blockHitResult });
        if (interactionResult.consumesAction() && 
            EventBus.hasListeners(BlockAttackEvent.class) && 
            player.level() != null && 
            item instanceof BlockItem blockItem) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState blockState = player.level().getBlockState(blockPos);
            BlockPos pos = blockState.canBeReplaced() ? blockPos : blockPos.relative(blockHitResult.getDirection());
            EventBus.call(new BlockAttackEvent(blockItem.getBlock(), pos));
        }
        return interactionResult;
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttackFakePlayer(Player player, Entity entity, CallbackInfo callback) {
        if (NoFriendDamageModule.shouldBlock(entity)) {
            callback.cancel();
        } else {
            if (!(entity instanceof FakePlayer)) {
                CriticalsModule.onAttackPreStatic(entity);
            }
            RotationDatasetRecorder.INSTANCE.markAttack(entity);
            HitEffectModule enabled = HitEffectModule.getEnabled();
            if (enabled != null) {
                enabled.trackAttack(entity);
            }
            if (FakePlayers.isFakePlayer(entity)) {
                FakePlayers.handleAttack(player, (FakePlayer) entity);
                if (enabled != null) {
                    enabled.impact(entity);
                }
                callback.cancel();
            } else {
                if (entity instanceof EndCrystal endCrystal) {
                    CrystalOptimizerModule crystalOptimizerModule = CrystalOptimizerModule.INSTANCE;
                    if (crystalOptimizerModule != null && crystalOptimizerModule.isEnabled()) {
                        crystalOptimizerModule.onCrystalAttacked(endCrystal);
                    }
                }
                if (entity instanceof Player player2) {
                    CrystalAuraModule enabled2 = ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class);
                    if (enabled2 != null) {
                        enabled2.beforeMeleeAttack(player2);
                    }
                }
            }
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void daamky$crystalKnockbackPrediction(Player player, Entity entity, CallbackInfo callback) {
        if (!(entity instanceof FakePlayer)) {
            CriticalsModule.onAttackPostStatic(entity);
        }
        if (entity instanceof Player player2) {
            CrystalAuraModule enabled = ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class);
            if (enabled != null) {
                enabled.afterMeleeAttack(player2);
            }
        }
    }
}
