package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

public final class WorldDepthSnapshot implements AutoCloseable {

    private GpuTexture sourceDepth;

    private RenderTarget source;

    private TextureTarget snapshot;

    @Override
    public void close() {
        this.source = null;
        this.sourceDepth = null;
        if (this.snapshot != null) {
            TextureTarget textureTarget = this.snapshot;
            this.snapshot = null;
            textureTarget.deklaifmvpBuffers();
        }
    }

    public void beginFrame() {
        this.source = null;
        this.sourceDepth = null;
    }

    public void capture(RenderTarget renderTarget) {
        this.capture(renderTarget, renderTarget == null ? null : renderTarget.getDepthTexture());
    }

    public GpuTextureView viewFor(RenderTarget renderTarget) {
        if (renderTarget == null) {
            return null;
        } else {
            return this.source == renderTarget && 
                this.snapshot != null && 
                this.snapshot.width == renderTarget.width && 
                this.snapshot.height == renderTarget.height && 
                this.sourceDepth == renderTarget.getDepthTexture() && 
                this.sourceDepth != null && 
                !this.sourceDepth.isClosed() && 
                this.snapshot.getDepthTexture()
                .getFormat() == this.sourceDepth.getFormat() ? this.snapshot.getDepthTextureView() : renderTarget.getDepthTextureView();
        }
    }

    public void capture(RenderTarget source, GpuTexture gpuTexture) {
        this.beginFrame();
        if (source != null && 
            source.width > 0 && 
            source.height > 0 && 
            gpuTexture != null && 
            !gpuTexture.isClosed() && 
            gpuTexture.getWidth(0) == source.width && 
            gpuTexture.getHeight(0) == source.height) {
            if (this.snapshot == null || 
                this.snapshot.width != source.width || 
                this.snapshot.height != source.height || 
                this.snapshot.getDepthTexture()
                .getFormat() != gpuTexture.getFormat()) {
                this.close();
                this.snapshot = new TextureTarget("daamky-world-depth", source.width, source.height, null, gpuTexture.getFormat());
            }
            RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToTexture(
                gpuTexture, 
                this.snapshot.getDepthTexture(), 
                0, 
                0, 
                0, 
                0, 
                0, 
                source.width, 
                source.height);
            this.source = source;
            this.sourceDepth = source.getDepthTexture();
        }
    }
}
