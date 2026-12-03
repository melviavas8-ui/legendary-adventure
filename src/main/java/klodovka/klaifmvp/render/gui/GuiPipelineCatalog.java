package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GuiPipelineCatalog {

    public static final RenderPipeline RECT = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/rect"))
        .withVertexShader(Identifier.parse("daamky:core/rect"))
        .withFragmentShader(Identifier.parse("daamky:core/rect"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    public static final RenderPipeline TEXT = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/text"))
        .withVertexShader(Identifier.parse("daamky:core/text"))
        .withFragmentShader(Identifier.parse("daamky:core/text"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    public static final RenderPipeline TEXTURE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/texture"))
        .withVertexShader(Identifier.parse("daamky:core/texture"))
        .withFragmentShader(Identifier.parse("daamky:core/texture"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    public static final RenderPipeline GLASS_SHADOW = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/glass_shadow"))
        .withVertexShader(Identifier.parse("daamky:core/rect"))
        .withFragmentShader(Identifier.parse("daamky:core/rect"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    public static final RenderPipeline BLUR_RECT = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/blur_rect"))
        .withVertexShader(Identifier.parse("daamky:core/blur_rect"))
        .withFragmentShader(Identifier.parse("daamky:core/blur_rect"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    public static final RenderPipeline COLOR_GRID = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.parse("daamky:gui/color_grid"))
        .withVertexShader(Identifier.parse("daamky:core/color_grid"))
        .withFragmentShader(Identifier.parse("daamky:core/color_grid"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(false)
        .build();

    private GuiPipelineCatalog() {
    }
}
