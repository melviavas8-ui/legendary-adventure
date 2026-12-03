package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

public final class RoundedRectState extends GuiRenderState {

    private final float bottomLeftRadius;

    private final boolean shadow;

    private final float borderThickness;

    private final float topRightRadius;

    private final int bottomRightColor;

    private final float y1;

    private final int shadowColor;

    private final float x0;

    private final int topLeftColor;

    private final float x1;

    private final int topRightColor;

    private boolean glassShadow;

    private final float topLeftRadius;

    private final float bottomRightRadius;

    private final int bottomLeftColor;

    private final float y0;

    private final int borderColor;

    private final float shadowBlur;

    public static RoundedRectState glassShadow(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        float var9, 
        int shadowColor, 
        ScreenRectangle bounds) {
        RoundedRectState roundedRectState = shadow(pose, x0, y0, x1, y1, var5, var6, var7, var8, var9, shadowColor, bounds);
        roundedRectState.glassShadow = true;
        return roundedRectState;
    }

    public RoundedRectState(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        int topLeftColor, 
        int bottomLeftColor, 
        int bottomRightColor, 
        int topRightColor, 
        float var10, 
        float var11, 
        float var12, 
        float var13, 
        float borderThickness, 
        int borderColor, 
        ScreenRectangle bounds) {
        this(pose, x0, y0, x1, y1, topLeftColor, bottomLeftColor, bottomRightColor, topRightColor, var10, var11, var12, var13, borderThickness, borderColor, 0.0F, 0, false, bounds);
    }

    public RoundedRectState(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        int topLeftColor, 
        float var7, 
        float borderThickness, 
        int borderColor, 
        ScreenRectangle bounds) {
        this(pose, x0, y0, x1, y1, topLeftColor, topLeftColor, topLeftColor, topLeftColor, var7, var7, var7, var7, borderThickness, borderColor, 0.0F, 0, false, bounds);
    }

    private static float spread(float var0) {
        return Math.max(var0, 1.0F);
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    private void addVertex(
        VertexConsumer vertexConsumer, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        int var7, 
        int var8, 
        int var9, 
        int var10, 
        float var11, 
        float var12, 
        float var13, 
        float var14, 
        int var15) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), var6)
            .setColor(var15)
            .setUv(var4, var5)
            .setUv1(var7, var8)
            .setUv2(var9, var10)
            .setNormal(var12, var13, var14)
            .setLineWidth(var11);
    }

    @Override
    public RenderPipeline pipeline() {
        return this.glassShadow ? GuiPipelines.GLASS_SHADOW : GuiPipelines.RECT;
    }

    public RoundedRectState(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        int topLeftColor, 
        int bottomLeftColor, 
        int bottomRightColor, 
        int topRightColor, 
        float var10, 
        float var11, 
        float var12, 
        float var13, 
        float borderThickness, 
        int borderColor, 
        float shadowBlur, 
        int shadowColor, 
        boolean shadow, 
        ScreenRectangle bounds) {
        super(pose, bounds, shadow ? x0 - spread(shadowBlur) : x0, shadow ? y0 - spread(shadowBlur) : y0, x1 - x0 + (shadow ? spread(shadowBlur) * 2.0F : 0.0F), y1 - y0 + (shadow ? spread(shadowBlur) * 2.0F : 0.0F));
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.topLeftColor = topLeftColor;
        this.bottomLeftColor = bottomLeftColor;
        this.bottomRightColor = bottomRightColor;
        this.topRightColor = topRightColor;
        this.topLeftRadius = clampRadius(var10);
        this.topRightRadius = clampRadius(var11);
        this.bottomRightRadius = clampRadius(var12);
        this.bottomLeftRadius = clampRadius(var13);
        this.borderThickness = borderThickness;
        this.borderColor = borderColor;
        this.shadowBlur = shadowBlur;
        this.shadowColor = shadowColor;
        this.shadow = shadow;
    }

    public static RoundedRectState shadow(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        float var9, 
        int shadowColor, 
        ScreenRectangle bounds) {
        return new RoundedRectState(
            pose, 
            x0, 
            y0, 
            x1, 
            y1, 
            0, 
            0, 
            0, 
            0, 
            var5, 
            var6, 
            var7, 
            var8, 
            0.0F, 
            0, 
            Math.max(var9, 1.0F), 
            shadowColor, 
            true, 
            bounds);
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = (this.x1 - this.x0) * 0.5F;
        float var3 = (this.y1 - this.y0) * 0.5F;
        float var4 = this.shadow ? spread(this.shadowBlur) : 0.0F;
        int var5 = this.shadow ? this.shadowColor : this.borderColor;
        float var6 = PackedGuiAttributes.packZ(this.shadow ? this.shadowBlur : this.borderThickness, var5 >>> 24 & 0xFF, this.shadow);
        int var7 = PackedGuiAttributes.packSize(var2 * 2.0F);
        int var8 = PackedGuiAttributes.packSize(var3 * 2.0F);
        int var9 = PackedGuiAttributes.packRadius(this.topLeftRadius);
        int var10 = PackedGuiAttributes.packRadius(this.topRightRadius);
        float var11 = PackedGuiAttributes.packDual12(this.bottomRightRadius, this.bottomLeftRadius);
        float var12 = PackedGuiAttributes.snormChannel(var5 >> 16 & 0xFF);
        float var13 = PackedGuiAttributes.snormChannel(var5 >> 8 & 0xFF);
        float var14 = PackedGuiAttributes.snormChannel(var5 & 0xFF);
        float var15 = var2 + var4;
        float var16 = var3 + var4;
        this.addVertex(
            vertexConsumer, 
            this.x0 - var4, 
            this.y0 - var4, 
            -var15, 
            -var16, 
            var6, 
            var7, 
            var8, 
            var9, 
            var10, 
            var11, 
            var12, 
            var13, 
            var14, 
            this.topLeftColor);
        this.addVertex(
            vertexConsumer, 
            this.x0 - var4, 
            this.y1 + var4, 
            -var15, 
            var16, 
            var6, 
            var7, 
            var8, 
            var9, 
            var10, 
            var11, 
            var12, 
            var13, 
            var14, 
            this.bottomLeftColor);
        this.addVertex(
            vertexConsumer, 
            this.x1 + var4, 
            this.y1 + var4, 
            var15, 
            var16, 
            var6, 
            var7, 
            var8, 
            var9, 
            var10, 
            var11, 
            var12, 
            var13, 
            var14, 
            this.bottomRightColor);
        this.addVertex(
            vertexConsumer, 
            this.x1 + var4, 
            this.y0 - var4, 
            var15, 
            -var16, 
            var6, 
            var7, 
            var8, 
            var9, 
            var10, 
            var11, 
            var12, 
            var13, 
            var14, 
            this.topRightColor);
    }

    private static float clampRadius(float var0) {
        return InterpolationMath.clamp(var0, 0.0F, 255.9375F);
    }
}
