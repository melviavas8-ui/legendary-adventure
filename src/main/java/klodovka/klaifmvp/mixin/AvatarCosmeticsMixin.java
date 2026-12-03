package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.cosmetic.CosmeticCape;
import klodovka.klaifmvp.cosmetic.CosmeticSync;
import klodovka.klaifmvp.cosmetic.HatRenderLayer;
import klodovka.klaifmvp.cosmetic.ImportedCosmeticLayer;
import klodovka.klaifmvp.cosmetic.WingRenderLayer;
import klodovka.klaifmvp.dance.DanceController;
import klodovka.klaifmvp.dance.DanceDigitLayer;
import klodovka.klaifmvp.module.impl.movement.NoWebModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public abstract class AvatarCosmeticsMixin<T extends Avatar & ClientAvatarEntity> extends LivingEntityRenderer<T, AvatarRenderState, PlayerModel> {

    protected AvatarCosmeticsMixin(Context context, PlayerModel playerModel, float var3) {
        super(context, playerModel, var3);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void daamky$addWings(Context context, boolean var2, CallbackInfo callback) {
        this.addLayer(new WingRenderLayer(this));
        this.addLayer(new HatRenderLayer(this));
        this.addLayer(new ImportedCosmeticLayer(this));
        this.addLayer(new DanceDigitLayer(this));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void forceCapeVisible(Avatar avatar, AvatarRenderState avatarRenderState, float var3, CallbackInfo callback) {
        if (avatarRenderState.isInvisible) {
            avatarRenderState.isInvisibleToPlayer = true;
        }
        if (NoWebModule.shouldHideLocalSneak(avatar)) {
            avatarRenderState.isCrouching = false;
            if (avatarRenderState.pose == Pose.CROUCHING) {
                avatarRenderState.pose = Pose.STANDING;
            }
            EntityDimensions dimensions = avatar.getDimensions(Pose.STANDING);
            avatarRenderState.eyeHeight = dimensions.eyeHeight();
            avatarRenderState.boundingBoxHeight = dimensions.height();
            avatarRenderState.isDiscrete = false;
            if (avatarRenderState.nameTagAttachment != null) {
                avatarRenderState.nameTagAttachment = dimensions.attachments()
                    .getNullable(EntityAttachment.NAME_TAG, 0, avatar.getYRot(var3));
            }
        }
        if (CosmeticCape.visible(avatar.getUUID())) {
            avatarRenderState.showCape = true;
        }
        ((AvatarDanceAccessor) avatarRenderState).daamky$dance(DanceController.frameFor(avatar));
        ((AvatarWingsAccessor) avatarRenderState).daamky$wings(CosmeticSync.INSTANCE.frame(avatar.getUUID()));
        ((AvatarHatAccessor) avatarRenderState).daamky$hat(CosmeticSync.INSTANCE.hatFrame(avatar.getUUID()));
        if (avatarRenderState.nameTag != null) {
            avatarRenderState.nameTag = NameProtection.protect(avatarRenderState.nameTag);
        }
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
    private void hideVanillaNameTag(Avatar avatar, double var2, CallbackInfoReturnable<Boolean> callback) {
        if (NameTagsModule.shouldHideVanillaTag()) {
            callback.setReturnValue(false);
        }
    }
}
