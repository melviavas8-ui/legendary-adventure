package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.function.Supplier;
import klodovka.klaifmvp.render.gui.BackdropBlur;
import klodovka.klaifmvp.render.gui.GuiPipelines;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiBackdropMixin {

    @Shadow
    @Final
    private List<?> draws;

    @Unique
    private final IntList daamky$glassSplits = new IntArrayList();

    @Unique
    private boolean daamky$previousElementWasGlass;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void daamky$resetGlassSplits(CallbackInfo callback) {
        this.daamky$glassSplits.clear();
        this.daamky$previousElementWasGlass = false;
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"))
    private void daamky$markGlassRuns(GuiElementRenderState guiElementRenderState, CallbackInfo callback) {
        boolean daamky$previousElementWasGlass = daamky$isGlassPipeline(guiElementRenderState.pipeline());
        if (daamky$previousElementWasGlass && !this.daamky$previousElementWasGlass) {
            this.daamky$glassSplits.add(this.draws.size());
        }
        this.daamky$previousElementWasGlass = daamky$previousElementWasGlass;
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"))
    private void daamky$captureBackdropBeforeGlassRuns(
        GuiRenderer guiRenderer, 
        Supplier<String> supplier, 
        RenderTarget renderTarget, 
        GpuBufferSlice gpuBufferSlice, 
        int var5, 
        int var6, 
        Operation<Void> operation) {
        int var8 = var5;
        for (int index = 0; index < this.daamky$glassSplits.size(); index++) {
            int var10 = this.daamky$glassSplits.getInt(index);
            if (var10 >= var8 && var10 < var6) {
                if (var10 > var8) {
                    operation.call(new Object[] { guiRenderer, supplier, renderTarget, gpuBufferSlice, var8, var10 });
                }
                BackdropBlur.captureNow();
                var8 = var10;
            }
        }
        if (var8 < var6) {
            operation.call(new Object[] { guiRenderer, supplier, renderTarget, gpuBufferSlice, var8, var6 });
        }
    }

    @Unique
    private static boolean daamky$isGlassPipeline(RenderPipeline renderPipeline) {
        return renderPipeline == GuiPipelines.BLUR_RECT || renderPipeline == GuiPipelines.GLASS_SHADOW;
    }
}
