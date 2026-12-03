package klodovka.klaifmvp.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.GpuFormat;

public final class ResizableRenderTarget {

    private final boolean useDepth;

    private final String label;

    private final GpuFormat format;

    private TextureTarget target;

    public ResizableRenderTarget(String label, GpuFormat format, boolean useDepth) {
        this.label = label;
        this.format = format;
        this.useDepth = useDepth;
    }

    public TextureTarget get() {
        return this.target;
    }

    public void release() {
        if (this.target != null) {
            this.target.deklaifmvpBuffers();
            this.target = null;
        }
    }

    public TextureTarget ensure(int var1, int var2) {
        if (this.target == null || this.target.width != var1 || this.target.height != var2) {
            if (this.target != null) {
                this.target.deklaifmvpBuffers();
            }
            this.target = new TextureTarget(
                this.label, 
                Math.max(1, var1), 
                Math.max(1, var2), 
                this.format, 
                this.useDepth ? GpuFormat.D32_FLOAT : null);
        }
        return this.target;
    }
}
