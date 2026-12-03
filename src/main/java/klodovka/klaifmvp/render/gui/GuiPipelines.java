package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.UniformType;
import java.util.Optional;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GuiPipelines {

    public static final RenderPipeline RECT = builder("rect", "rect", false).build();

    public static final RenderPipeline CROSS = builder("cross", "rect", false)
        .withFragmentShader(Identifier.parse("daamky:core/cross"))
        .build();

    public static final RenderPipeline TEXT = builder("text", "text", true).build();

    public static final RenderPipeline TEXTURE = builder("texture", "texture", true).build();

    public static final RenderPipeline GLASS_SHADOW = builder("glass_shadow", "rect", false).build();

    public static final RenderPipeline BLUR_RECT = builder("blur_rect", "blur_rect", true).build();

    public static final RenderPipeline COLOR_GRID = builder("color_grid", "color_grid", true).build();

    public static final RenderPipeline ROUNDED_PROGRESS = builder("rounded_progress", "rounded_progress", false).build();

    public static final RenderPipeline MENU_BACKGROUND = builder("menu_background", "menu_background", false).build();

    public static final RenderPipeline COLOR_PICKER = builder("color_picker", "menu_background", false)
        .withFragmentShader(Identifier.parse("daamky:core/color_picker"))
        .build();

    private static final BindGroupLayout GUI_BLUR_LAYOUT = BindGroupLayout.builder()
        .withUniform("CurrentInput", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("GuiKawaseUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    public static final RenderPipeline GUI_BLUR_DOWN = blurBuilder("gui_blur_down", "gui_kawase_down").build();

    public static final RenderPipeline GUI_BLUR_UP = blurBuilder("gui_blur_up", "gui_kawase_up").build();

    private static final RenderPipeline[] ITEM_DOWNSCALE = new RenderPipeline[] { itemDownscalePipeline(1), itemDownscalePipeline(2), itemDownscalePipeline(3), itemDownscalePipeline(4), itemDownscalePipeline(5), itemDownscalePipeline(6), itemDownscalePipeline(7), itemDownscalePipeline(8) };

    public static RenderPipeline itemDownscale(int var0) {
        return ITEM_DOWNSCALE[Math.clamp((long) var0, 1, ITEM_DOWNSCALE.length) - 1];
    }

    private static Builder builder(String var0, String var1, boolean var2) {
        Builder builder = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.parse("daamky:gui/" + var0))
            .withVertexShader(Identifier.parse("daamky:core/" + var1))
            .withFragmentShader(Identifier.parse("daamky:core/" + var1))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withVertexBinding(0, GuiVertexFormats.UI)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false);
        if (var2) {
            builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
        }
        return builder;
    }

    private static RenderPipeline itemDownscalePipeline(int var0) {
        return RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.parse("daamky:gui/item_downscale_" + var0))
            .withVertexShader(Identifier.parse("daamky:core/item_downscale"))
            .withFragmentShader(Identifier.parse("daamky:core/item_downscale"))
            .withShaderDefine("TEXEL_SIZE", var0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            .build();
    }

    private static Builder blurBuilder(String var0, String var1) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:gui/" + var0))
            .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
            .withFragmentShader(Identifier.parse("daamky:post/blurs/" + var1))
            .withBindGroupLayout(GUI_BLUR_LAYOUT)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false);
    }

    public static RenderPipeline[] itemDownscaleVariants() {
        return (RenderPipeline[]) ITEM_DOWNSCALE.clone();
    }

    private GuiPipelines() {
    }
}
