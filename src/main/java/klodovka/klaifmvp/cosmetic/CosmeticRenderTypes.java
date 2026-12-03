package klodovka.klaifmvp.cosmetic;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class CosmeticRenderTypes {

    public static final RenderPipeline MATERIAL = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("daamky", "pipeline/world/cosmetic_material"))
        .withShaderDefine("EMISSIVE")
        .withShaderDefine("NO_OVERLAY")
        .withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .build();

    private static final Map<Identifier, RenderType> CACHE = new HashMap<>();

    public static RenderType material(Identifier identifier) {
        return CACHE.computeIfAbsent(identifier, identifier2 -> RenderType.create("daamky_cosmetic_material", RenderSetup.builder(MATERIAL)
            .withTexture("Sampler0", identifier2)
            .createRenderSetup()));
    }

    static {
        IrisCosmeticMaterials.register(MATERIAL);
    }

    private CosmeticRenderTypes() {
    }
}
