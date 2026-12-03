package klodovka.klaifmvp.render.chams;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.HashMap;
import java.util.Map;
import klodovka.klaifmvp.render.post.WorldPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class ChamsRenderTypes {

    private static final Map<Key, RenderType> CACHE = new HashMap<>();

    private ChamsRenderTypes() {
    }

    private static RenderType get(Identifier identifier, Kind kind) {
        return CACHE.computeIfAbsent(new Key(identifier, kind), key -> {
            RenderSetup renderSetup = RenderSetup.builder(kind.pipeline).withTexture("Sampler0", identifier).createRenderSetup();
            return RenderType.create("daamky_popchams_" + kind.name().toLowerCase(), renderSetup);
        });
    }

    public static RenderType mask(Identifier identifier, boolean var1) {
        return get(identifier, var1 ? Kind.MASK : Kind.MASK_SOLID);
    }

    public static RenderType model(Identifier identifier, boolean var1, boolean var2) {
        Kind kind;
        if (var2) {
            kind = var1 ? Kind.ADDITIVE : Kind.ADDITIVE_SOLID;
        } else {
            kind = var1 ? Kind.TRANSLUCENT : Kind.TRANSLUCENT_SOLID;
        }
        return get(identifier, kind);
    }

    record Key(Identifier texture, Kind kind) {
    }

    static enum Kind {

        ADDITIVE(WorldPipelines.POPCHAMS_ADDITIVE),
        ADDITIVE_SOLID(WorldPipelines.POPCHAMS_ADDITIVE_SOLID),
        TRANSLUCENT(WorldPipelines.POPCHAMS_TRANSLUCENT),
        TRANSLUCENT_SOLID(WorldPipelines.POPCHAMS_TRANSLUCENT_SOLID),
        MASK(WorldPipelines.POPCHAMS_MASK),
        MASK_SOLID(WorldPipelines.POPCHAMS_MASK_SOLID);

        // $VF: synthetic field
        private final RenderPipeline pipeline;

        private Kind(RenderPipeline pipeline) {
            this.pipeline = pipeline;
        }
    }
}
