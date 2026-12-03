package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import net.minecraft.client.Minecraft;

final class SceneCapture {

    private final String label;

    private TextureTarget copy;

    SceneCapture(String label) {
        this.label = label;
    }

    void release() {
        if (this.copy != null) {
            this.copy.deklaifmvpBuffers();
            this.copy = null;
        }
    }

    TextureTarget capture() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (renderTarget != null && renderTarget.getColorTexture() != null && renderTarget.getColorTextureView() != null) {
            if (this.copy == null || this.copy.width != renderTarget.width || this.copy.height != renderTarget.height) {
                if (this.copy != null) {
                    this.copy.deklaifmvpBuffers();
                }
                this.copy = new TextureTarget(this.label, renderTarget.width, renderTarget.height, GpuFormat.RGBA8_UNORM, null);
            }
            if (this.copy.getColorTexture() != null && this.copy.getColorTextureView() != null) {
                RenderSystem.getDevice()
                    .createCommandEncoder()
                    .copyTextureToTexture(
                    renderTarget.getColorTexture(), 
                    this.copy.getColorTexture(), 
                    0, 
                    0, 
                    0, 
                    0, 
                    0, 
                    renderTarget.width, 
                    renderTarget.height);
                return this.copy;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }
}
