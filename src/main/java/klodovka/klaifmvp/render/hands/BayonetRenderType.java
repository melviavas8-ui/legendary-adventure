package klodovka.klaifmvp.render.hands;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.lang.reflect.Method;
import klodovka.klaifmvp.render.RenderPipelineRegistry;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

final class BayonetRenderType {

    static final RenderType TYPE = create();

    private static RenderType create() {
        RenderPipeline renderPipeline = RenderPipelineRegistry.register(RenderPipeline.builder(RenderPipelineRegistry.snippet("ENTITY_SNIPPET"))
            .withLocation(id("pipeline/m9_material"))
            .withVertexShader(id("entity/m9"))
            .withFragmentShader(id("entity/m9"))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("NormalMap", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("MaterialMap", UniformType.COMBINED_IMAGE_SAMPLER)
            .build())
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build());
        RenderSetup renderSetup = RenderSetup.builder(renderPipeline)
            .withTexture("Sampler0", id("textures/cosmetics/m9/albedo.png"), () -> RenderSystem.getSamplerCache()
            .getClampToEdge(FilterMode.LINEAR))
            .withTexture("NormalMap", id("textures/cosmetics/m9/normal.png"), () -> RenderSystem.getSamplerCache()
            .getClampToEdge(FilterMode.LINEAR))
            .withTexture("MaterialMap", id("textures/cosmetics/m9/orm.png"), () -> RenderSystem.getSamplerCache()
            .getClampToEdge(FilterMode.LINEAR))
            .useLightmap()
            .createRenderSetup();
        try {
            Method declaredMethod = RenderType.class.getDeclaredMethod("create", String.class, RenderSetup.class);
            declaredMethod.setAccessible(true);
            return (RenderType) declaredMethod.invoke(null, "daamky_m9_material", renderSetup);
        } catch (ReflectiveOperationException failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }

    private BayonetRenderType() {
    }

    private static Identifier id(String var0) {
        return Identifier.fromNamespaceAndPath("daamky", var0);
    }
}
