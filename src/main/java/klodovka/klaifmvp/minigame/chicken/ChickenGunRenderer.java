package klodovka.klaifmvp.minigame.chicken;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.minigame.chicken.ChickenGunGeometry.Mesh;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Actor;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Frame;
import klodovka.klaifmvp.minigame.chicken.ChickenGunSession.Frames;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class ChickenGunRenderer implements AutoCloseable {

    private final MeshBuffer scratch;

    private TextureTarget target;

    private final Mesh world;

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/chickengun"))
        .withVertexShader(Identifier.parse("daamky:core/daamky_line"))
        .withFragmentShader(Identifier.parse("daamky:core/daamky_line"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final Mesh weapon;

    private double swayX;

    private final ChickenGunGeometry geometry = new ChickenGunGeometry();

    private final Map<String, Actor> seen;

    private GpuBuffer worldUniform;

    private final Map<String, Long> flashes;

    private GpuBuffer actorBuffer;

    private double swayY;

    private GpuBuffer worldBuffer;

    private final Map<String, Integer> shots;

    private double recoil;

    private double cameraZ;

    private double cameraY;

    private List<String> map;

    private double cameraX;

    private double fov;

    private final List<Label> labels;

    private final List<Damage> damage;

    private final Matrix4f viewProjection;

    private final Map<String, Double> gait;

    private GpuBuffer weaponUniform;

    private final Mesh actors;

    private double aimBlend;

    private double walkBlend;

    private GpuBuffer weaponBuffer;

    private double lastPitch;

    private double lastYaw;

    private long lastFrame;

    @Override
    public void close() {
        this.scratch.close();
        if (this.target != null) {
            this.target.deklaifmvpBuffers();
            this.target = null;
        }
        for (GpuBuffer buffer : new GpuBuffer[] { this.worldBuffer, this.actorBuffer, this.weaponBuffer, this.worldUniform, this.weaponUniform }) {
            if (buffer != null) {
                buffer.close();
            }
        }
        this.worldBuffer = this.actorBuffer = this.weaponBuffer = this.worldUniform = this.weaponUniform = null;
        this.map = List.of();
        this.shots.clear();
        this.flashes.clear();
        this.seen.clear();
        this.gait.clear();
        this.damage.clear();
        this.labels.clear();
        this.lastFrame = 0L;
        this.recoil = this.walkBlend = this.swayX = this.swayY = this.aimBlend = 0.0;
        this.cameraY = 0.84;
        this.fov = 75.0;
    }

    public TextureTarget render(
        List<String> list, 
        Frames frames, 
        double lastYaw, 
        double lastPitch, 
        int var7, 
        int var8, 
        long lastFrame, 
        boolean var11, 
        boolean var12) {
        this.labels.clear();
        CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(PIPELINE);
        if (compiledPipelineNullable == null) {
            return null;
        } else {
            if (this.target == null || this.target.width != var7 || this.target.height != var8) {
                if (this.target != null) {
                    this.target.deklaifmvpBuffers();
                }
                this.target = new TextureTarget(
                    "ChickenGun 3D", 
                    Math.max(1, var7), 
                    Math.max(1, var8), 
                    GpuFormat.RGBA8_UNORM, 
                    GpuFormat.D32_FLOAT);
            }
            if (this.worldUniform == null) {
                GpuDevice device = RenderSystem.getDevice();
                this.worldUniform = device.createBuffer(() -> "ChickenGun camera", 136, 64L);
                this.weaponUniform = device.createBuffer(() -> "ChickenGun viewmodel", 136, 64L);
            }
            if (!list.equals(this.map) || this.worldBuffer == null) {
                this.geometry.arena(this.world, list);
                this.worldBuffer = this.upload(this.world, this.worldBuffer);
                this.map = List.copyOf(list);
            }
            Frame frame = frames == null ? null : frames.current();
            Actor actor = frame == null ? null : frame.self();
            double var16 = this.lastFrame == 0L ? 0.0 : Math.clamp((lastFrame - this.lastFrame) / 1.0E9, 0.0, 0.1);
            this.lastFrame = lastFrame;
            this.recoil = this.recoil * Math.exp(-var16 * 23.0);
            this.walkBlend = this.walkBlend + ((var11 ? 1 : 0) - this.walkBlend) * (1.0 - Math.exp(-var16 * 12.0));
            double var18 = Math.atan2(Math.sin(lastYaw - this.lastYaw), Math.cos(lastYaw - this.lastYaw));
            this.swayX = this.swayX + (Math.clamp(-var18 * 0.07, -0.012, 0.012) - this.swayX) * (1.0 - Math.exp(-var16 * 18.0));
            this.swayY = this.swayY + (Math.clamp((lastPitch - this.lastPitch) * 0.07, -0.012, 0.012) - this.swayY) * (1.0 - Math.exp(-var16 * 18.0));
            this.lastYaw = lastYaw;
            this.lastPitch = lastPitch;
            double var20 = frame == null ? 1.0 : Math.clamp((lastFrame - frame.received()) / 5.0E7, 0.0, 1.0);
            double cameraX = 7.5;
            double cameraZ = 2.5;
            if (actor != null) {
                Actor actor2 = frames.previous().self();
                cameraX = position(actor2, actor, var20, true);
                cameraZ = position(actor2, actor, var20, false);
            }
            this.geometry.begin(this.actors);
            if (frame != null) {
                HashSet<String> set = new HashSet();
                for (Actor actor3 : frame.players()) {
                    set.add(actor3.id());
                    Integer var29 = this.shots.put(actor3.id(), actor3.shot());
                    if (var29 != null && var29 != actor3.shot()) {
                        this.flashes.put(actor3.id(), lastFrame + 65000000L);
                        if (actor3.id().equals(frame.you())) {
                            this.recoil = 1.0;
                        }
                    }
                    Actor actor4 = this.seen.put(actor3.id(), actor3);
                    if (actor4 != null && actor4.hp() > actor3.hp() && !actor3.id().equals(frame.you())) {
                        if (this.damage.size() >= 24) {
                            this.damage.removeFirst();
                        }
                        this.damage.add(new Damage(
                            actor3.x(), 
                            actor3.elevation() + 1.25 * actor3.bodyScale(), 
                            actor3.y(), 
                            actor4.hp() - actor3.hp(), 
                            lastFrame));
                    }
                    if (actor3.hp() > 0 && lastFrame < this.flashes.getOrDefault(actor3.id(), 0L)) {
                        this.geometry.tracer(
                            actor3.x(), 
                            actor3.eyeHeight() - 0.08, 
                            actor3.y(), 
                            actor3.traceX(), 
                            actor3.traceY(), 
                            actor3.traceZ());
                    }
                    if (!actor3.id().equals(frame.you()) && actor3.hp() > 0) {
                        Actor actor5 = frames.previous()
                            .players()
                            .stream()
                            .filter(actor6 -> actor6.id()
                            .equals(actor3.id()))
                            .findFirst()
                            .orElse(actor3);
                        double x = position(actor5, actor3, var20, true);
                        double z = position(actor5, actor3, var20, false);
                        double var36 = actor5.elevation() + (actor3.elevation() - actor5.elevation()) * var20;
                        double var38 = actor5.bodyScale() + (actor3.bodyScale() - actor5.bodyScale()) * var20;
                        this.labels.add(new Label(x, var36 + 1.36 * var38, z, actor3.bot() ? "Бот" : actor3.name()));
                        double var40 = actor4 == null ? 0.0 : Math.hypot(actor4.x() - actor3.x(), actor4.y() - actor3.y());
                        if (var40 < 1.0) {
                            this.gait.merge(actor3.id(), var40 * 15.0, Double::sum);
                        }
                        double orDefault = this.gait.getOrDefault(actor3.id(), 0.0);
                        double var44 = actor3.angle() - actor5.angle();
                        var44 = Math.atan2(Math.sin(var44), Math.cos(var44));
                        int[] values = new int[] { -11039332, -5085104, -9334955, -8554074, -3828145 };
                        int var47 = values[Math.floorMod(actor3.id().hashCode(), values.length)];
                        this.geometry.chicken(
                            x, 
                            z, 
                            actor5.angle() + var44 * var20, 
                            var47, 
                            orDefault, 
                            lastFrame < this.flashes.getOrDefault(actor3.id(), 0L), 
                            var36, 
                            var38, 
                            actor3.loadout());
                    }
                }
                this.shots.keySet().retainAll(set);
                this.flashes.keySet().retainAll(set);
                this.seen.keySet().retainAll(set);
                this.gait.keySet().retainAll(set);
            }
            if (this.actors.count > 0) {
                this.actorBuffer = this.upload(this.actors, this.actorBuffer);
            }
            this.aimBlend = this.aimBlend + ((actor != null && actor.aiming() ? 1 : 0) - this.aimBlend) * (1.0 - Math.exp(-var16 * 16.0));
            double var56 = actor != null && actor.aiming() ? 52.0 : (actor != null && actor.sprint() ? 82.0 : 75.0);
            this.fov = this.fov + (var56 - this.fov) * (1.0 - Math.exp(-var16 * 12.0));
            double var57 = 0.84;
            if (actor != null) {
                Actor actor7 = frames.previous().self();
                var57 = actor7 == null ? actor.eyeHeight() : actor7.eyeHeight() + (actor.eyeHeight() - actor7.eyeHeight()) * var20;
            }
            this.cameraY = this.cameraY + (var57 - this.cameraY) * (1.0 - Math.exp(-var16 * 25.0));
            boolean var59 = actor != null && actor.hp() > 0;
            if (var59) {
                float var60 = Math.max(0.0F, actor.reload() - (float) (lastFrame - frame.received()) / 1.0E9F);
                this.geometry.weapon(
                    this.weapon, 
                    lastFrame / 1.0E9, 
                    this.walkBlend, 
                    this.recoil, 
                    var60, 
                    this.swayX, 
                    this.swayY, 
                    actor.loadout(), 
                    this.aimBlend);
                this.weaponBuffer = this.upload(this.weapon, this.weaponBuffer);
            }
            boolean zZeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
            Matrix4f matrix = new Matrix4f().perspective((float) Math.toRadians(this.fov), (float) var7 / var8, 0.04F, 100.0F, zZeroToOne);
            Matrix4f matrix2 = new Matrix4f().lookAt(
                (float) cameraX, 
                (float) this.cameraY, 
                (float) cameraZ, 
                (float) (cameraX + Math.cos(lastYaw) * Math.cos(lastPitch)), 
                (float) (this.cameraY + Math.sin(lastPitch)), 
                (float) (cameraZ + Math.sin(lastYaw) * Math.cos(lastPitch)), 
                0.0F, 
                1.0F, 
                0.0F);
            this.cameraX = cameraX;
            this.cameraZ = cameraZ;
            this.viewProjection.set(matrix).mul(matrix2);
            CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                commandEncoder.writeToBuffer(this.worldUniform.slice(), new Matrix4f(matrix).mul(matrix2).get(memoryStack.malloc(64)));
                commandEncoder.writeToBuffer(this.weaponUniform.slice(), matrix.get(memoryStack.malloc(64)));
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
            try (RenderPass renderPass = commandEncoder.createRenderPass(
                () -> "ChickenGun arena 3D", 
                this.target.getColorTextureView(), 
                Optional.of(new Vector4f(0.43F, 0.69F, 0.85F, 1.0F)), 
                this.target.getDepthTextureView(), 
                OptionalDouble.of(1.0))) {
                renderPass.setPipeline(compiledPipelineNullable);
                renderPass.setUniform("Projection", this.worldUniform);
                renderPass.setVertexBuffer(0, this.worldBuffer.slice());
                renderPass.draw(this.world.count, 1, 0, 0);
                if (this.actors.count > 0) {
                    renderPass.setVertexBuffer(0, this.actorBuffer.slice());
                    renderPass.draw(this.actors.count, 1, 0, 0);
                }
            }
            if (var59) {
                try (RenderPass renderPass2 = commandEncoder.createRenderPass(
                    () -> "ChickenGun rifle 3D", 
                    this.target.getColorTextureView(), 
                    Optional.empty(), 
                    this.target.getDepthTextureView(), 
                    OptionalDouble.of(1.0))) {
                    renderPass2.setPipeline(compiledPipelineNullable);
                    renderPass2.setUniform("Projection", this.weaponUniform);
                    renderPass2.setVertexBuffer(0, this.weaponBuffer.slice());
                    renderPass2.draw(this.weapon.count, 1, 0, 0);
                }
            }
            return this.target;
        }
    }

    public void draw(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        List<String> list, 
        Frames frames, 
        double lastYaw, 
        double lastPitch, 
        int var8, 
        int var9, 
        int var10, 
        int var11, 
        long lastFrame, 
        boolean var14, 
        boolean var15) {
        TextureTarget textureTarget = this.render(list, frames, lastYaw, lastPitch, var10, var11, lastFrame, var14, var15);
        if (textureTarget == null) {
            guiGraphicsExtractor.fill(0, 0, var8, var9, -9523239);
        } else {
            guiGraphicsExtractor.blit(
                textureTarget.getColorTextureView(), 
                RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.LINEAR), 
                0, 
                0, 
                var8, 
                var9, 
                0.0F, 
                1.0F, 
                1.0F, 
                0.0F);
        }
    }

    private static double position(Actor actor, Actor actor2, double var2, boolean var4) {
        double var5 = var4 ? actor2.x() : actor2.y();
        if (actor != null && !(Math.hypot(actor.x() - actor2.x(), actor.y() - actor2.y()) > 2.0)) {
            double var7 = var4 ? actor.x() : actor.y();
            return var7 + (var5 - var7) * var2;
        } else {
            return var5;
        }
    }

    public void drawDamageNumbers(int var1, int var2, long var3) {
        this.damage.removeIf(damage -> var3 - damage.born > 900000000L);
        for (Damage damage2 : this.damage) {
            if (this.visible(damage2.x, damage2.y, damage2.z)) {
                float var7 = (float) (var3 - damage2.born) / 1.0E9F;
                Vector4f vector = this.viewProjection.transform(new Vector4f((float) damage2.x, (float) damage2.y + var7 * 0.48F, (float) damage2.z, 1.0F));
                if (!(vector.w <= 0.04F)) {
                    float var9 = (vector.x / vector.w + 1.0F) * var1 / 2.0F;
                    float y = (1.0F - vector.y / vector.w) * var2 / 2.0F;
                    if (!(var9 < 0.0F) && !(var9 > var1) && !(y < 0.0F) && !(y > var2)) {
                        float size = (18.0F + 5.0F * (float) Math.exp(-var7 * 14.0F)) * ChickenGunHud.scale(var1);
                        String var12 = "-" + damage2.amount;
                        float var13 = Fonts.sfPro(700).measureWidth(var12, size, 0.0F);
                        int var14 = (int) (255.0F * Math.clamp((0.9F - var7) / 0.25F, 0.0F, 1.0F));
                        GuiRenderer.text(var9 - var13 / 2.0F + 1.0F, y + 1.0F, size, var12)
                            .font(Fonts.sfPro(700))
                            .color(var14 << 24 | 1515562)
                            .draw();
                        GuiRenderer.text(var9 - var13 / 2.0F, y, size, var12).font(Fonts.sfPro(700)).color(var14 << 24 | 16769697).draw();
                    }
                }
            }
        }
    }

    public ChickenGunRenderer() {
        this.world = new Mesh();
        this.actors = new Mesh();
        this.weapon = new Mesh();
        this.scratch = new MeshBuffer();
        this.map = List.of();
        this.shots = new HashMap<>();
        this.flashes = new HashMap<>();
        this.seen = new HashMap<>();
        this.gait = new HashMap<>();
        this.damage = new ArrayList<>();
        this.labels = new ArrayList<>();
        this.viewProjection = new Matrix4f();
        this.cameraY = 0.84;
        this.fov = 75.0;
    }

    public void drawLabels(int var1, int var2) {
        float var3 = ChickenGunHud.scale(var1);
        float size = 12.0F * var3;
        SdfFont sdfFont = Fonts.sfPro(600);
        for (Label label : this.labels) {
            if (this.visible(label.x, label.y, label.z)) {
                Vector4f vector = this.viewProjection.transform(new Vector4f((float) label.x, (float) label.y, (float) label.z, 1.0F));
                if (!(vector.w <= 0.04F)) {
                    float var9 = (vector.x / vector.w + 1.0F) * var1 / 2.0F;
                    float var10 = (1.0F - vector.y / vector.w) * var2 / 2.0F;
                    if (!(var9 < 0.0F) && !(var9 > var1) && !(var10 < 0.0F) && !(var10 > var2)) {
                        float var11 = sdfFont.measureWidth(label.text, size, 0.0F);
                        float y = var10 - 20.0F * var3;
                        GuiRenderer.rect(var9 - var11 / 2.0F - 6.0F * var3, y, var11 + 12.0F * var3, 20.0F * var3)
                            .radius(5.0F * var3)
                            .color(-1206640334)
                            .draw();
                        GuiRenderer.text(var9 - var11 / 2.0F, y + 4.0F * var3, size, label.text).font(sdfFont).color(-657153).draw();
                    }
                }
            }
        }
    }

    private boolean visible(double var1, double var3, double var5) {
        double var7 = var1 - this.cameraX;
        double var9 = var5 - this.cameraZ;
        int var11 = Math.max(1, (int) (Math.hypot(var7, var9) * 12.0));
        for (int index = 1; index < var11; index++) {
            int var13 = (int) Math.floor(this.cameraX + var7 * index / var11);
            int var14 = (int) Math.floor(this.cameraZ + var9 * index / var11);
            double var15 = this.cameraY + (var3 - this.cameraY) * index / var11;
            if (var15 <= ChickenGunGeometry.cellHeight(this.map, var13, var14)) {
                return false;
            }
        }
        return true;
    }

    private GpuBuffer upload(Mesh mesh, GpuBuffer buffer) {
        BufferBuilder builder = new BufferBuilder(this.scratch.begin(mesh.count * 16), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int index = 0; index < mesh.count; index++) {
            builder.addVertex(mesh.xyz[index * 3], mesh.xyz[index * 3 + 1], mesh.xyz[index * 3 + 2]).setColor(mesh.colors[index]);
        }
        try (MeshData meshData = builder.buildOrThrow()) {
            int var5 = meshData.vertexBuffer().remaining();
            if (buffer == null || buffer.size() < var5) {
                if (buffer != null) {
                    buffer.close();
                }
                buffer = RenderSystem.getDevice().createBuffer(() -> "ChickenGun mesh", 40, Math.max(16384, var5 + var5 / 2));
            }
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, var5), meshData.vertexBuffer());
        }
        return buffer;
    }

    record Damage(double x, double y, double z, int amount, long born) {
    }

    record Label(double x, double y, double z, String text) {
    }
}
