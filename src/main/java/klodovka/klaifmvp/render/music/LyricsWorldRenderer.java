package klodovka.klaifmvp.render.music;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import klodovka.klaifmvp.animation.HermiteAnimation;
import klodovka.klaifmvp.animation.HermiteAnimation.Sample;
import klodovka.klaifmvp.module.impl.visual.LyricsWorldModule;
import klodovka.klaifmvp.music.LyricsPhrases;
import klodovka.klaifmvp.music.LyricsPhrases.Phrase;
import klodovka.klaifmvp.music.LyricsWordPose;
import klodovka.klaifmvp.music.LyricsWordPose.Pose;
import klodovka.klaifmvp.music.SpotifyLyricsClient;
import klodovka.klaifmvp.music.SpotifyLyricsClient.Playback;
import klodovka.klaifmvp.music.TimedLyrics;
import klodovka.klaifmvp.music.TimedLyrics.Word;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.WorldDepthSnapshot;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class LyricsWorldRenderer {

    private Vector3f stageUp;

    private static final VertexFormat MESH = VertexFormat.builder(0)
        .addAttribute("MeshPosition", GpuFormat.RGBA32_FLOAT)
        .addAttribute("MeshNormal", GpuFormat.RGBA32_FLOAT)
        .addAttribute("MeshUv", GpuFormat.RGBA32_FLOAT)
        .build();

    private long dotClock;

    private long lastClock;

    private static final VertexFormat FORMAT = VertexFormat.builder(1)
        .addAttribute("Center", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Right", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Up", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Tint", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Data", GpuFormat.RGBA32_FLOAT)
        .build();

    private int sequence;

    private int dotPhrase;

    private long dotStart;

    private final Map<String, LyricsMesh> textures;

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("WordSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("DissolveUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private Vec3 dotPosition;

    public static final RenderPipeline DEPTH = pipeline(false, false);

    private final List<Fragment> fragments;

    private String track;

    private Vector3f stageRight;

    private final Set<Long> scattered;

    public static final RenderPipeline THROUGH = pipeline(true, false);

    private final List<FloatingWord> words = new ArrayList<>();

    private float smoothDotScale;

    public static final RenderPipeline GLOW = pipeline(false, true);

    private long dotDuration;

    private int lastIndex;

    public static final RenderPipeline GLOW_THROUGH = pipeline(true, true);

    private final WorldDepthSnapshot drawDepth;

    private double stageDistance;

    private Vec3 flightVelocity;

    private Vec3 dotFrom;

    private long previousPosition;

    private Vec3 dotVelocity;

    private float flightHeight;

    private Vec3 stage;

    private TimedLyrics sourceTimeline;

    private GpuBuffer instances;

    private double stageSize;

    private List<Phrase> phrases;

    private long dotWord;

    private GpuSampler linearSampler;

    private Vector3f stageForward;

    private final GpuBuffer[] dissolve;

    private void trimTextures() {
        while (this.textures.size() > 32) {
            String var1 = this.textures.keySet().iterator().next();
            this.textures.remove(var1).close();
        }
    }

    private static RenderPipeline pipeline(boolean var0, boolean var1) {
        Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/lyrics" + (var0 ? "_through" : "") + (var1 ? "_glow" : "")))
            .withVertexShader(Identifier.parse("daamky:core/world_lyrics"))
            .withFragmentShader(Identifier.parse("daamky:core/world_lyrics"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(LAYOUT)
            .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)), ColorTargetState.DEFAULT.format(), 7))
            .withDepthStencilState(new DepthStencilState(var0 ? CompareOp.ALWAYS_PASS : CompareOp.GREATER_THAN_OR_EQUAL, !var1 && 
            !var0))
            .withVertexBinding(0, MESH)
            .withVertexBinding(1, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false);
        if (var1) {
            builder.withShaderDefine("GLOW_PASS");
        }
        return builder.build();
    }

    private GpuSampler linearSampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    public LyricsWorldRenderer() {
        this.textures = new LinkedHashMap<>(32, 0.75F, true);
        this.fragments = new ArrayList<>();
        this.scattered = new HashSet<>();
        this.flightVelocity = Vec3.ZERO;
        this.drawDepth = new WorldDepthSnapshot();
        this.dissolve = new GpuBuffer[7];
        this.phrases = List.of();
        this.dotVelocity = Vec3.ZERO;
        this.dotWord = -1L;
        this.dotPhrase = -1;
        this.track = "";
        this.stageSize = -1.0;
        this.stageDistance = -1.0;
        this.lastIndex = -1;
        this.previousPosition = -1L;
    }

    public void render(LyricsWorldModule lyricsWorldModule, float var2) {
        SpotifyLyricsClient spotifyLyricsClient = lyricsWorldModule.spotify();
        Minecraft client = Minecraft.getInstance();
        if (spotifyLyricsClient != null && client.level != null) {
            Playback playback = spotifyLyricsClient.playback();
            if (playback != null && playback.fresh()) {
                long previousPosition = playback.now() + lyricsWorldModule.offset.getValue().longValue();
                long lastClock = System.nanoTime();
                long var10 = this.previousPosition + (playback.playing() ? (lastClock - this.lastClock) / 1000000L : 0L);
                if (!this.track.equals(playback.key()) || this.previousPosition >= 0L && Math.abs(previousPosition - var10) > 1200L) {
                    this.words.clear();
                    this.fragments.clear();
                    this.scattered.clear();
                    this.lastIndex = -1;
                    this.dotPosition = null;
                    this.dotWord = -1L;
                    this.stage = null;
                    this.track = playback.key();
                }
                this.previousPosition = previousPosition;
                this.lastClock = lastClock;
                if (this.stageSize != lyricsWorldModule.size.getValue() || this.stageDistance != lyricsWorldModule.distance.getValue()) {
                    this.words.clear();
                    this.fragments.clear();
                    this.scattered.clear();
                    this.lastIndex = -1;
                    this.dotPosition = null;
                    this.dotWord = -1L;
                    this.stage = null;
                    this.stageSize = lyricsWorldModule.size.getValue();
                    this.stageDistance = lyricsWorldModule.distance.getValue();
                }
                TimedLyrics sourceTimeline = spotifyLyricsClient.timeline();
                if (this.sourceTimeline != sourceTimeline) {
                    this.sourceTimeline = sourceTimeline;
                    this.phrases = LyricsPhrases.group(sourceTimeline);
                    this.words.clear();
                    this.fragments.clear();
                    this.scattered.clear();
                    this.lastIndex = -1;
                    this.dotPosition = null;
                    this.dotWord = -1L;
                }
                int lastIndex = -1;
                for (int index = 0; index < this.phrases.size(); index++) {
                    Word word = this.phrases.get(index).line();
                    if (previousPosition >= word.start() && previousPosition < word.end()) {
                        lastIndex = index;
                        break;
                    }
                }
                Camera camera = client.gameRenderer.mainCamera();
                Matrix4f matrix = WorldProjection.cameraViewPose(camera);
                if (lastIndex >= 0 && lastIndex != this.lastIndex) {
                    this.lastIndex = lastIndex;
                    Matrix4f matrix2 = new Matrix4f(matrix).invert();
                    this.stageRight = matrix2.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F));
                    this.stageUp = matrix2.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
                    this.stageForward = matrix2.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
                    this.stage = camera.position()
                        .add(this.stageForward.x * lyricsWorldModule.distance.getValue(), this.stageForward.y * lyricsWorldModule.distance.getValue(), this.stageForward.z * lyricsWorldModule.distance.getValue());
                    Vec3 vector = new Vec3(this.stageForward.x, this.stageForward.y, this.stageForward.z);
                    this.words.add(new FloatingWord(
                        this.phrases.get(lastIndex)
                        .line(), 
                        this.phrases.get(lastIndex)
                        .words(), 
                        this.stage, 
                        new Vector3f(this.stageRight), 
                        new Vector3f(this.stageUp), 
                        vector, 
                        this.sequence++));
                    if (this.words.size() > 7) {
                        this.words.removeFirst();
                    }
                }
                long var69 = (long) (lyricsWorldModule.linger.getValue() * 1000.0);
                this.words.removeIf(floatingWord -> previousPosition > floatingWord.word.end() + var69 || 
                    previousPosition < floatingWord.word.start());
                if (!this.words.isEmpty()) {
                    RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                    if (renderTarget != null && renderTarget.getDepthTextureView() != null) {
                        if (this.instances == null) {
                            this.instances = RenderSystem.getDevice().createBuffer(() -> "World lyrics instances", 40, 21120L);
                        }
                        ArrayList<LyricsMesh> lyricsMeshs = new ArrayList();
                        boolean[] values = new boolean[this.words.size()];
                        boolean var21 = false;
                        boolean var22 = false;
                        int var23 = 0;
                        Vec3 dotPosition = null;
                        int dotPhrase = -1;
                        long dotWord = -1L;
                        long var28 = 0L;
                        float smoothDotScale = 0.0F;
                        MemoryStack memoryStack = MemoryStack.stackPush();
                        try {
                            ByteBuffer buffer = memoryStack.malloc(21120);
                            for (int index2 = 0; index2 < this.words.size(); index2++) {
                                FloatingWord floatingWord2 = this.words.get(index2);
                                String var35 = floatingWord2.word.text().toUpperCase(Locale.ROOT);
                                if (var35.length() > 40) {
                                    var35 = var35.substring(0, 40);
                                }
                                LyricsMesh lyricsMesh = this.textures.computeIfAbsent(var35, LyricsMesh::new);
                                lyricsMeshs.add(lyricsMesh);
                                if (this.dissolve[index2] == null) {
                                    this.dissolve[index2] = RenderSystem.getDevice().createBuffer(() -> "Lyric word dissolve", 136, 512L);
                                }
                                ByteBuffer buffer2 = memoryStack.malloc(512);
                                for (int index3 = 0; index3 < 32; index3++) {
                                    if (index3 < floatingWord2.timing.size() && index3 * 2 + 1 < lyricsMesh.wordRanges.length) {
                                        vec(
                                            buffer2, 
                                            lyricsMesh.wordRanges[index3 * 2], 
                                            lyricsMesh.wordRanges[index3 * 2 + 1], 
                                            (float) (floatingWord2.timing.get(index3)
                                            .end() - floatingWord2.word.start()) / 1000.0F, 
                                            1.0F);
                                    } else {
                                        vec(buffer2, 0.0F, 0.0F, 0.0F, 0.0F);
                                    }
                                }
                                buffer2.flip();
                                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.dissolve[index2].slice(), buffer2);
                                float var89 = (float) (previousPosition - floatingWord2.word.start()) / 1000.0F;
                                int var39 = this.words.size() - 1 - index2;
                                float var40 = var39 == 0 ? (previousPosition < floatingWord2.word.end() ? -1.0F : (float) (previousPosition - floatingWord2.word.end()) / 1000.0F) : (float) (previousPosition - this.words.get(index2 + 1).word.start()) / 1000.0F;
                                float var41 = lyricsMesh.aspect;
                                Pose pose = LyricsWordPose.sample(floatingWord2.slot, var89, var40);
                                float var43 = 1.0F - Math.clamp((float) (previousPosition - floatingWord2.word.end()) / (float) Math.max(1L, var69), 0.0F, 1.0F);
                                float var44 = lyricsWorldModule.size.getValue().floatValue();
                                float var45 = var44 * 0.55F * pose.scale();
                                float var46 = var45 * var41;
                                Vec3 vector2 = floatingWord2.origin.add(floatingWord2.forward.scale(lyricsWorldModule.distance.getValue() * pose.depth()))
                                    .add(floatingWord2.right.x * pose.x() * var44 + floatingWord2.up.x * pose.y() * var44, floatingWord2.right.y * pose.x() * var44 + floatingWord2.up.y * pose.y() * var44, floatingWord2.right.z * pose.x() * var44 + floatingWord2.up.z * pose.y() * var44);
                                values[index2] = VisibilityVolumes.visible(vector2, (var46 + var45) * 0.8);
                                Vector4f vector3 = WorldProjection.toViewSpace(vector2, camera.position(), matrix);
                                Vector3f vector4 = new Vector3f(floatingWord2.right).mul((float) Math.cos(pose.yaw()))
                                    .add((float) floatingWord2.forward.x * (float) Math.sin(pose.yaw()), (float) floatingWord2.forward.y * (float) Math.sin(pose.yaw()), (float) floatingWord2.forward.z * (float) Math.sin(pose.yaw()));
                                Vector3f vector5 = new Vector3f(floatingWord2.up);
                                Vector3f vector6 = new Vector3f(vector4);
                                vector4.mul((float) Math.cos(pose.roll())).fma((float) Math.sin(pose.roll()), vector5);
                                vector5.mul((float) Math.cos(pose.roll())).fma(-((float) Math.sin(pose.roll())), vector6);
                                for (int index4 = 0; index4 < floatingWord2.timing.size(); index4++) {
                                    Word word2 = floatingWord2.timing.get(index4);
                                    if (previousPosition >= word2.end() && 
                                        previousPosition - word2.end() < 500L && 
                                        this.scattered.add(word2.start())) {
                                        for (float[] values2 : lyricsMesh.fragments) {
                                            if ((int) values2[0] == index4) {
                                                float var56 = values2[1] * var46;
                                                float var57 = values2[2] * var45;
                                                float var58 = values2[3];
                                                Vec3 vector7 = vector2.add(vector4.x * var56 + vector5.x * var57, vector4.y * var56 + vector5.y * var57, vector4.z * var56 + vector5.z * var57);
                                                Vec3 vector8 = new Vec3((var58 - 0.5) * 0.6, -0.15 - var58 * 0.3, Math.sin(var58 * 45.0F) * 0.25);
                                                if (this.fragments.size() >= 256) {
                                                    this.fragments.removeFirst();
                                                }
                                                this.fragments.add(new Fragment(
                                                    vector7, 
                                                    vector8, 
                                                    word2.end() + (long) (var58 * 380.0F), 
                                                    var45 * (0.035F + var58 * 0.025F), 
                                                    lyricsWorldModule.resolvedColor()));
                                            }
                                        }
                                    }
                                    if (previousPosition >= word2.start() && 
                                        previousPosition < word2.end() && 
                                        index4 < lyricsMesh.wordCenters.length) {
                                        float var101 = lyricsMesh.wordCenters[index4] * var46;
                                        dotPosition = vector2.add(vector4.x * var101 + vector5.x * var45 * 0.52F, vector4.y * var101 + vector5.y * var45 * 0.52F, vector4.z * var101 + vector5.z * var45 * 0.52F);
                                        dotPhrase = floatingWord2.slot;
                                        dotWord = word2.start();
                                        var28 = word2.end();
                                        smoothDotScale = var45 * 0.36F;
                                    }
                                }
                                Vector3f vector9 = matrix.transformDirection(vector4);
                                Vector3f vector10 = matrix.transformDirection(vector5);
                                vec(buffer, vector3.x, vector3.y, vector3.z, 0.0F);
                                vec(buffer, vector9.x, vector9.y, vector9.z, var46);
                                vec(buffer, vector10.x, vector10.y, vector10.z, var45);
                                int var102 = lyricsWorldModule.resolvedColor();
                                vec(
                                    buffer, 
                                    Colors.red(var102) / 255.0F, 
                                    Colors.green(var102) / 255.0F, 
                                    Colors.blue(var102) / 255.0F, 
                                    pose.opacity() * var43 * Colors.alpha(var102) / 255.0F);
                                vec(
                                    buffer, 
                                    lyricsWorldModule.glow.getValue()
                                    .floatValue(), 
                                    var89, 
                                    lyricsMesh.aspect, 
                                    lyricsWorldModule.depth.getValue()
                                    .floatValue() * var45 * 0.25F);
                            }
                            if (dotPosition != null) {
                                if (this.dotPosition == null) {
                                    this.dotPosition = dotPosition;
                                    this.dotFrom = dotPosition;
                                    this.smoothDotScale = smoothDotScale;
                                    this.dotWord = -1L;
                                    this.dotVelocity = Vec3.ZERO;
                                    this.dotClock = previousPosition;
                                }
                                if (this.dotWord != dotWord || this.dotPhrase != dotPhrase) {
                                    boolean var74 = this.dotPhrase != dotPhrase;
                                    this.dotFrom = this.dotPosition;
                                    this.flightVelocity = this.dotVelocity;
                                    this.dotStart = previousPosition;
                                    this.dotDuration = Math.max(var74 ? 380L : 220L, Math.min(var74 ? 700L : 420L, var28 - dotWord));
                                    this.flightHeight = var74 ? 0.75F : 0.23F;
                                    this.dotWord = dotWord;
                                    this.dotPhrase = dotPhrase;
                                }
                                double var75 = Math.max(0.0, (previousPosition - this.dotStart) / 1000.0);
                                double var84 = this.dotDuration / 1000.0;
                                Sample sample = HermiteAnimation.sample(
                                    this.dotFrom.x, 
                                    this.flightVelocity.x, 
                                    dotPosition.x, 
                                    var75, 
                                    var84, 
                                    0.0);
                                Sample sample2 = HermiteAnimation.sample(
                                    this.dotFrom.y, 
                                    this.flightVelocity.y, 
                                    dotPosition.y, 
                                    var75, 
                                    var84, 
                                    this.flightHeight);
                                Sample sample3 = HermiteAnimation.sample(
                                    this.dotFrom.z, 
                                    this.flightVelocity.z, 
                                    dotPosition.z, 
                                    var75, 
                                    var84, 
                                    0.0);
                                this.dotPosition = new Vec3(sample.position(), sample2.position(), sample3.position());
                                this.dotVelocity = new Vec3(sample.velocity(), sample2.velocity(), sample3.velocity());
                                double var94 = Math.clamp((previousPosition - this.dotClock) / 1000.0, 0.0, 0.1);
                                this.dotClock = previousPosition;
                                this.smoothDotScale = this.smoothDotScale + (smoothDotScale - this.smoothDotScale) * (float) (1.0 - Math.exp(-12.0 * var94));
                                smoothDotScale = this.smoothDotScale;
                                Vector4f vector11 = WorldProjection.toViewSpace(this.dotPosition, camera.position(), matrix);
                                vec(buffer, vector11.x, vector11.y, vector11.z, 0.0F);
                                vec(buffer, 1.0F, 0.0F, 0.0F, smoothDotScale);
                                vec(buffer, 0.0F, 1.0F, 0.0F, smoothDotScale);
                                int var98 = lyricsWorldModule.resolvedColor();
                                vec(
                                    buffer, 
                                    Colors.red(var98) / 255.0F, 
                                    Colors.green(var98) / 255.0F, 
                                    Colors.blue(var98) / 255.0F, 
                                    Colors.alpha(var98) / 255.0F);
                                vec(buffer, 1.0F, 0.0F, -1.0F, 0.0F);
                                var21 = true;
                                var22 = VisibilityVolumes.visible(this.dotPosition, smoothDotScale * 1.5);
                            }
                            this.fragments.removeIf(fragment -> previousPosition - fragment.start() > 1300L);
                            for (Fragment fragment2 : this.fragments) {
                                if (previousPosition >= fragment2.start()) {
                                    double var85 = (previousPosition - fragment2.start()) / 1000.0;
                                    Vec3 vector12 = fragment2.position()
                                        .add(fragment2.velocity()
                                        .scale(var85))
                                        .add(0.0, -2.8 * var85 * var85, 0.0);
                                    if (VisibilityVolumes.visible(vector12, fragment2.size() * 1.5)) {
                                        Vector4f vector13 = WorldProjection.toViewSpace(vector12, camera.position(), matrix);
                                        float var93 = fragment2.size();
                                        vec(buffer, vector13.x, vector13.y, vector13.z, 0.0F);
                                        vec(buffer, 1.0F, 0.0F, 0.0F, var93);
                                        vec(buffer, 0.0F, 1.0F, 0.0F, var93);
                                        int var95 = fragment2.color();
                                        float var96 = (float) (Math.clamp(var85 / 0.12, 0.0, 1.0) * (1.0 - Math.clamp((var85 - 0.65) / 0.65, 0.0, 1.0))) * Colors.alpha(var95) / 255.0F;
                                        vec(
                                            buffer, 
                                            Colors.red(var95) / 255.0F, 
                                            Colors.green(var95) / 255.0F, 
                                            Colors.blue(var95) / 255.0F, 
                                            var96);
                                        vec(buffer, 1.0F, 0.0F, -2.0F, 0.0F);
                                        var23++;
                                    }
                                }
                            }
                            buffer.flip();
                            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.instances.slice(), buffer);
                        } catch (Throwable failure) {
                            if (memoryStack != null) {
                                try {
                                    memoryStack.close();
                                } catch (Throwable failure2) {
                                    failure.addSuppressed(failure2);
                                }
                            }
                            throw failure;
                        }
                        if (memoryStack != null) {
                            memoryStack.close();
                        }
                        boolean var71 = false;
                        for (boolean var86 : values) {
                            var71 |= var86;
                        }
                        if (!var71 && !var22 && var23 == 0) {
                            this.trimTextures();
                        } else {
                            this.drawDepth.capture(renderTarget, WorldEffectRegistry.worldDepth(renderTarget).texture());
                            GpuTextureView gpuTextureView = this.drawDepth.viewFor(renderTarget);
                            try (RenderPass renderPass = RenderSystem.getDevice()
                                .createCommandEncoder()
                                .createRenderPass(
                                () -> "World lyrics", 
                                renderTarget.getColorTextureView(), 
                                Optional.empty(), 
                                gpuTextureView, 
                                OptionalDouble.empty())) {
                                renderPass.setPipeline(RenderSystem.getCompiledPipeline(lyricsWorldModule.throughWalls.getValue() ? THROUGH : DEPTH));
                                renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass.setVertexBuffer(1, this.instances.slice());
                                for (int index5 = 0; index5 < this.words.size(); index5++) {
                                    if (values[index5]) {
                                        renderPass.setUniform("DissolveUniforms", this.dissolve[index5]);
                                        renderPass.setUniform("WordSampler", ((LyricsMesh) lyricsMeshs.get(index5)).texture.getTextureView(), this.linearSampler());
                                        renderPass.setVertexBuffer(0, ((LyricsMesh) lyricsMeshs.get(index5)).mesh.slice());
                                        renderPass.draw(((LyricsMesh) lyricsMeshs.get(index5)).vertexCount, 1, 0, index5);
                                    }
                                }
                                if (var21 && var22) {
                                    renderPass.draw(6, 1, 0, this.words.size());
                                }
                                if (var23 > 0) {
                                    renderPass.draw(6, var23, 0, this.words.size() + (var21 ? 1 : 0));
                                }
                            }
                            try (RenderPass renderPass2 = RenderSystem.getDevice()
                                .createCommandEncoder()
                                .createRenderPass(
                                () -> "World lyrics glow", 
                                renderTarget.getColorTextureView(), 
                                Optional.empty(), 
                                gpuTextureView, 
                                OptionalDouble.empty())) {
                                renderPass2.setPipeline(RenderSystem.getCompiledPipeline(lyricsWorldModule.throughWalls.getValue() ? GLOW_THROUGH : GLOW));
                                renderPass2.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass2.setVertexBuffer(1, this.instances.slice());
                                for (int index6 = 0; index6 < this.words.size(); index6++) {
                                    if (values[index6]) {
                                        renderPass2.setUniform("DissolveUniforms", this.dissolve[index6]);
                                        renderPass2.setUniform("WordSampler", ((LyricsMesh) lyricsMeshs.get(index6)).texture.getTextureView(), this.linearSampler());
                                        renderPass2.setVertexBuffer(0, ((LyricsMesh) lyricsMeshs.get(index6)).mesh.slice());
                                        renderPass2.draw(6, 1, 0, index6);
                                    }
                                }
                                if (var21 && var22) {
                                    renderPass2.draw(6, 1, 0, this.words.size());
                                }
                                if (var23 > 0) {
                                    renderPass2.draw(6, var23, 0, this.words.size() + (var21 ? 1 : 0));
                                }
                            }
                            this.trimTextures();
                        }
                    }
                }
            } else {
                this.words.clear();
                this.fragments.clear();
                this.scattered.clear();
                this.lastIndex = -1;
                this.dotPosition = null;
                this.dotWord = -1L;
            }
        }
    }

    private static void vec(ByteBuffer buffer, float var1, float var2, float var3, float var4) {
        buffer.putFloat(var1).putFloat(var2).putFloat(var3).putFloat(var4);
    }

    public void release() {
        this.drawDepth.close();
        this.fragments.clear();
        this.scattered.clear();
        for (int index = 0; index < this.dissolve.length; index++) {
            if (this.dissolve[index] != null) {
                this.dissolve[index].close();
                this.dissolve[index] = null;
            }
        }
        this.words.clear();
        this.textures.values().forEach(LyricsMesh::close);
        this.textures.clear();
        if (this.instances != null) {
            this.instances.close();
            this.instances = null;
        }
        this.lastIndex = -1;
        this.track = "";
        this.previousPosition = -1L;
        this.lastClock = 0L;
        this.stage = null;
        this.sequence = 0;
        this.dotPosition = null;
        this.dotWord = -1L;
        this.sourceTimeline = null;
        this.phrases = List.of();
        this.linearSampler = null;
    }

    record FloatingWord(Word word, List<Word> timing, Vec3 origin, Vector3f right, Vector3f up, Vec3 forward, int slot) {
    }

    record Fragment(Vec3 position, Vec3 velocity, long start, float size, int color) {
    }
}
