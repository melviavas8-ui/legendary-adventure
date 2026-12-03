package klodovka.klaifmvp.render.post;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;

public final class KawaseBlur {

    private final List<TextureTarget> mips = new ArrayList<>(4);

    private final RenderPipeline upPipeline;

    private final int uniformSize;

    public static final int ESP_UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putVec2().putFloat().get();

    private final List<GpuBuffer> passUniforms = new ArrayList<>(8);

    private final RenderPipeline downPipeline;

    private final String name;

    private final UniformWriter uniformWriter;

    public static final int HANDS_UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putFloat().putFloat().get();

    private final String downUniformName;

    private final String upUniformName;

    private GpuBuffer passUniforms(int var1) {
        while (this.passUniforms.size() <= var1) {
            int var2 = this.passUniforms.size();
            this.passUniforms.add(PostProcessing.createUniforms(this.name + " kawase UBO " + var2, this.uniformSize));
        }
        return this.passUniforms.get(var1);
    }

    public GpuTextureView run(GpuTextureView gpuTextureView, int var2, int var3, int var4, float var5, GpuSampler gpuSampler) {
        return this.run(gpuTextureView, var2, var3, var4, var5, var5, 1.0F, 1.0F, gpuSampler);
    }

    public KawaseBlur(String name) {
        this(name, WorldPipelines.ESP_KAWASE_DOWN, WorldPipelines.ESP_KAWASE_UP, "KawaseDownUniforms", "KawaseUpUniforms", ESP_UNIFORM_SIZE, (std140Builder, var1x, var2, var3, var4) -> std140Builder.putVec2(0.5F / var1x, 0.5F / var2)
            .putVec2(0.0F, 0.0F)
            .putFloat(var3));
    }

    public KawaseBlur(
        String name, 
        RenderPipeline downPipeline, 
        RenderPipeline upPipeline, 
        String downUniformName, 
        String upUniformName, 
        int uniformSize, 
        UniformWriter uniformWriter) {
        this.name = name;
        this.downPipeline = downPipeline;
        this.upPipeline = upPipeline;
        this.downUniformName = downUniformName;
        this.upUniformName = upUniformName;
        this.uniformSize = uniformSize;
        this.uniformWriter = uniformWriter;
    }

    public GpuTextureView run(
        GpuTextureView gpuTextureView, 
        int var2, 
        int var3, 
        int var4, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        GpuSampler gpuSampler) {
        int var10 = Math.max(1, var4);
        this.ensureMips(var2, var3, var10);
        int var11 = 0;
        GpuTextureView gpuTextureView2 = gpuTextureView;
        float var13 = var2;
        float var14 = var3;
        for (int index = 0; index < var10; index++) {
            TextureTarget textureTarget = this.mips.get(index);
            this.runPass(
                var11++, 
                this.downPipeline, 
                this.downUniformName, 
                textureTarget, 
                gpuTextureView2, 
                var13, 
                var14, 
                var5, 
                var7, 
                gpuSampler);
            gpuTextureView2 = textureTarget.getColorTextureView();
            var13 = textureTarget.width;
            var14 = textureTarget.height;
        }
        for (int index2 = var10 - 1; index2 > 0; index2--) {
            TextureTarget textureTarget2 = this.mips.get(index2);
            TextureTarget textureTarget3 = this.mips.get(index2 - 1);
            this.runPass(
                var11++, 
                this.upPipeline, 
                this.upUniformName, 
                textureTarget3, 
                textureTarget2.getColorTextureView(), 
                textureTarget2.width, 
                textureTarget2.height, 
                var6, 
                var8, 
                gpuSampler);
        }
        return this.mips.getFirst().getColorTextureView();
    }

    private void runPass(
        int var1, 
        RenderPipeline renderPipeline, 
        String var3, 
        TextureTarget textureTarget, 
        GpuTextureView gpuTextureView, 
        float var6, 
        float var7, 
        float var8, 
        float var9, 
        GpuSampler gpuSampler) {
        GpuBuffer buffer = this.passUniforms(var1);
        PostProcessing.writeUniforms(buffer, this.uniformSize, std140Builder -> this.uniformWriter.write(
            std140Builder, 
            var6, 
            var7, 
            var8, 
            var9));
        PostProcessing.pass(this.name + " blur", renderPipeline, textureTarget.getColorTextureView(), renderPass -> {
            renderPass.setUniform(var3, buffer);
            renderPass.setUniform("CurrentInput", gpuTextureView, gpuSampler);
        });
    }

    public void release() {
        for (TextureTarget textureTarget : this.mips) {
            if (textureTarget != null) {
                textureTarget.deklaifmvpBuffers();
            }
        }
        this.mips.clear();
        for (GpuBuffer buffer : this.passUniforms) {
            buffer.close();
        }
        this.passUniforms.clear();
    }

    private void ensureMips(int var1, int var2, int var3) {
        while (this.mips.size() < var3) {
            this.mips.add(null);
        }
        int var4 = var1;
        int var5 = var2;
        for (int index = 0; index < var3; index++) {
            var4 = Math.max(1, var4 / 2);
            var5 = Math.max(1, var5 / 2);
            TextureTarget textureTarget = this.mips.get(index);
            if (textureTarget == null || textureTarget.width != var4 || textureTarget.height != var5) {
                if (textureTarget != null) {
                    textureTarget.deklaifmvpBuffers();
                }
                this.mips.set(index, new TextureTarget(this.name + "-mip-" + index, var4, var5, WorldPipelines.EFFECT_FORMAT, null));
            }
        }
    }

    @FunctionalInterface
    public interface UniformWriter {

        void write(Std140Builder std140Builder, float var2, float var3, float var4, float var5);
    }
}
