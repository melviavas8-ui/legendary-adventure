package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

public final class TextureRenderState extends GuiRenderState {

    private final Identifier managedTextureId;

    private final float y;

    private final ManagedTexture texture;

    private final float v1;

    private final float height;

    private final float u0;

    private final float u1;

    private final float width;

    private final int color;

    private final float cornerRadius;

    private final float deviceScale;

    private final FilterMode managedFilter;

    private final float v0;

    private final float x;

    private void addVertex(
        VertexConsumer vertexConsumer, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        int var8, 
        int var9) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), 0.0F)
            .setColor(this.color)
            .setUv(var4, var5)
            .setUv1(PackedGuiAttributes.packSignedSize(var6), PackedGuiAttributes.packSignedSize(var7))
            .setUv2(var8, var9)
            .setNormal(0.0F, 0.0F, 1.0F)
            .setLineWidth(Math.max(this.cornerRadius, 0.0F));
    }

    public TextureRenderState(
        Matrix3x2fc pose, 
        Identifier identifier, 
        boolean var3, 
        float x, 
        float y, 
        float width, 
        float height, 
        float u0, 
        float v0, 
        float u1, 
        float v1, 
        int color, 
        float cornerRadius, 
        ScreenRectangle bounds) {
        this(pose, identifier, var3, FilterMode.LINEAR, x, y, width, height, u0, v0, u1, v1, color, cornerRadius, bounds);
    }

    public TextureRenderState(
        Matrix3x2fc pose, 
        Identifier identifier, 
        boolean var3, 
        FilterMode managedFilter, 
        float x, 
        float y, 
        float width, 
        float height, 
        float u0, 
        float v0, 
        float u1, 
        float v1, 
        int color, 
        float cornerRadius, 
        ScreenRectangle bounds) {
        super(pose, bounds, x, y, width, height);
        this.texture = var3 ? null : ManagedTexture.load(identifier);
        this.managedTextureId = var3 ? identifier : null;
        this.managedFilter = managedFilter;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.u0 = u0;
        this.v0 = v0;
        this.u1 = u1;
        this.v1 = v1;
        this.color = color;
        this.cornerRadius = cornerRadius;
        float var16 = Math.max((float) Math.hypot(pose.m00(), pose.m01()), (float) Math.hypot(pose.m10(), pose.m11()));
        this.deviceScale = Math.max(1, MinecraftAccess.mc.getWindow().getGuiScale()) * Math.max(var16, 0.01F);
    }

    public TextureRenderState(
        Matrix3x2fc pose, 
        Identifier identifier, 
        float x, 
        float y, 
        float width, 
        float height, 
        int color, 
        ScreenRectangle bounds) {
        this(pose, identifier, false, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, color, 0.0F, bounds);
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.TEXTURE;
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = this.width * 0.5F;
        float var3 = this.height * 0.5F;
        int var4 = PackedGuiAttributes.packSize(this.width);
        int var5 = PackedGuiAttributes.packSize(this.height);
        this.addVertex(vertexConsumer, this.x, this.y, this.u0, this.v0, -var2, -var3, var4, var5);
        this.addVertex(vertexConsumer, this.x, this.y + this.height, this.u0, this.v1, -var2, var3, var4, var5);
        this.addVertex(vertexConsumer, this.x + this.width, this.y + this.height, this.u1, this.v1, var2, var3, var4, var5);
        this.addVertex(vertexConsumer, this.x + this.width, this.y, this.u1, this.v0, var2, -var3, var4, var5);
    }

    @Override
    public TextureSetup textureSetup() {
        if (this.texture != null) {
            float var1 = Math.max(Math.abs(this.u1 - this.u0), 0.01F);
            float var2 = Math.max(Math.abs(this.v1 - this.v0), 0.01F);
            return this.texture.textureSetup(this.width * this.deviceScale / var1, this.height * this.deviceScale / var2);
        } else {
            return TextureSetup.singleTexture(MinecraftAccess.mc.getTextureManager()
                .getTexture(this.managedTextureId)
                .getTextureView(), RenderSystem.getSamplerCache()
                .getClampToEdge(this.managedFilter, false));
        }
    }
}
