package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfFont.Bounds;
import klodovka.klaifmvp.render.font.SdfFont.Glyph;
import klodovka.klaifmvp.render.font.SdfFont.Line;
import klodovka.klaifmvp.render.font.SdfFont.Paragraph;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

public final class TextRenderState extends GuiRenderState {

    private final float size;

    private final float letterSpacing;

    private final SdfFont font;

    private final boolean sdfOnly;

    private final float offsetX;

    private final float x;

    private final int color;

    private final float outlineThickness;

    private final float offsetY;

    private final float y;

    private final Paragraph paragraph;

    private final int outlineColor;

    private final TextAlignment align;

    private final float fontWeight;

    private static float boundsX(float var0, float var1, TextAlignment textAlignment) {
        return switch(textAlignment) {
            case LEFT ->
                var0;
            case CENTER ->
                var0 - var1 * 0.5F;
            case RIGHT ->
                var0 - var1;
        };
    }

    @Override
    public TextureSetup textureSetup() {
        return this.font.textureSetup();
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.TEXT;
    }

    public TextRenderState(
        Matrix3x2fc pose, 
        SdfFont font, 
        float x, 
        float y, 
        float size, 
        Paragraph paragraph, 
        int color, 
        int outlineColor, 
        float outlineThickness, 
        float fontWeight, 
        boolean sdfOnly, 
        float letterSpacing, 
        TextAlignment align, 
        float offsetX, 
        float offsetY, 
        ScreenRectangle bounds) {
        super(pose, bounds, boundsX(x, paragraph.maxWidth(size, letterSpacing), align) + offsetX - (outlineThickness + 2.0F), y + offsetY - (outlineThickness + 2.0F), paragraph.maxWidth(size, letterSpacing) + (outlineThickness + 2.0F) * 2.0F, (paragraph.lines()
            .isEmpty() ? 0.0F : font.lineHeight(size) * paragraph.lines()
            .size()) + (outlineThickness + 2.0F) * 2.0F);
        this.font = font;
        this.x = x;
        this.y = y;
        this.size = size;
        this.paragraph = paragraph;
        this.color = color;
        this.outlineColor = outlineColor;
        this.outlineThickness = outlineThickness;
        this.fontWeight = fontWeight;
        this.sdfOnly = sdfOnly;
        this.letterSpacing = letterSpacing;
        this.align = align;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    private void addVertex(
        VertexConsumer vertexConsumer, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        int var6, 
        int var7, 
        int var8, 
        float var9) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), var9)
            .setColor(this.color)
            .setUv(var4, var5)
            .setUv1(var6, var7)
            .setUv2(var8, 0)
            .setNormal(this.fontWeight, this.sdfOnly ? 1.0F : 0.0F, 0.0F)
            .setLineWidth(this.outlineThickness);
    }

    private float alignedX(float var1) {
        return switch(this.align) {
            case LEFT ->
                this.x;
            case CENTER ->
                this.x - var1 * 0.5F;
            case RIGHT ->
                this.x - var1;
        };
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = this.y + this.offsetY + this.font.ascender(this.size);
        float var3 = this.font.lineHeight(this.size);
        int var4 = PackedGuiAttributes.packU8Pair(this.outlineColor >> 16 & 0xFF, this.outlineColor >> 8 & 0xFF);
        int var5 = PackedGuiAttributes.packU8Pair(this.outlineColor & 0xFF, this.outlineColor >>> 24 & 0xFF);
        int var6 = PackedGuiAttributes.packRadius(this.font.distanceRange());
        float var7 = this.font.localPxPerSdfUnit(this.size);
        float var8 = this.outlineThickness > 0.0F ? this.outlineThickness : 0.0F;
        float var9 = var8 / this.size;
        float var10 = var8 * (this.font.atlasSize() / this.size) / this.font.atlasWidth();
        float var11 = var8 * (this.font.atlasSize() / this.size) / this.font.atlasHeight();
        var lines = this.paragraph.lines();
        for (int index = 0; index < lines.size(); index++) {
            Line line = (Line) lines.get(index);
            float var15 = this.alignedX(line.width(this.size, this.letterSpacing)) + this.offsetX;
            float var16 = var2 + var3 * index;
            for (int index2 = 0; index2 < line.glyphCount(); index2++) {
                Glyph glyph = line.glyphAt(index2);
                Bounds bounds = glyph.planeBounds();
                if (bounds != null) {
                    float var20 = var15 + line.penX(index2, this.size, this.letterSpacing);
                    float var21 = var20 + (bounds.left() - var9) * this.size;
                    float var22 = var20 + (bounds.right() + var9) * this.size;
                    float var23 = var16 - (bounds.top() + var9) * this.size;
                    float var24 = var16 - (bounds.bottom() - var9) * this.size;
                    float var25 = glyph.u0() - var10;
                    float var26 = glyph.u1() + var10;
                    float var27 = glyph.v0() - var11;
                    float var28 = glyph.v1() + var11;
                    this.addVertex(vertexConsumer, var21, var23, var25, var27, var4, var5, var6, var7);
                    this.addVertex(vertexConsumer, var21, var24, var25, var28, var4, var5, var6, var7);
                    this.addVertex(vertexConsumer, var22, var24, var26, var28, var4, var5, var6, var7);
                    this.addVertex(vertexConsumer, var22, var23, var26, var27, var4, var5, var6, var7);
                }
            }
        }
    }
}
