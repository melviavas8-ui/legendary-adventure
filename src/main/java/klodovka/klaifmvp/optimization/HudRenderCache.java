package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.animation.HudVisibilityAnimation;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;

public final class HudRenderCache {

    public static boolean suppressLiveParts;

    private static final RenderPipeline COMPOSITE = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withLocation(Identifier.fromNamespaceAndPath("daamky", "pipeline/hud_composite"))
        .withVertexShader("core/screenquad")
        .withFragmentShader("core/blit_screen")
        .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
        .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA), GpuFormat.RGBA8_UNORM, 7))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .build();

    private static long lastRefresh;

    private static TextureTarget target;

    private static boolean active;

    private static final Vector4f CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

    private static boolean refresh;

    private static boolean drawing;

    public static RenderTarget drawTarget() {
        return drawing ? target : null;
    }

    public static void drawIntoTexture(Runnable runnable) {
        RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(target.getColorTexture(), CLEAR, target.getDepthTexture(), 0.0);
        drawing = true;
        try {
            runnable.run();
        } finally {
            drawing = false;
        }
    }

    public static void composite() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(
            () -> "daamky$optimization hud composite", 
            renderTarget.getColorTextureView(), 
            Optional.empty(), 
            renderTarget.getDepthTextureView(), 
            OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(COMPOSITE));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("InSampler", target.getColorTextureView(), RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.NEAREST));
            renderPass.draw(3, 1, 0, 0);
        }
    }

    public static boolean active() {
        return active;
    }

    public static void beginFrame(boolean var0) {
        if (!OptimizationOptions.hudCache()) {
            active = false;
        } else {
            Minecraft client = Minecraft.getInstance();
            boolean var2 = active;
            long lastRefresh2 = System.nanoTime();
            active = HudCacheThreshold.update(lastRefresh2, FrameInterval.intervalNs(lastRefresh2)) && 
                OptimizationOptions.hudCache() && 
                var0 && 
                client.level != null && 
                client.gui.screen() == null && 
                client.gui.overlay() == null;
            active = active & !ClickGuiManager.isVisible();
            active = active & (!BetterMinecraftModule.animates("Открытие таба") || 
                !client.options.keyPlayerList.isDown() && 
                !HudVisibilityAnimation.INSTANCE.visible());
            if (active) {
                int width = client.getWindow().getWidth();
                int height = client.getWindow().getHeight();
                refresh = !var2 || 
                    target == null || 
                    target.width != width || 
                    target.height != height || 
                    lastRefresh2 - lastRefresh >= FrameInterval.intervalNs(lastRefresh2);
                if (refresh) {
                    lastRefresh = lastRefresh2;
                    if (target == null) {
                        target = new TextureTarget("daamky-hud-cache", width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
                    } else if (target.width != width || target.height != height) {
                        target.resize(width, height);
                    }
                }
            }
        }
    }

    private HudRenderCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static boolean skipExtraction() {
        return active && !refresh;
    }

    public static RenderTarget redirect(RenderTarget renderTarget) {
        return drawing && renderTarget != target && renderTarget == Minecraft.getInstance().gameRenderer.mainRenderTarget() ? target : null;
    }

    public static void clear() {
        active = false;
        refresh = true;
        drawing = false;
        suppressLiveParts = false;
        lastRefresh = 0L;
        if (target != null) {
            target.deklaifmvpBuffers();
            target = null;
        }
    }
}
