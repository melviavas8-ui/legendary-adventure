package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

public final class ColorGridState extends GuiRenderState {

    private final float radius;

    private final int rows;

    private final int color;

    private final float selectedThickness;

    private final float hoveredThickness;

    private final int columns;

    private final float x;

    private final ColorGridTexture texture;

    private final float y;

    private final float cellSize;

    private final int hoveredIndex;

    private final int selectedIndex;

    @Override
    public TextureSetup textureSetup() {
        return this.texture.textureSetup();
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
        int var10) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), var6)
            .setColor(this.color)
            .setUv(var4, var5)
            .setUv1(var9, var10)
            .setUv2(var7, var8)
            .setNormal(0.0F, 0.0F, 1.0F)
            .setLineWidth(this.radius);
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.COLOR_GRID;
    }

    public ColorGridState(
        Matrix3x2fc pose, 
        float x, 
        float y, 
        float var4, 
        int columns, 
        float var6, 
        int color, 
        int selectedIndex, 
        float var9, 
        int hoveredIndex, 
        float var11, 
        int[] values, 
        ScreenRectangle bounds) {
        super(pose, bounds, x, y, Math.max(1.0F, var4) * Math.max(1, columns), Math.max(1.0F, var4) * Math.max(1, values.length / Math.max(1, columns)));
        this.texture = ColorGridTexture.load(columns, values);
        this.x = x;
        this.y = y;
        this.cellSize = Math.max(1.0F, var4);
        this.columns = Math.max(1, columns);
        this.rows = Math.max(1, values.length / this.columns);
        this.radius = Math.max(0.0F, var6);
        this.color = color;
        this.selectedIndex = selectedIndex;
        this.selectedThickness = Math.max(0.0F, var9);
        this.hoveredIndex = hoveredIndex;
        this.hoveredThickness = Math.max(0.0F, var11);
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = this.cellSize * this.columns;
        float var3 = this.cellSize * this.rows;
        float var4 = PackedGuiAttributes.packDual12Raw(this.selectedIndex + 1, this.hoveredIndex + 1);
        int var5 = PackedGuiAttributes.packU8Pair(Math.round(this.selectedThickness * 8.0F), Math.round(this.hoveredThickness * 8.0F));
        int var6 = PackedGuiAttributes.packU8Pair(this.columns, this.rows);
        int var7 = PackedGuiAttributes.packSize(var2);
        int var8 = PackedGuiAttributes.packSize(var3);
        this.addVertex(vertexConsumer, this.x, this.y, 0.0F, 0.0F, var4, var5, var6, var7, var8);
        this.addVertex(vertexConsumer, this.x, this.y + var3, 0.0F, var3, var4, var5, var6, var7, var8);
        this.addVertex(vertexConsumer, this.x + var2, this.y + var3, var2, var3, var4, var5, var6, var7, var8);
        this.addVertex(vertexConsumer, this.x + var2, this.y, var2, 0.0F, var4, var5, var6, var7, var8);
    }

    static final class ColorGridTexture {

        private final Key key;

        private TextureSetup textureSetup;

        private static final Map<Key, ColorGridTexture> CACHE = new ConcurrentHashMap<>();

        private ColorGridTexture(Key key) {
            this.key = key;
        }

        private TextureSetup textureSetup() {
            if (this.textureSetup == null) {
                Identifier identifier = Identifier.parse("daamky:generated/color_grid/" + Integer.toHexString(this.key.hashCode()));
                DynamicTexture dynamicTexture = new DynamicTexture(() -> identifier.toString(), createImage(this.key.columns, this.key.colors));
                MinecraftAccess.mc.getTextureManager().register(identifier, dynamicTexture);
                this.textureSetup = TextureSetup.singleTexture(dynamicTexture.getTextureView(), RenderSystem.getSamplerCache()
                    .getClampToEdge(FilterMode.NEAREST, false));
            }
            return this.textureSetup;
        }

        private static NativeImage createImage(int var0, int[] values) {
            int var2 = Math.max(1, var0);
            int var3 = Math.max(1, values.length / var2);
            NativeImage nativeImage = new NativeImage(Format.RGBA, var2, var3, false);
            for (int index = 0; index < values.length; index++) {
                nativeImage.setPixel(index % var2, index / var2, values[index]);
            }
            return nativeImage;
        }

        private static ColorGridTexture load(int columns, int[] values) {
            return CACHE.computeIfAbsent(new Key(columns, values), ColorGridTexture::new);
        }

        record Key(int columns, int[] colors) {

            Key(int columns, int[] colors) {
                columns = Math.max(1, columns);
                colors = Arrays.copyOf(colors, colors.length);
                this.columns = columns;
                this.colors = colors;
            }

            @Override
            public boolean equals(Object var1) {
                return var1 instanceof Key key && this.columns == key.columns && Arrays.equals(this.colors, key.colors);
            }

            @Override
            public int hashCode() {
                return 31 * this.columns + Arrays.hashCode(this.colors);
            }
        }
    }
}
