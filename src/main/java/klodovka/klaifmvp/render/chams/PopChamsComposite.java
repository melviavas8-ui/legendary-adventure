package klodovka.klaifmvp.render.chams;

import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import klodovka.klaifmvp.render.post.KawaseBlur;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;

public final class PopChamsComposite {

    private final KawaseBlur blur = new KawaseBlur("daamky-popchams");

    private static final int COMPOSITE_SIZE = new Std140SizeCalculator().putVec4().get();

    private GpuBuffer compositeUniforms;

    private static final int MAX_MIPS = 3;

    public void release() {
        this.blur.release();
        if (this.compositeUniforms != null) {
            this.compositeUniforms.close();
            this.compositeUniforms = null;
        }
    }

    public void render(RenderTarget renderTarget, RenderTarget renderTarget2, int var3) {
        if (renderTarget != null && 
            renderTarget2 != null && 
            renderTarget.getColorTextureView() != null && 
            renderTarget2.getColorTextureView() != null && 
            renderTarget2.width > 0 && 
            renderTarget2.height > 0) {
            if (this.compositeUniforms == null) {
                this.compositeUniforms = PostProcessing.createUniforms("Daamky PopChams Composite UBO", COMPOSITE_SIZE);
            }
            float var4 = Math.max(0.5F, renderTarget2.height / 1080.0F);
            float var5 = Math.max(0.05F, var3 * var4);
            int var6 = Math.clamp((long) ((int) Math.floor(Math.log(var5) / Math.log(2.0)) + 1), 1, 3);
            float var7 = Math.min(2.2F, 1.1F * (float) Math.pow(var5, 0.32F));
            float var8 = Math.min(1.5F, var3 * 0.15F + 0.45F);
            GpuSampler gpuSampler = PostProcessing.linearSampler();
            GpuTextureView gpuTextureView = this.blur.run(
                renderTarget.getColorTextureView(), 
                renderTarget2.width, 
                renderTarget2.height, 
                var6, 
                var7, 
                gpuSampler);
            PostProcessing.writeUniforms(this.compositeUniforms, COMPOSITE_SIZE, std140Builder -> std140Builder.putVec4(var8, 0.0F, 0.0F, 0.0F));
            PostProcessing.pass("Daamky PopChams Composite", WorldPipelines.POPCHAMS_COMPOSITE, renderTarget2, renderPass -> {
                renderPass.setUniform("PopChamsComposite", this.compositeUniforms);
                renderPass.setUniform("BlurredSampler", gpuTextureView, gpuSampler);
            });
        }
    }
}
