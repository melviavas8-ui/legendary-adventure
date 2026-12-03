package klodovka.klaifmvp.render.font;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.NameProtection;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class SdfFont {

    private TextureSetup textureSetup;

    private final int atlasWidth;

    private final float descenderEm;

    private final float lineHeightEm;

    private static final int SHAPE_CACHE_CAPACITY = 1024;

    private final float atlasSize;

    private final Glyph fallbackGlyph;

    private final Identifier textureId;

    private final Int2ObjectMap<Glyph> glyphs;

    private static final Gson GSON = new Gson();

    private final Long2FloatMap kerning;

    private final int atlasHeight;

    private final Map<String, Paragraph> shapeCache = new LinkedHashMap<String, Paragraph>(256, 0.75F, true) {

        {
            Objects.requireNonNull(SdfFont.this);
        }

        @Override
        protected boolean removeEldestEntry(Entry<String, Paragraph> entry) {
            return this.size() > 1024;
        }
    };

    private static final Map<Identifier, SdfFont> CACHE = new ConcurrentHashMap<>();

    private final float distanceRange;

    private final float ascenderEm;

    private Line shapeLine(String text) {
        int var2 = text.length();
        Glyph[] glyphs = new Glyph[var2];
        float[] values = new float[var2];
        int[] values2 = new int[var2];
        int[] values3 = new int[var2];
        int index = 0;
        float widthEm = 0.0F;
        boolean missingGlyphs = false;
        int var10 = -1;
        int var11 = 0;
        while (var11 < text.length()) {
            int var12 = text.codePointAt(var11);
            int var13 = Character.charCount(var12);
            Glyph glyph = (Glyph) this.glyphs.get(var12);
            if (glyph == null) {
                missingGlyphs = true;
                glyph = this.fallbackGlyph;
            }
            if (glyph != null) {
                if (var10 != -1) {
                    widthEm += this.kerning(var10, var12);
                }
                glyphs[index] = glyph;
                values[index] = widthEm;
                values2[index] = var11;
                values3[index] = var12;
                widthEm += glyph.advanceEm();
                index++;
                var10 = var12;
            }
            var11 += var13;
        }
        return new Line(text, glyphs, values, values2, values3, index, widthEm, missingGlyphs);
    }

    public float textHeight(float var1) {
        return (this.ascenderEm - this.descenderEm) * var1;
    }

    private TextureSetup createTextureSetup() {
        DynamicTexture dynamicTexture = new DynamicTexture(() -> this.textureId.toString(), readAtlasImage(this.textureId));
        MinecraftAccess.mc.getTextureManager().register(this.textureId, dynamicTexture);
        return TextureSetup.singleTexture(dynamicTexture.getTextureView(), RenderSystem.getSamplerCache()
            .getClampToEdge(FilterMode.LINEAR, false));
    }

    public float localPxPerSdfUnit(float var1) {
        return this.distanceRange * var1 / this.atlasSize;
    }

    public static SdfFont load(Identifier identifier) {
        Objects.requireNonNull(identifier, "metadataId");
        return CACHE.computeIfAbsent(identifier, SdfFont::readFont);
    }

    private SdfFont(Identifier identifier, FontFile fontFile) {
        this.textureId = identifier.withPath(var0 -> var0.replace(".json", ".png"));
        this.distanceRange = (float) fontFile.atlas.distanceRange;
        this.atlasWidth = fontFile.atlas.width;
        this.atlasHeight = fontFile.atlas.height;
        this.atlasSize = fontFile.atlas.size;
        this.lineHeightEm = (float) fontFile.metrics.lineHeight;
        this.ascenderEm = (float) fontFile.metrics.ascender;
        this.descenderEm = (float) fontFile.metrics.descender;
        this.glyphs = new Int2ObjectOpenHashMap(fontFile.glyphs.size());
        for (RawGlyph rawGlyph : fontFile.glyphs) {
            this.glyphs.put(rawGlyph.unicode, Glyph.bake(rawGlyph, this.atlasWidth, this.atlasHeight));
        }
        this.fallbackGlyph = (Glyph) this.glyphs.get(63);
        this.kerning = new Long2FloatOpenHashMap();
        this.kerning.defaultReturnValue(0.0F);
        if (fontFile.kerning != null) {
            for (KerningPair kerningPair : fontFile.kerning) {
                this.kerning.put(packKerningKey(kerningPair.unicode1, kerningPair.unicode2), (float) kerningPair.advance);
            }
        }
    }

    public boolean canRender(String var1) {
        return !this.shape(var1).missingGlyphs();
    }

    public float lineHeight(float var1) {
        return this.lineHeightEm * var1;
    }

    public int atlasWidth() {
        return this.atlasWidth;
    }

    public int atlasHeight() {
        return this.atlasHeight;
    }

    public float measureWidth(String var1, float var2) {
        return this.measureWidth(var1, var2, 0.0F);
    }

    public float ascender(float var1) {
        return this.ascenderEm * var1;
    }

    public float centeredTextY(float var1, float var2) {
        return var1 - this.textHeight(var2) * 0.5F;
    }

    public float measureWidth(String var1, float var2, float var3) {
        return this.shape(var1).maxWidth(var2, var3);
    }

    public Paragraph shape(String var1) {
        Objects.requireNonNull(var1, "text");
        String var4 = NameProtection.protect(var1);
        Paragraph paragraph = this.shapeCache.get(var4);
        if (paragraph != null) {
            return paragraph;
        } else {
            Paragraph paragraph2 = this.shapeUncached(var4);
            this.shapeCache.put(var4, paragraph2);
            return paragraph2;
        }
    }

    public float kerning(int var1, int var2) {
        return this.kerning.get(packKerningKey(var1, var2));
    }

    public TextureSetup textureSetup() {
        if (this.textureSetup == null) {
            this.textureSetup = this.createTextureSetup();
        }
        return this.textureSetup;
    }

    public float distanceRange() {
        return this.distanceRange;
    }

    private static long packKerningKey(int var0, int var1) {
        return (long) var0 << 32 | var1 & 4294967295L;
    }

    private static SdfFont readFont(Identifier identifier) {
        try {
            SdfFont sdfFont;
            try (BufferedReader bufferedReader = MinecraftAccess.mc.getResourceManager().openAsReader(identifier)) {
                FontFile fontFile = (FontFile) GSON.fromJson(bufferedReader, FontFile.class);
                if (fontFile == null || 
                    fontFile.atlas == null || 
                    fontFile.metrics == null || 
                    fontFile.glyphs == null || 
                    fontFile.atlas.width <= 0 || 
                    fontFile.atlas.height <= 0 || 
                    fontFile.atlas.size <= 0 || 
                    fontFile.metrics.lineHeight <= 0.0) {
                    throw new IllegalStateException("Invalid MSDF font metadata: " + identifier);
                }
                sdfFont = new SdfFont(identifier, fontFile);
            }
            return sdfFont;
        } catch (IOException failure) {
            throw new IllegalStateException("Failed to read MSDF font metadata: " + identifier, failure);
        }
    }

    public Glyph glyph(int var1) {
        Glyph glyph = (Glyph) this.glyphs.get(var1);
        return glyph != null ? glyph : this.fallbackGlyph;
    }

    private Paragraph shapeUncached(String var1) {
        ArrayList<Line> lines = new ArrayList(1);
        boolean missingGlyphs = false;
        int var4 = 0;
        for (int index = 0; index <= var1.length(); index++) {
            if (index == var1.length() || var1.charAt(index) == '\n') {
                Line line = this.shapeLine(var1.substring(var4, index).replace("\r", ""));
                missingGlyphs |= line.missingGlyphs;
                lines.add(line);
                var4 = index + 1;
            }
        }
        return new Paragraph(List.copyOf(lines), missingGlyphs);
    }

    private static NativeImage readAtlasImage(Identifier identifier) {
        try {
            NativeImage nativeImage;
            try (InputStream inputStream = MinecraftAccess.mc.getResourceManager().open(identifier)) {
                nativeImage = NativeImage.read(inputStream);
            }
            return nativeImage;
        } catch (IOException failure) {
            throw new IllegalStateException("Failed to read MSDF atlas image: " + identifier, failure);
        }
    }

    public String ellipsize(String var1, float var2, float var3, float var4) {
        Paragraph paragraph = this.shape(var1);
        if (paragraph.maxWidth(var2, var3) <= var4) {
            return var1;
        } else {
            Line line = paragraph.lines().get(0);
            float var7 = var4 - this.shape("...").maxWidth(var2, var3);
            int var8 = 0;
            int var9 = line.glyphCount();
            while (var8 < var9) {
                int var10 = var8 + var9 + 1 >>> 1;
                if (line.prefixWidth(var10, var2, var3) > var7) {
                    var9 = var10 - 1;
                } else {
                    var8 = var10;
                }
            }
            int var11 = var8;
            while (var11 > 0 && Character.isWhitespace(line.codePointAt(var11 - 1))) {
                var11--;
            }
            return line.charPrefix(var11) + "...";
        }
    }

    public float atlasSize() {
        return this.atlasSize;
    }

    static final class Atlas {

        @SerializedName("distanceRange")
        private double distanceRange;

        private int size;

        private int width;

        private int height;

        private Atlas() {
        }
    }

    public record Bounds(float left, float bottom, float right, float top) {
    }

    static final class FontFile {

        private List<RawGlyph> glyphs;

        private List<KerningPair> kerning;

        private Atlas atlas;

        private Metrics metrics;

        private FontFile() {
        }
    }

    public static final class Glyph {

        private final float u1;

        private final Bounds planeBounds;

        private final float v1;

        private final float v0;

        private final float advanceEm;

        private final float u0;

        public float u0() {
            return this.u0;
        }

        public float advance() {
            return this.advanceEm;
        }

        public float v1() {
            return this.v1;
        }

        public float advanceEm() {
            return this.advanceEm;
        }

        private Glyph(float advanceEm, Bounds planeBounds, float u0, float v0, float u1, float v1) {
            this.advanceEm = advanceEm;
            this.planeBounds = planeBounds;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }

        private static Glyph bake(RawGlyph rawGlyph, int var1, int var2) {
            Bounds bounds = rawGlyph.planeBounds != null && 
                rawGlyph.atlasBounds != null ? new Bounds((float) rawGlyph.planeBounds.left, (float) rawGlyph.planeBounds.bottom, (float) rawGlyph.planeBounds.right, (float) rawGlyph.planeBounds.top) : null;
            float u0 = 0.0F;
            float v0 = 0.0F;
            float u1 = 0.0F;
            float v1 = 0.0F;
            if (bounds != null) {
                u0 = (float) (rawGlyph.atlasBounds.left / var1);
                v0 = (float) (1.0 - rawGlyph.atlasBounds.top / var2);
                u1 = (float) (rawGlyph.atlasBounds.right / var1);
                v1 = (float) (1.0 - rawGlyph.atlasBounds.bottom / var2);
            }
            return new Glyph((float) rawGlyph.advance, bounds, u0, v0, u1, v1);
        }

        public Bounds planeBounds() {
            return this.planeBounds;
        }

        public float v0() {
            return this.v0;
        }

        public float u1() {
            return this.u1;
        }
    }

    static final class KerningPair {

        @SerializedName("unicode1")
        private int unicode1;

        @SerializedName("unicode2")
        private int unicode2;

        private double advance;

        private KerningPair() {
        }
    }

    public static final class Line {

        private final String text;

        private final boolean missingGlyphs;

        private final float[] penEm;

        private final int[] codePoints;

        private final int[] charIndex;

        private final float widthEm;

        private final Glyph[] glyphs;

        private final int glyphCount;

        private Line(
            String text, 
            Glyph[] glyphs, 
            float[] penEm, 
            int[] charIndex, 
            int[] codePoints, 
            int glyphCount, 
            float widthEm, 
            boolean missingGlyphs) {
            this.text = text;
            this.glyphs = glyphs;
            this.penEm = penEm;
            this.charIndex = charIndex;
            this.codePoints = codePoints;
            this.glyphCount = glyphCount;
            this.widthEm = widthEm;
            this.missingGlyphs = missingGlyphs;
        }

        public int glyphCount() {
            return this.glyphCount;
        }

        public float width(float var1, float var2) {
            return this.widthEm * var1 + var2 * Math.max(0, this.glyphCount - 1);
        }

        public Glyph glyphAt(int index) {
            return this.glyphs[index];
        }

        public String text() {
            return this.text;
        }

        public float penX(int index, float var2, float var3) {
            return this.penEm[index] * var2 + var3 * index;
        }

        private String charPrefix(int var1) {
            if (var1 <= 0) {
                return "";
            } else {
                int index = var1 - 1;
                int var3 = this.charIndex[index] + Character.charCount(this.codePoints[index]);
                return this.text.substring(0, var3);
            }
        }

        private float prefixWidth(int var1, float var2, float var3) {
            if (var1 <= 0) {
                return 0.0F;
            } else {
                int index = var1 - 1;
                float var5 = this.penEm[index] + this.glyphs[index].advanceEm();
                return var5 * var2 + var3 * index;
            }
        }

        private int codePointAt(int index) {
            return this.codePoints[index];
        }
    }

    static final class Metrics {

        private double descender;

        private double lineHeight;

        private double ascender;

        private Metrics() {
        }
    }

    public record Paragraph(List<Line> lines, boolean missingGlyphs) {

        public float maxWidth(float var1, float var2) {
            float var3 = 0.0F;
            for (int index = 0; index < this.lines.size(); index++) {
                var3 = Math.max(var3, this.lines.get(index).width(var1, var2));
            }
            return var3;
        }
    }

    static final class RawBounds {

        private double top;

        private double left;

        private double right;

        private double bottom;

        private RawBounds() {
        }
    }

    static final class RawGlyph {

        private double advance;

        private RawBounds planeBounds;

        private int unicode;

        private RawBounds atlasBounds;

        private RawGlyph() {
        }
    }
}
