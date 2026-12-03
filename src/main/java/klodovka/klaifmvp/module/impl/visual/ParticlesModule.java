package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.render.world.AtmosphereRenderer;
import klodovka.klaifmvp.render.world.ParticleSystem;
import klodovka.klaifmvp.render.world.ParticleSystem.Particle;
import klodovka.klaifmvp.render.world.ParticleSystem.Source;
import klodovka.klaifmvp.render.world.ProceduralParticleRenderer;
import klodovka.klaifmvp.render.world.ProceduralParticleRenderer.Shape;
import klodovka.klaifmvp.render.world.ProceduralParticleRenderer.Sprite;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

public final class ParticlesModule extends Module implements MinecraftAccess {

    private static final String MOVEMENT = "Движение";

    private final Set<Integer> seenProjectiles;

    public final NumberSetting trailLength;

    private int tick;

    public final ModeSetting texture;

    public final ModeSetting colorMode;

    public final ColorSetting color;

    private static final String CRITICAL_HIT = "Крит удар";

    public final NumberSetting speed;

    public final BooleanSetting fireFly;

    private final List<Sprite> textureSprites;

    private static final String TOTEM_POP = "Снос тотема";

    private final ParticleSystem system;

    public final NumberSetting lifetime;

    public final NumberSetting amount;

    private final Random random;

    public final NumberSetting glow;

    private static final String PROJECTILES = "Снаряды";

    public final NumberSetting size;

    private final ParticleSystem fireFlySystem;

    public final NumberSetting radius;

    private final Map<Integer, Integer> projectileBursts;

    private final ProceduralParticleRenderer textureRenderer;

    private final AtmosphereRenderer fireFlyRenderer;

    public final NumberSetting groundLight;

    public final BooleanSetting removeGlow;

    private final Map<Integer, Vec3> flyingProjectiles;

    public final MultiSelectSetting sources = this.register(new MultiSelectSetting(
        "Появляться от", 
        List.of(
        "Бездействие", 
        "Крит удар", 
        "Снос тотема", 
        "Снаряды", 
        "Движение"), 
        "Бездействие", 
        "Крит удар", 
        "Снос тотема", 
        "Снаряды", 
        "Движение").configKey("atmosphere.sources"));

    private static final String IDLE = "Бездействие";

    private void emit(Source source, Vec3 vector, Vec3 vector2, int var4) {
        int var5 = this.lifetime.getValue().intValue();
        int var6 = source == Source.MOVEMENT ? Math.clamp((long) (var5 / 3), 12, 40) : var5;
        this.system.emit(source, vector, vector2, var4, this.size.getValue().floatValue(), this.resolvedColor(), var6);
        if (this.fireFly.getValue()) {
            Source source2 = source == Source.MOVEMENT ? Source.AMBIENT : source;
            this.fireFlySystem.emit(
                source2, 
                vector.add(this.nearbyOffset(0.2)), 
                vector2, 
                var4, 
                this.size.getValue()
                .floatValue(), 
                this.resolvedColor(), 
                var6);
        }
    }

    public int resolvedColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }

    private boolean isTrackedProjectile(Entity entity) {
        if (entity == null || entity.isRemoved()) {
            return false;
        } else if (entity instanceof Projectile projectile) {
            return !(projectile instanceof AbstractArrow abstractArrow && 
                (abstractArrow.onGround() || 
                abstractArrow.getDeltaMovement()
                .lengthSqr() < 0.001)) ? projectile.getDeltaMovement()
                .lengthSqr() > 0.002 : false;
        } else {
            return entity instanceof ItemEntity itemEntity ? itemEntity.getDeltaMovement().lengthSqr() > 0.02 : false;
        }
    }

    @Subscribe
    public void onPacket(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && 
            event.getPacket() instanceof ClientboundEntityEventPacket clientboundEntityEventPacket && 
            clientboundEntityEventPacket.getEventId() == 35) {
            ClientLevel level = mc.level;
            mc.execute(() -> {
                if (this.isEnabled() && level != null && mc.level == level && mc.player != null && this.sources.isSelected("Снос тотема")) {
                    Entity entity = clientboundEntityEventPacket.getEntity(level);
                    if (entity != null && entity.distanceToSqr(mc.player) < 2304.0) {
                        this.system.totemBurst(
                            entity.position(), 
                            this.amount.getValue()
                            .intValue(), 
                            this.size.getValue()
                            .floatValue(), 
                            this.resolvedColor(), 
                            this.lifetime.getValue()
                            .intValue());
                        if (this.fireFly.getValue()) {
                            this.fireFlySystem.totemBurst(
                                entity.position()
                                .add(this.nearbyOffset(0.25)), 
                                this.amount.getValue()
                                .intValue(), 
                                this.size.getValue()
                                .floatValue(), 
                                this.resolvedColor(), 
                                this.lifetime.getValue()
                                .intValue());
                        }
                    }
                }
            });
        }
    }

    private void updateProjectiles() {
        if (!this.isProjectilesActive()) {
            this.flyingProjectiles.clear();
        } else {
            this.seenProjectiles.clear();
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (this.isTrackedProjectile(entity) && !(entity.distanceToSqr(mc.player) > 4096.0)) {
                    int id = entity.getId();
                    Vec3 vector = entity.position().add(0.0, Math.max(0.06, entity.getBbHeight() * 0.5), 0.0);
                    this.seenProjectiles.add(id);
                    Vec3 vector2 = this.flyingProjectiles.put(id, vector);
                    this.system.pearlTrail(vector2 == null ? vector : vector2, vector, this.size.getValue()
                        .floatValue(), this.resolvedColor());
                    if (this.fireFly.getValue()) {
                        Vec3 vector3 = this.nearbyOffset(0.12);
                        this.fireFlySystem.pearlTrail((vector2 == null ? vector : vector2).add(vector3), vector.add(vector3), this.size.getValue()
                            .floatValue(), this.resolvedColor());
                    }
                }
            }
            this.flyingProjectiles.keySet().retainAll(this.seenProjectiles);
        }
    }

    public void renderWorld(float var1) {
        if (mc.level != null && mc.player != null && (this.system.size() != 0 || this.fireFlySystem.size() != 0)) {
            float var10 = Math.clamp(var1, 0.0F, 1.0F);
            boolean var2 = this.removeGlow.getValue();
            int var3 = !SyncedColor.isCustom(this.colorMode) && AccentColors.isRainbow() ? AccentColors.getAccent() : 0;
            float var4 = var2 ? 0.0F : this.glow.getValue().floatValue();
            if (this.fireFly.getValue() && this.fireFlySystem.size() > 0) {
                this.fireFlyRenderer.render(
                    this.fireFlySystem, 
                    var10, 
                    var4, 
                    true, 
                    this.trailLength.getValue()
                    .intValue(), 
                    var2 ? 0.0F : this.groundLight.getValue()
                    .floatValue(), 
                    var2, 
                    var3);
            }
            Shape shape = Shape.fromDisplayName(this.texture.getValue());
            this.textureSprites.clear();
            for (Particle particle : this.system.particles()) {
                if (particle.source != Source.PORTAL && particle.source != Source.RING && particle.source != Source.FLASH) {
                    float var8 = particle.opacity(var10);
                    if (!(var8 < 0.005F)) {
                        float var9 = particle.age + var10;
                        this.textureSprites.add(new Sprite(
                            particle.previous.lerp(particle.position, var10), 
                            particle.size, 
                            Colors.multiplyAlpha(var3 != 0 ? var3 : particle.color, var8), 
                            shape.resolve(particle.seed), 
                            particle.seed * (float) (Math.PI * 2) + var9 * 0.035F, 
                            Math.clamp(var9 / particle.lifetime, 0.0F, 1.0F), 
                            particle.seed, 
                            particle.seed * 100.0F));
                    }
                }
            }
            this.textureRenderer.render(this.textureSprites, var4, false);
        }
    }

    private void spawnMovementParticle() {
        Vec3 deltaMovement = mc.player.getDeltaMovement();
        Vec3 vector = new Vec3(deltaMovement.x, 0.0, deltaMovement.z);
        if (!(vector.lengthSqr() < 0.001)) {
            Vec3 vector2 = vector.normalize().scale(-0.4);
            Vec3 vector3 = mc.player.position()
                .add(vector2.x + (this.random.nextDouble() - 0.5) * 0.5, 0.1 + this.random.nextDouble() * Math.max(0.1, EntityRenderGeometry.height(mc.player) - 0.1), vector2.z + (this.random.nextDouble() - 0.5) * 0.5);
            if (!ParticleSystem.blocked(mc.level, vector3)) {
                this.emit(Source.MOVEMENT, vector3, Vec3.ZERO, 1);
            }
        }
    }

    private void spawnAmbientParticles(int var1) {
        double var2 = this.radius.getValue();
        Vec3 eyePosition = mc.player.getEyePosition();
        int var5 = this.lifetime.getValue().intValue();
        double var6 = this.random.nextDouble() * Math.PI * 2.0;
        for (int index = 0; index < var1; index++) {
            double var9 = var6 + index * Math.PI * 2.0 / var1;
            Vec3 separatedAmbientPosition = this.findSeparatedAmbientPosition(this.system, eyePosition, var2, var9, var1);
            if (separatedAmbientPosition != null) {
                this.system.emit(
                    Source.AMBIENT, 
                    separatedAmbientPosition, 
                    Vec3.ZERO, 
                    1, 
                    this.size.getValue()
                    .floatValue(), 
                    this.resolvedColor(), 
                    var5);
            }
            if (this.fireFly.getValue()) {
                Vec3 separatedAmbientPosition2 = this.findSeparatedAmbientPosition(this.fireFlySystem, eyePosition, var2, var9, var1);
                if (separatedAmbientPosition2 != null) {
                    this.fireFlySystem.emit(
                        Source.AMBIENT, 
                        separatedAmbientPosition2, 
                        Vec3.ZERO, 
                        1, 
                        this.size.getValue()
                        .floatValue(), 
                        this.resolvedColor(), 
                        var5);
                }
            }
        }
    }

    public void criticalHit(Entity entity) {
        if (this.isEnabled() && mc.player != null && entity != null && this.sources.isSelected("Крит удар")) {
            int var2 = this.amount.getValue().intValue();
            float var3 = this.size.getValue().floatValue();
            int var4 = this.resolvedColor();
            int var5 = this.lifetime.getValue().intValue();
            this.system.criticalBurst(mc.level, entity.position(), entity.getBbHeight(), var2, var3, var4, var5);
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (mc.level != null && mc.player != null) {
            this.tick++;
            this.system.tick(mc.level, mc.player.position(), this.speed.getValue().floatValue());
            if (this.fireFly.getValue()) {
                this.fireFlySystem.tick(mc.level, mc.player.position(), this.speed.getValue().floatValue());
            } else if (this.fireFlySystem.size() > 0) {
                this.fireFlySystem.clear();
            }
            this.projectileBursts.values().removeIf(var1x -> var1x <= this.tick);
            this.updateProjectiles();
            if (this.sources.isSelected("Бездействие") && this.tick % 4 == 0 && this.system.size() < 120) {
                int var2 = Math.clamp((long) (this.amount.getValue().intValue() / 8), 2, 10);
                this.spawnAmbientParticles(var2);
            }
            if (this.sources.isSelected("Движение")) {
                this.spawnMovementParticle();
            }
        } else {
            this.reset();
        }
    }

    private void reset() {
        this.system.clear();
        this.fireFlySystem.clear();
        this.textureSprites.clear();
        this.tick = 0;
        this.projectileBursts.clear();
        this.flyingProjectiles.clear();
        this.seenProjectiles.clear();
    }

    private Vec3 findSeparatedAmbientPosition(ParticleSystem particleSystem, Vec3 vector, double var3, double var5, int var7) {
        double var8 = Math.max(1.25, var3 * 0.12);
        double var10 = var8 * var8;
        for (int index = 0; index < 24; index++) {
            Vec3 vector2 = vector.add(this.randomOffsetInSphere(var3, var5, var7));
            if (!ParticleSystem.blocked(mc.level, vector2)) {
                boolean var14 = false;
                for (Particle particle : particleSystem.particles()) {
                    if (particle.source == Source.AMBIENT && particle.position.distanceToSqr(vector2) < var10) {
                        var14 = true;
                        break;
                    }
                }
                if (!var14) {
                    return vector2;
                }
            }
        }
        return null;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
        this.fireFlyRenderer.release();
        this.textureRenderer.release();
    }

    public ParticlesModule() {
        super("Particles", "Spawns configurable particles from world events", ModuleCategory.VISUAL, -1);
        this.fireFly = this.register(new BooleanSetting("FireFly", true).configKey("atmosphere.firefly"));
        this.texture = this.register(new ModeSetting("Текстура", Shape.RANDOM.displayName(), Shape.displayNames()).configKey("render.particles.texture"));
        this.amount = this.register(new NumberSetting("Количество", 24.0, 4.0, 80.0, 2.0, "").configKey("atmosphere.amount"));
        this.radius = this.register(new NumberSetting(
            "Радиус", 
            10.0, 
            3.0, 
            24.0, 
            1.0, 
            " blocks").configKey("atmosphere.radius")
            .visibleWhen(() -> this.sources.isSelected("Бездействие")));
        this.size = this.register(new NumberSetting("Размер", 0.1, 0.025, 0.3, 0.025, "").configKey("atmosphere.size"));
        this.lifetime = this.register(new NumberSetting("Время жизни", 70.0, 20.0, 180.0, 5.0, " ticks").configKey("atmosphere.lifetime"));
        this.speed = this.register(new NumberSetting("Скорость", 1.0, 0.25, 2.0, 0.05, "").configKey("atmosphere.speed"));
        this.removeGlow = this.register(new BooleanSetting("Удалять свечение", false).configKey("atmosphere.removeGlow"));
        this.glow = this.register(new NumberSetting(
            "Свечение", 
            0.8, 
            0.0, 
            1.0, 
            0.05, 
            "").configKey("atmosphere.glow")
            .visibleWhen(() -> !this.removeGlow.getValue()));
        this.trailLength = this.register(new NumberSetting(
            "Длина шлейфа", 
            14.0, 
            4.0, 
            18.0, 
            1.0, 
            "").configKey("atmosphere.trailLength")
            .visibleWhen(this.fireFly::getValue));
        this.groundLight = this.register(new NumberSetting(
            "Свет на земле", 
            0.65, 
            0.0, 
            1.0, 
            0.05, 
            "").configKey("atmosphere.groundLight")
            .visibleWhen(() -> this.fireFly.getValue() && 
            !this.removeGlow.getValue()));
        this.colorMode = this.register(SyncedColor.setting().configKey("atmosphere.colorMode"));
        this.color = this.register(new ColorSetting("Цвет", -2578689).configKey("atmosphere.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.system = new ParticleSystem(320);
        this.fireFlySystem = new ParticleSystem(320);
        this.fireFlyRenderer = new AtmosphereRenderer();
        this.textureRenderer = new ProceduralParticleRenderer();
        this.textureSprites = new ArrayList<>();
        this.projectileBursts = new HashMap<>();
        this.flyingProjectiles = new HashMap<>();
        this.seenProjectiles = new HashSet<>();
        this.random = new Random();
    }

    public static ParticlesModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(ParticlesModule.class);
    }

    private Vec3 randomOffsetInSphere(double var1, double var3, int var5) {
        double var6 = var3 + (this.random.nextDouble() - 0.5) * Math.PI / var5;
        double var8 = this.random.nextDouble() * 2.0 - 1.0;
        double var10 = var1 * Math.cbrt(this.random.nextDouble());
        double var12 = var10 * Math.sqrt(1.0 - var8 * var8);
        return new Vec3(Math.cos(var6) * var12, var8 * var10, Math.sin(var6) * var12);
    }

    private Vec3 nearbyOffset(double var1) {
        return new Vec3((this.random.nextDouble() - 0.5) * var1 * 2.0, (this.random.nextDouble() - 0.5) * var1 * 2.0, (this.random.nextDouble() - 0.5) * var1 * 2.0);
    }

    @Override
    public void onDisable() {
        this.reset();
        this.fireFlyRenderer.release();
        this.textureRenderer.release();
    }

    private boolean isProjectilesActive() {
        return this.sources.isSelected("Снаряды");
    }

    public void pearlImpact(int var1, Vec3 vector) {
        this.projectileImpact(var1, vector);
    }

    public void projectileImpact(int var1, Vec3 vector) {
        if (this.isEnabled() && mc.player != null && this.isProjectilesActive() && !(mc.player.position().distanceToSqr(vector) > 2304.0)) {
            if (this.projectileBursts.putIfAbsent(var1, this.tick + 80) == null) {
                this.system.pearlBurst(vector, this.amount.getValue().intValue(), this.size.getValue().floatValue(), this.resolvedColor());
                if (this.fireFly.getValue()) {
                    this.fireFlySystem.pearlBurst(vector.add(this.nearbyOffset(0.18)), this.amount.getValue()
                        .intValue(), this.size.getValue()
                        .floatValue(), this.resolvedColor());
                }
            }
        }
    }
}
