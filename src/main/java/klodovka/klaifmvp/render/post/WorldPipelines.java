package klodovka.klaifmvp.render.post;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class WorldPipelines {

    private static final BindGroupLayout KAWASE_DOWN_LAYOUT = BindGroupLayout.builder()
        .withUniform("CurrentInput", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("KawaseDownUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout KAWASE_UP_LAYOUT = BindGroupLayout.builder()
        .withUniform("CurrentInput", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("KawaseUpUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_MASK_LAYOUT = BindGroupLayout.builder()
        .withUniform("BeforeTexture", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AfterTexture", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("BeforeDepth", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AfterDepth", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandMaskUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout SHADER_HANDS_LAYOUT = BindGroupLayout.builder()
        .withUniform("BlurredSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandCompositeUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_FILL_LAYOUT = BindGroupLayout.builder()
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandFillUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_GLASS_LAYOUT = BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandGlassUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_OUTLINE_LAYOUT = BindGroupLayout.builder()
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandOutlineUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_HALO_LAYOUT = BindGroupLayout.builder()
        .withUniform("BlurredSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandHaloUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_TRAIL_LAYOUT = BindGroupLayout.builder()
        .withUniform("PrevSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("InjectSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandTrailUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout MOTION_BLUR_LAYOUT = BindGroupLayout.builder()
        .withUniform("CurrentSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MotionBlurUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_BLUR_LAYOUT = BindGroupLayout.builder()
        .withUniform("CurrentInput", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandBlurUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout BLOCK_OUTLINE_LAYOUT = BindGroupLayout.builder()
        .withUniform("BlockOutlineTransform", UniformType.UNIFORM_BUFFER)
        .withUniform("BlockOutlineStyle", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout WORLD_SKY_CLOUDS_LAYOUT = BindGroupLayout.builder()
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("WorldSkyUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout WORLD_SKY_LAYOUT = BindGroupLayout.builder()
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("CloudSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("WorldSkyUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout HAND_MASK_SMOOTH_LAYOUT = BindGroupLayout.builder()
        .withUniform("RawMask", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HandMaskUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout SATURATION_LAYOUT = BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("SaturationUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout CHAMS_MASK_STYLE_LAYOUT = BindGroupLayout.builder()
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("ChamsStyle", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout CHAMS_GLASS_LAYOUT = BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("ChamsStyle", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout CHAMS_BLURRED_LAYOUT = BindGroupLayout.builder()
        .withUniform("BlurredSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("MaskSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("ChamsStyle", UniformType.UNIFORM_BUFFER)
        .build();

    private static final BindGroupLayout POPCHAMS_COMPOSITE_LAYOUT = BindGroupLayout.builder()
        .withUniform("BlurredSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("PopChamsComposite", UniformType.UNIFORM_BUFFER)
        .build();

    public static final RenderPipeline ESP_KAWASE_DOWN = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/blurs/kawase_down"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/blurs/esp_kawase_down"))
        .withBindGroupLayout(KAWASE_DOWN_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline ESP_KAWASE_UP = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/blurs/kawase_up"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/blurs/esp_kawase_up"))
        .withBindGroupLayout(WorldPipelines.KAWASE_UP_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final GpuFormat MASK_RAW_FORMAT = GpuFormat.RGBA16_FLOAT;

    public static final RenderPipeline HAND_MASK = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_mask"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_mask"))
        .withBindGroupLayout(HAND_MASK_LAYOUT)
        .withColorTargetState(new ColorTargetState(Optional.empty(), WorldPipelines.MASK_RAW_FORMAT, 15))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_MASK_SMOOTH = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_mask_smooth"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_mask_smooth"))
        .withBindGroupLayout(HAND_MASK_SMOOTH_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline SHADER_HANDS = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/shader_hands"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/shader_hands"))
        .withBindGroupLayout(WorldPipelines.SHADER_HANDS_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_FILL = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_fill"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_fill"))
        .withBindGroupLayout(HAND_FILL_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_PLASMA = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_plasma"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_plasma"))
        .withBindGroupLayout(HAND_FILL_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_AURORA = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_aurora"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_aurora"))
        .withBindGroupLayout(WorldPipelines.HAND_FILL_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_GLASS = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_glass"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_glass"))
        .withBindGroupLayout(WorldPipelines.HAND_GLASS_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_OUTLINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_outline"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_outline"))
        .withBindGroupLayout(WorldPipelines.HAND_OUTLINE_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_HALO = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_halo"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_halo"))
        .withBindGroupLayout(HAND_HALO_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_BLUR_DOWN = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_blur_down"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_blur_down"))
        .withBindGroupLayout(HAND_BLUR_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_BLUR_UP = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_blur_up"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_blur_up"))
        .withBindGroupLayout(WorldPipelines.HAND_BLUR_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline HAND_TRAIL = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/hand_trail"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/hand_trail"))
        .withBindGroupLayout(WorldPipelines.HAND_TRAIL_LAYOUT)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline MOTION_BLUR = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/post/motion_blur"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/motion_blur"))
        .withBindGroupLayout(WorldPipelines.MOTION_BLUR_LAYOUT)
        .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), 7))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline BLOCK_OUTLINE_MERCURY = blockOutlinePipeline("mercury", "mercury", CompareOp.GREATER_THAN_OR_EQUAL);

    public static final RenderPipeline BLOCK_OUTLINE_EMBER = blockOutlinePipeline("ember", "ember", CompareOp.GREATER_THAN_OR_EQUAL);

    public static final RenderPipeline BLOCK_OUTLINE_CRYSTAL = blockOutlinePipeline("crystal", "crystal", CompareOp.GREATER_THAN_OR_EQUAL);

    public static final GpuFormat SKY_CLOUDS_FORMAT = GpuFormat.RGBA16_FLOAT;

    public static final RenderPipeline WORLD_SKY_CLOUDS_DEEP_SPACE = skyCloudsPipeline("sky_clouds_deep_space", "daamky:world/sky/clouds_deep_space");

    public static final RenderPipeline WORLD_SKY_CLOUDS_NEBULA = skyCloudsPipeline("sky_clouds_nebula", "daamky:world/sky/clouds_nebula");

    public static final RenderPipeline WORLD_SKY_CLOUDS_PLASMA = skyCloudsPipeline("sky_clouds_plasma", "daamky:world/sky/clouds_plasma");

    public static final RenderPipeline WORLD_SKY_DEEP_SPACE = worldPostPipeline("sky_deep_space", "daamky:world/sky/deep_space", WorldPipelines.WORLD_SKY_LAYOUT);

    public static final RenderPipeline WORLD_SKY_NEBULA = worldPostPipeline("sky_nebula", "daamky:world/sky/nebula", WorldPipelines.WORLD_SKY_LAYOUT);

    public static final RenderPipeline WORLD_SKY_PLASMA = worldPostPipeline("sky_plasma", "daamky:world/sky/plasma", WORLD_SKY_LAYOUT);

    public static final RenderPipeline WORLD_SATURATION = worldPostPipeline("saturation", "daamky:post/world_saturation", SATURATION_LAYOUT);

    public static final RenderPipeline CHAMS_SOLID = chamsPipeline("solid", "daamky:post/chams_solid", CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_PLASMA = chamsPipeline("plasma", "daamky:post/chams_plasma", CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_NEBULA = chamsPipeline("nebula", "daamky:post/chams_nebula", CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_HOLOGRAM = chamsPipeline("hologram", "daamky:post/chams_hologram", CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_MAGMA = chamsPipeline("magma", "daamky:post/chams_magma", WorldPipelines.CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_GLASS = chamsPipeline("glass", "daamky:post/chams_glass", CHAMS_GLASS_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_OUTLINE = chamsPipeline("outline", "daamky:post/chams_outline", WorldPipelines.CHAMS_MASK_STYLE_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_INTERNAL = chamsPipeline("internal", "daamky:post/chams_internal", CHAMS_BLURRED_LAYOUT, BlendFunction.LIGHTNING);

    public static final RenderPipeline CHAMS_GLOW = chamsPipeline("glow", "daamky:post/chams_glow", WorldPipelines.CHAMS_BLURRED_LAYOUT, BlendFunction.TRANSLUCENT);

    public static final RenderPipeline CHAMS_GLOW_ADDITIVE = chamsPipeline("glow_additive", "daamky:post/chams_glow", WorldPipelines.CHAMS_BLURRED_LAYOUT, BlendFunction.LIGHTNING);

    public static final RenderPipeline POPCHAMS_ADDITIVE = popChamsModelPipeline("additive_no_depth", BlendFunction.LIGHTNING, false, false);

    public static final RenderPipeline POPCHAMS_ADDITIVE_SOLID = popChamsModelPipeline("additive_solid_no_depth", BlendFunction.LIGHTNING, true, false);

    public static final RenderPipeline POPCHAMS_TRANSLUCENT = popChamsModelPipeline("translucent_no_depth", BlendFunction.TRANSLUCENT, false, false);

    public static final RenderPipeline POPCHAMS_TRANSLUCENT_SOLID = popChamsModelPipeline("translucent_solid_no_depth", BlendFunction.TRANSLUCENT, true, false);

    public static final RenderPipeline POPCHAMS_MASK = popChamsModelPipeline("mask", null, false, true);

    public static final RenderPipeline POPCHAMS_MASK_SOLID = popChamsModelPipeline("mask_solid", null, true, false);

    public static final RenderPipeline POPCHAMS_COMPOSITE = chamsPipeline("popchams_composite", "daamky:post/popchams_composite", WorldPipelines.POPCHAMS_COMPOSITE_LAYOUT, BlendFunction.LIGHTNING);

    public static final GpuFormat EFFECT_FORMAT = GpuFormat.RGBA8_UNORM;

    private static RenderPipeline blockOutlinePipeline(String var0, String var1, CompareOp compareOp) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/block_outline/" + var0))
            .withVertexShader(Identifier.parse("daamky:world/block_outline"))
            .withFragmentShader(Identifier.parse("daamky:world/block_outline/" + var1))
            .withBindGroupLayout(BLOCK_OUTLINE_LAYOUT)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(compareOp, false))
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    private static RenderPipeline chamsPipeline(String var0, String var1, BindGroupLayout bindGroupLayout, BlendFunction blendFunction) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/chams/" + var0))
            .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
            .withFragmentShader(Identifier.parse(var1))
            .withBindGroupLayout(bindGroupLayout)
            .withColorTargetState(new ColorTargetState(Optional.of(blendFunction), ColorTargetState.DEFAULT.format(), 7))
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    private static RenderPipeline popChamsModelPipeline(String var0, BlendFunction blendFunction, boolean var2, boolean var3) {
        Builder builder = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
            .withLocation(Identifier.parse("daamky:pipeline/world/popchams_" + var0))
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withColorTargetState(blendFunction == null ? ColorTargetState.DEFAULT : new ColorTargetState(Optional.of(blendFunction), ColorTargetState.DEFAULT.format(), 7))
            .withDepthStencilState(Optional.empty())
            .withCull(false);
        if (var2) {
            builder.withFragmentShader(Identifier.parse("daamky:core/popchams_solid"));
        }
        if (var3) {
            builder.withShaderDefine("ALPHA_CUTOUT", 0.1F);
        }
        return builder.build();
    }

    private static RenderPipeline worldPostPipeline(String var0, String var1, BindGroupLayout bindGroupLayout) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/" + var0))
            .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
            .withFragmentShader(Identifier.parse(var1))
            .withBindGroupLayout(bindGroupLayout)
            .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), 7))
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    private static RenderPipeline skyCloudsPipeline(String var0, String var1) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/" + var0))
            .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
            .withFragmentShader(Identifier.parse(var1))
            .withBindGroupLayout(WORLD_SKY_CLOUDS_LAYOUT)
            .withColorTargetState(new ColorTargetState(Optional.empty(), SKY_CLOUDS_FORMAT, 15))
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    private WorldPipelines() {
    }
}
