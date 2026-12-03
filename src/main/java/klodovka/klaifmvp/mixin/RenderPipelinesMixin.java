package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import klodovka.klaifmvp.cosmetic.CosmeticRenderTypes;
import klodovka.klaifmvp.minigame.chicken.ChickenGunRenderer;
import klodovka.klaifmvp.render.gui.GuiPipelines;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.render.target.TargetMeshRenderer;
import klodovka.klaifmvp.render.target.TargetPentagramRenderer;
import klodovka.klaifmvp.render.target.TargetScanRenderer;
import klodovka.klaifmvp.render.world.AmbienceRenderer;
import klodovka.klaifmvp.render.world.HitEffectRenderer;
import klodovka.klaifmvp.render.world.ImportedSkyRenderer;
import klodovka.klaifmvp.render.world.PlayerBoxRenderer;
import klodovka.klaifmvp.render.world.ProceduralParticleRenderer;
import klodovka.klaifmvp.render.world.SakuraPetalRenderer;
import klodovka.klaifmvp.render.world.SphereTrailRenderer;
import klodovka.klaifmvp.render.world.TrajectoryRenderer;
import klodovka.klaifmvp.render.world.WorldMeshRenderer;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderPipelines.class)
public abstract class RenderPipelinesMixin {

    @Shadow
    private static RenderPipeline registerOptional(RenderPipeline renderPipeline) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void registerGuiPipelines(CallbackInfo callback) {
        registerOptional(CosmeticRenderTypes.MATERIAL);
        for (RenderPipeline renderPipeline : TrajectoryRenderer.pipelines()) {
            registerOptional(renderPipeline);
        }
        for (RenderPipeline renderPipeline2 : WorldMeshRenderer.pipelines()) {
            registerOptional(renderPipeline2);
        }
        for (RenderPipeline renderPipeline3 : PlayerBoxRenderer.pipelines()) {
            registerOptional(renderPipeline3);
        }
        for (RenderPipeline renderPipeline4 : SphereTrailRenderer.pipelines()) {
            registerOptional(renderPipeline4);
        }
        for (RenderPipeline renderPipeline5 : TargetMeshRenderer.pipelines()) {
            registerOptional(renderPipeline5);
        }
        registerOptional(TargetScanRenderer.PIPELINE);
        registerOptional(TargetPentagramRenderer.PIPELINE);
        for (RenderPipeline renderPipeline6 : HitEffectRenderer.pipelines()) {
            registerOptional(renderPipeline6);
        }
        registerOptional(ChickenGunRenderer.PIPELINE);
        registerOptional(GuiPipelines.RECT);
        registerOptional(GuiPipelines.CROSS);
        registerOptional(GuiPipelines.TEXT);
        registerOptional(GuiPipelines.TEXTURE);
        registerOptional(WorldSpriteRenderer.SOULS_PIPELINE);
        registerOptional(WorldSpriteRenderer.GHOSTS_DEPTH_PIPELINE);
        registerOptional(WorldSpriteRenderer.SPHERES_THROUGH_PIPELINE);
        registerOptional(WorldSpriteRenderer.SPRITE_DEPTH_PIPELINE);
        registerOptional(WorldSpriteRenderer.SPRITE_THROUGH_PIPELINE);
        registerOptional(GuiPipelines.GLASS_SHADOW);
        registerOptional(GuiPipelines.BLUR_RECT);
        registerOptional(GuiPipelines.COLOR_GRID);
        registerOptional(GuiPipelines.COLOR_PICKER);
        registerOptional(GuiPipelines.ROUNDED_PROGRESS);
        registerOptional(GuiPipelines.MENU_BACKGROUND);
        registerOptional(GuiPipelines.GUI_BLUR_DOWN);
        registerOptional(GuiPipelines.GUI_BLUR_UP);
        for (RenderPipeline renderPipeline7 : GuiPipelines.itemDownscaleVariants()) {
            registerOptional(renderPipeline7);
        }
        registerOptional(WorldPipelines.ESP_KAWASE_DOWN);
        registerOptional(WorldPipelines.ESP_KAWASE_UP);
        registerOptional(ProceduralParticleRenderer.pipeline());
        registerOptional(WorldPipelines.HAND_PLASMA);
        registerOptional(WorldPipelines.HAND_AURORA);
        registerOptional(WorldPipelines.BLOCK_OUTLINE_MERCURY);
        registerOptional(WorldPipelines.BLOCK_OUTLINE_EMBER);
        registerOptional(WorldPipelines.BLOCK_OUTLINE_CRYSTAL);
        registerOptional(WorldPipelines.WORLD_SKY_CLOUDS_DEEP_SPACE);
        registerOptional(WorldPipelines.WORLD_SKY_CLOUDS_NEBULA);
        registerOptional(WorldPipelines.WORLD_SKY_CLOUDS_PLASMA);
        registerOptional(WorldPipelines.WORLD_SKY_DEEP_SPACE);
        registerOptional(WorldPipelines.WORLD_SKY_NEBULA);
        registerOptional(WorldPipelines.WORLD_SKY_PLASMA);
        registerOptional(WorldPipelines.WORLD_SATURATION);
        registerOptional(WorldPipelines.CHAMS_SOLID);
        registerOptional(WorldPipelines.CHAMS_PLASMA);
        registerOptional(WorldPipelines.CHAMS_NEBULA);
        registerOptional(WorldPipelines.CHAMS_HOLOGRAM);
        registerOptional(WorldPipelines.CHAMS_MAGMA);
        registerOptional(WorldPipelines.CHAMS_GLASS);
        registerOptional(WorldPipelines.CHAMS_OUTLINE);
        registerOptional(WorldPipelines.CHAMS_INTERNAL);
        registerOptional(WorldPipelines.CHAMS_GLOW);
        registerOptional(WorldPipelines.CHAMS_GLOW_ADDITIVE);
        registerOptional(WorldPipelines.POPCHAMS_ADDITIVE);
        registerOptional(WorldPipelines.POPCHAMS_ADDITIVE_SOLID);
        registerOptional(WorldPipelines.POPCHAMS_TRANSLUCENT);
        registerOptional(WorldPipelines.POPCHAMS_TRANSLUCENT_SOLID);
        registerOptional(WorldPipelines.POPCHAMS_MASK);
        registerOptional(WorldPipelines.POPCHAMS_MASK_SOLID);
        registerOptional(WorldPipelines.POPCHAMS_COMPOSITE);
        registerOptional(WorldPipelines.MOTION_BLUR);
        registerOptional(AmbienceRenderer.PIPELINE);
        registerOptional(AmbienceRenderer.BLUR);
        for (RenderPipeline renderPipeline8 : ImportedSkyRenderer.PIPELINES) {
            registerOptional(renderPipeline8);
        }
        registerOptional(SakuraPetalRenderer.SURFACE);
        registerOptional(SakuraPetalRenderer.GLOW);
    }
}
