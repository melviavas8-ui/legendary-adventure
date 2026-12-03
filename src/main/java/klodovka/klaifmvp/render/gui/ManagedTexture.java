package klodovka.klaifmvp.render.gui;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.view.FloatSize;
import com.github.weisj.jsvg.view.ViewBox;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ManagedTexture {

    private static final int MAX_VARIANTS = 8;

    private static final Logger LOGGER = LoggerFactory.getLogger(ManagedTexture.class);

    private final boolean svg;

    private static final int SUPERSAMPLE = 2;

    private static final int MAX_TEXTURE_SIZE = 2048;

    private volatile SVGDocument document;

    private static final Map<Identifier, ManagedTexture> CACHE = new ConcurrentHashMap<>();

    private final Identifier textureId;

    private TextureSetup staticSetup;

    private final LinkedHashMap<Long, TextureSetup> svgVariants = new LinkedHashMap<Long, TextureSetup>(8, 0.75F, true) {

        {
            Objects.requireNonNull(ManagedTexture.this);
        }

        @Override
        protected boolean removeEldestEntry(Entry<Long, TextureSetup> entry) {
            if (this.size() <= 8) {
                return false;
            } else {
                MinecraftAccess.mc.getTextureManager()
                    .release(ManagedTexture.variantId(ManagedTexture.this.textureId, (Long) entry.getKey()));
                return true;
            }
        }
    };

    private static Identifier variantId(Identifier identifier, long var1) {
        return identifier.withPath(var2 -> var2 + "/" + unpackWidth(var1) + "x" + unpackHeight(var1));
    }

    public static ManagedTexture load(Identifier identifier) {
        return CACHE.computeIfAbsent(identifier, ManagedTexture::new);
    }

    private FloatSize documentSize() {
        return this.document().size();
    }

    public TextureSetup textureSetup(float var1, float var2) {
        if (!this.svg) {
            return this.staticSetup();
        } else {
            long var3 = packSize(quantize(var1), quantize(var2));
            TextureSetup textureSetup = this.svgVariants.get(var3);
            if (textureSetup != null) {
                return textureSetup;
            } else {
                TextureSetup svgSetup = this.createSvgSetup(var3);
                this.svgVariants.put(var3, svgSetup);
                return svgSetup;
            }
        }
    }

    private static int quantize(float var0) {
        return Math.max(1, (int) Math.ceil(var0));
    }

    private TextureSetup createSvgSetup(long var1) {
        int var3 = Math.min(2048, unpackWidth(var1) * 2);
        int var4 = Math.min(2048, unpackHeight(var1) * 2);
        Identifier identifier = variantId(this.textureId, var1);
        DynamicTexture dynamicTexture = new DynamicTexture(identifier::toString, rasterizeSvg(this.textureId, this.document(), var3, var4));
        dynamicTexture.upload();
        MinecraftAccess.mc.getTextureManager().register(identifier, dynamicTexture);
        return TextureSetup.singleTexture(dynamicTexture.getTextureView(), RenderSystem.getSamplerCache()
            .getClampToEdge(FilterMode.LINEAR, false));
    }

    private static long packSize(int var0, int var1) {
        return (long) var0 << 32 | var1 & 4294967295L;
    }

    private ManagedTexture(Identifier textureId) {
        this.textureId = textureId;
        this.svg = textureId.getPath().endsWith(".svg");
    }

    private static int unpackWidth(long var0) {
        return (int) (var0 >>> 32);
    }

    private static NativeImage readPng(Identifier identifier) {
        try {
            NativeImage nativeImage;
            try (InputStream inputStream = MinecraftAccess.mc.getResourceManager().open(identifier)) {
                nativeImage = NativeImage.read(inputStream);
            }
            return nativeImage;
        } catch (Throwable failure) {
            LOGGER.warn("Failed to read GUI texture: {}", identifier, failure);
            NativeImage nativeImage2 = new NativeImage(1, 1, false);
            nativeImage2.setPixel(0, 0, -1);
            return nativeImage2;
        }
    }

    private static SVGDocument loadDocument(Identifier identifier) {
        try {
            SVGDocument sVGDocument;
            try (InputStream inputStream = MinecraftAccess.mc.getResourceManager().open(identifier)) {
                URI uRI = URI.create("resource://" + identifier.getNamespace() + "/" + identifier.getPath());
                SVGDocument sVGDocument2 = new SVGLoader().load(inputStream, uRI, LoaderContext.createDefault());
                if (sVGDocument2 == null) {
                    throw new IOException("Failed to parse SVG document: " + identifier);
                }
                sVGDocument = sVGDocument2;
            }
            return sVGDocument;
        } catch (IOException failure) {
            throw new IllegalStateException("Failed to read GUI texture: " + identifier, failure);
        }
    }

    private static int unpackHeight(long var0) {
        return (int) var0;
    }

    public static void prewarm(Collection<Identifier> identifiers) {
        Thread thread = new Thread(() -> {
            for (Identifier identifier : identifiers) {
                try {
                    ManagedTexture managedTexture = load(identifier);
                    if (managedTexture.svg) {
                        managedTexture.document();
                    }
                } catch (Throwable failure) {
                    LOGGER.warn("Failed to prewarm GUI texture {}", identifier, failure);
                }
            }
        }, "Daamky SVG Prewarm");
        thread.setDaemon(true);
        thread.start();
    }

    public TextureSetup textureSetup() {
        if (!this.svg) {
            return this.staticSetup();
        } else {
            FloatSize floatSize = this.documentSize();
            return this.textureSetup((float) floatSize.getWidth(), (float) floatSize.getHeight());
        }
    }

    private TextureSetup staticSetup() {
        if (this.staticSetup == null) {
            DynamicTexture dynamicTexture = new DynamicTexture(() -> this.textureId.toString(), readPng(this.textureId));
            dynamicTexture.upload();
            MinecraftAccess.mc.getTextureManager().register(this.textureId, dynamicTexture);
            this.staticSetup = TextureSetup.singleTexture(dynamicTexture.getTextureView(), RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.LINEAR, false));
        }
        return this.staticSetup;
    }

    // $VF: Removed empty exception range
    private static NativeImage rasterizeSvg(Identifier identifier, SVGDocument sVGDocument, int var2, int var3) {
        BufferedImage bufferedImage = new BufferedImage(var2, var3, 3);
        Graphics2D graphics = bufferedImage.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            sVGDocument.render(null, graphics, new ViewBox(0.0F, 0.0F, var2, var3));
        } finally {
            graphics.dispose();
        }
        int var6 = identifier.getPath().contains("logo_boot") ? Math.max(1, Math.round(4.0F * var2 / 512.0F)) : 0;
        NativeImage nativeImage = new NativeImage(Format.RGBA, var2, var3, false);
        for (int index = 0; index < var3; index++) {
            for (int index2 = 0; index2 < var2; index2++) {
                if (var6 <= 0 || index2 >= var6 && index2 < var2 - var6 && index >= var6 && index < var3 - var6) {
                    int rGB = bufferedImage.getRGB(index2, index);
                    if ((rGB >> 24 & 0xFF) == 0) {
                        rGB = 16777215;
                    }
                    nativeImage.setPixel(index2, index, rGB);
                } else {
                    nativeImage.setPixel(index2, index, 16777215);
                }
            }
        }
        return nativeImage;
    }

    private SVGDocument document() {
        SVGDocument document = this.document;
        if (document == null) {
            document = loadDocument(this.textureId);
            this.document = document;
        }
        return document;
    }
}
