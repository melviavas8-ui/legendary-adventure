package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AnchorAuraModule;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.module.impl.visual.BlockOutlineModule;
import klodovka.klaifmvp.module.impl.visual.BoxModule;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.module.impl.visual.CrystalChamsModule;
import klodovka.klaifmvp.module.impl.visual.HitEffectModule;
import klodovka.klaifmvp.module.impl.visual.JumpCirclesModule;
import klodovka.klaifmvp.module.impl.visual.LyricsWorldModule;
import klodovka.klaifmvp.module.impl.visual.MotionBlurModule;
import klodovka.klaifmvp.module.impl.visual.ParticlesModule;
import klodovka.klaifmvp.module.impl.visual.PopChamsModule;
import klodovka.klaifmvp.module.impl.visual.SpheresModule;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import klodovka.klaifmvp.module.impl.visual.TrajectoriesModule;
import klodovka.klaifmvp.prank.PrankController;
import klodovka.klaifmvp.render.chams.ChamsRenderer;
import klodovka.klaifmvp.render.chams.CrystalChamsRenderer;
import klodovka.klaifmvp.render.chams.PopChamsRenderer;
import klodovka.klaifmvp.render.music.LyricsWorldRenderer;
import klodovka.klaifmvp.render.post.MotionBlurRenderer;
import klodovka.klaifmvp.render.post.WorldSaturationRenderer;
import klodovka.klaifmvp.render.target.TargetEffectRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldEffectRegistry {

    private static final List<WorldEffect> EFFECTS = new ArrayList<>();

    private static final WorldDepthSnapshot WORLD_DEPTH = new WorldDepthSnapshot();

    private static boolean depthNeeded;

    private static final Logger LOGGER = LoggerFactory.getLogger(WorldEffectRegistry.class);

    private static final Set<WorldEffect> FAILED = Collections.newSetFromMap(new IdentityHashMap<>());

    private static boolean needsWorldDepth() {
        TargetESPModule forRendering = TargetESPModule.getForRendering();
        AmbienceModule enabled = AmbienceModule.getEnabled();
        BoxModule enabled2 = BoxModule.getEnabled();
        return enabled != null && 
            enabled.usesAtmospherePass() || 
            MotionBlurModule.getEnabled() != null || 
            ParticlesModule.getEnabled() != null || 
            enabled2 != null && 
            !enabled2.throughWalls.getValue() || 
            LyricsWorldModule.getEnabled() != null || 
            forRendering != null && 
            forRendering.usesDonorTargetEsp();
    }

    public static void register(WorldEffect worldEffect) {
        EFFECTS.add(worldEffect);
    }

    private WorldEffectRegistry() {
    }

    private static <F> F gate(F var0, Predicate<F> predicate) {
        return (F) (var0 != null && predicate.test(var0) ? var0 : null);
    }

    public static void release() {
        for (WorldEffect worldEffect : EFFECTS) {
            if (!FAILED.contains(worldEffect)) {
                try {
                    worldEffect.release();
                } catch (LinkageError failure) {
                    failed(worldEffect, failure, false);
                }
            }
        }
        WORLD_DEPTH.close();
        depthNeeded = false;
    }

    public static void bootstrap() {
        if (EFFECTS.isEmpty()) {
            register(WorldEffect.lazy(() -> gate(AmbienceModule.getEnabled(), AmbienceModule::usesAtmospherePass), AmbienceRenderer::new, (ambienceModule, ambienceRenderer, worldRenderContext) -> ambienceRenderer.render(ambienceModule, worldRenderContext.cameraRenderState()), AmbienceRenderer::release));
            register(WorldEffect.lazy(() -> gate(AmbienceModule.getEnabled(), ambienceModule2 -> ambienceModule2.sakuraSelected() && 
                ambienceModule2.sakuraPetals.getValue()), SakuraPetalRenderer::new, (ambienceModule3, sakuraPetalRenderer, worldRenderContext2) -> sakuraPetalRenderer.render(ambienceModule3), SakuraPetalRenderer::release));
            register(WorldEffect.lazy(LyricsWorldModule::getEnabled, LyricsWorldRenderer::new, (lyricsWorldModule, lyricsWorldRenderer, worldRenderContext3) -> lyricsWorldRenderer.render(lyricsWorldModule, worldRenderContext3.tickDelta()), LyricsWorldRenderer::release));
            register(WorldEffect.lazy(() -> gate(BlockOutlineModule.getEnabled(), BlockOutlineModule::usesShader), BlockOutlineRenderer::new, (blockOutlineModule, blockOutlineRenderer, worldRenderContext4) -> blockOutlineRenderer.render(blockOutlineModule, worldRenderContext4.cameraRenderState()), BlockOutlineRenderer::release));
            register(WorldEffect.direct(JumpCirclesModule::getEnabled, (jumpCirclesModule, worldRenderContext5) -> jumpCirclesModule.renderWorld()));
            register(WorldEffect.direct(TrajectoriesModule::getEnabled, (trajectoriesModule, worldRenderContext6) -> trajectoriesModule.renderWorld()));
            register(WorldEffect.lazy(BoxModule::getEnabled, PlayerBoxRenderer::new, (boxModule, playerBoxRenderer, worldRenderContext7) -> boxModule.renderWorld(playerBoxRenderer, worldRenderContext7.tickDelta()), PlayerBoxRenderer::close));
            register(WorldEffect.direct(SpheresModule::getEnabled, (spheresModule, worldRenderContext8) -> spheresModule.renderWorld(worldRenderContext8.tickDelta())));
            register(WorldEffect.lazy(ChamsModule::getEnabled, ChamsRenderer::new, (chamsModule, chamsRenderer, worldRenderContext9) -> chamsRenderer.render(worldRenderContext9.levelRenderState(), chamsModule), ChamsRenderer::release));
            register(WorldEffect.lazy(CrystalChamsModule::getEnabled, CrystalChamsRenderer::new, (crystalChamsModule, crystalChamsRenderer, worldRenderContext10) -> crystalChamsRenderer.render(worldRenderContext10.levelRenderState(), crystalChamsModule), CrystalChamsRenderer::release));
            register(WorldEffect.lazy(PopChamsModule::getEnabled, PopChamsRenderer::new, (popChamsModule, popChamsRenderer, worldRenderContext11) -> popChamsRenderer.render(worldRenderContext11.levelRenderState(), popChamsModule), PopChamsRenderer::release));
            register(WorldEffect.direct(ParticlesModule::getEnabled, (particlesModule, worldRenderContext12) -> particlesModule.renderWorld(worldRenderContext12.tickDelta())));
            register(WorldEffect.direct(HitEffectModule::getEnabled, (hitEffectModule, worldRenderContext13) -> hitEffectModule.renderWorld(worldRenderContext13.tickDelta())));
            register(WorldEffect.direct(PrankController::active, (prankController, worldRenderContext14) -> prankController.renderWorld(worldRenderContext14.tickDelta())));
            register(WorldEffect.lazy(TargetESPModule::getForRendering, TargetEffectRenderer::new, (targetESPModule, targetEffectRenderer, worldRenderContext15) -> targetEffectRenderer.render(targetESPModule, worldRenderContext15.tickDelta(), worldRenderContext15.levelRenderState()), TargetEffectRenderer::release));
            register(WorldEffect.lazy(() -> ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class) == null && 
                ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class) == null ? null : ModuleManager.INSTANCE.getFeature(CrystalAuraModule.class), CrystalAuraEspRenderer::new, (crystalAuraModule, crystalAuraEspRenderer, worldRenderContext16) -> crystalAuraModule.renderWorld(crystalAuraEspRenderer, worldRenderContext16), CrystalAuraEspRenderer::release));
            register(WorldEffect.lazy(() -> gate(AmbienceModule.getEnabled(), AmbienceModule::usesSaturation), WorldSaturationRenderer::new, (ambienceModule4, worldSaturationRenderer, worldRenderContext17) -> worldSaturationRenderer.renderSaturation(ambienceModule4), WorldSaturationRenderer::release));
            register(WorldEffect.lazy(MotionBlurModule::getEnabled, MotionBlurRenderer::new, (motionBlurModule, motionBlurRenderer, worldRenderContext18) -> motionBlurRenderer.render(motionBlurModule), MotionBlurRenderer::release));
        }
    }

    public static GpuTextureView worldDepth(RenderTarget renderTarget) {
        return WORLD_DEPTH.viewFor(renderTarget);
    }

    public static void captureWorldDepth(RenderTarget renderTarget) {
        if (!ResourceTransition.INSTANCE.isTransitioning()) {
            if (depthNeeded) {
                WORLD_DEPTH.capture(renderTarget);
            }
        }
    }

    public static void render(WorldRenderContext worldRenderContext) {
        if (!ResourceTransition.INSTANCE.isTransitioning()) {
            for (WorldEffect worldEffect : EFFECTS) {
                if (!FAILED.contains(worldEffect)) {
                    boolean var3 = false;
                    try {
                        if (worldEffect.active()) {
                            worldEffect.render(worldRenderContext);
                        } else {
                            var3 = true;
                            worldEffect.release();
                        }
                    } catch (LinkageError failure) {
                        failed(worldEffect, failure, !var3);
                    }
                }
            }
        }
    }

    private static void failed(WorldEffect worldEffect, LinkageError failure, boolean var2) {
        if (FAILED.add(worldEffect)) {
            if (var2) {
                try {
                    worldEffect.release();
                } catch (LinkageError failure2) {
                    if (failure2 != failure) {
                        failure.addSuppressed(failure2);
                    }
                }
            }
            String var3;
            try {
                var3 = worldEffect.description();
            } catch (LinkageError failure3) {
                if (failure3 != failure) {
                    failure.addSuppressed(failure3);
                }
                var3 = worldEffect.getClass().getName();
            }
            LOGGER.error("Disabled world effect {} until restart because a required class could not load", var3, failure);
        }
    }

    public static void beginWorldFrame() {
        if (!ResourceTransition.INSTANCE.isTransitioning()) {
            WORLD_DEPTH.beginFrame();
            depthNeeded = needsWorldDepth();
            if (!depthNeeded) {
                WORLD_DEPTH.close();
            }
        }
    }
}
