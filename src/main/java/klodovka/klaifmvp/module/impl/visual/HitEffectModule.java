package klodovka.klaifmvp.module.impl.visual;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.world.HitEffectParticles;
import klodovka.klaifmvp.render.world.HitEffectParticles.Contact;
import klodovka.klaifmvp.render.world.HitEffectParticles.Style;
import klodovka.klaifmvp.render.world.HitEffectRenderer;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class HitEffectModule extends Module implements MinecraftAccess {

    public final NumberSetting amount;

    private final Random random;

    public final NumberSetting lifetime;

    public final NumberSetting size;

    private final HitEffectParticles system;

    private final HitEffectRenderer renderer;

    public final NumberSetting force;

    public final BooleanSetting ownHits;

    private final Map<Integer, Attack> attacks;

    public final ModeSetting style = this.register(new ModeSetting(
        "Эффект", 
        "Кровь", 
        "Кровь", 
        "Искры", 
        "Лёд", 
        "Импульс", 
        "Дым", 
        "Случайный"));

    public final ColorSetting color;

    public final BooleanSetting stains;

    private final Map<Integer, Burst> bursts;

    public final ModeSetting colorMode;

    @Subscribe
    public void packet(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            Packet packet = event.getPacket();
            if (packet instanceof ClientboundDamageEventPacket || packet instanceof ClientboundHurtAnimationPacket) {
                ClientLevel level = mc.level;
                if (level != null && mc.player != null) {
                    mc.execute(() -> {
                        if (this.isEnabled() && mc.level == level && mc.player != null) {
                            int var3x = packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket ? clientboundDamageEventPacket.entityId() : ((ClientboundHurtAnimationPacket) packet).id();
                            Entity entity = level.getEntity(var3x);
                            if (entity instanceof LivingEntity && !entity.isRemoved() && !(entity.distanceToSqr(mc.player) > 576.0)) {
                                Attack attack = this.attacks.get(var3x);
                                boolean var6 = attack != null && 
                                    attack.id.equals(entity.getUUID()) && 
                                    System.nanoTime() - attack.time < 700000000L;
                                if (this.ownHits.getValue()) {
                                    if (entity == mc.player) {
                                        return;
                                    }
                                    if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket2) {
                                        if (clientboundDamageEventPacket2.sourceCauseId() != mc.player.getId() && 
                                            (clientboundDamageEventPacket2.sourceCauseId() > 0 || 
                                            !var6)) {
                                            return;
                                        }
                                    } else if (!var6) {
                                        return;
                                    }
                                }
                                this.impact(entity);
                            }
                        }
                    });
                }
            }
        }
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.clear();
    }

    public HitEffectModule() {
        super("HitEffect", "Кровь, искры, ледяные осколки, импульс и дым при попадании", ModuleCategory.VISUAL, -1);
        this.amount = this.register(new NumberSetting("Количество", 24.0, 6.0, 64.0, 2.0));
        this.size = this.register(new NumberSetting("Размер", 1.0, 0.5, 2.0, 0.1, "x"));
        this.force = this.register(new NumberSetting("Сила разлёта", 1.0, 0.4, 2.0, 0.1, "x"));
        this.lifetime = this.register(new NumberSetting("Время жизни", 1.0, 0.5, 2.0, 0.1, "x"));
        this.ownHits = this.register(new BooleanSetting("Только мои попадания", true));
        this.stains = this.register(new BooleanSetting("Следы крови", true).visibleWhen(() -> this.style.is("Кровь") || 
            this.style.is("Случайный")));
        this.colorMode = this.register(new ModeSetting("Цвет", "Естественный", "Естественный", "Тема", "Свой"));
        this.color = this.register(new ColorSetting("Свой цвет", -29883).visibleWhen(() -> this.colorMode.is("Свой")));
        this.attacks = new LinkedHashMap<>();
        this.bursts = new LinkedHashMap<>();
        this.system = new HitEffectParticles();
        this.renderer = new HitEffectRenderer();
        this.random = new Random();
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        if (mc.level == null || mc.player == null) {
            this.clear();
        } else if (!mc.isPaused()) {
            long var2 = System.nanoTime();
            this.attacks.values().removeIf(attack -> var2 - attack.time > 700000000L);
            this.bursts.values().removeIf(burst -> var2 - burst.time > 2000000000L);
            if (this.system.size() != 0) {
                ClientLevel level = mc.level;
                this.system.tick((vector, vector2) -> {
                    if (!level.hasChunkAt(BlockPos.containing(vector2))) {
                        return null;
                    } else {
                        BlockHitResult blockHitResult = level.clip(new ClipContext(
                            vector, 
                            vector2, 
                            Block.COLLIDER, 
                            Fluid.NONE, 
                            CollisionContext.empty()));
                        if (blockHitResult.getType() != Type.BLOCK) {
                            return null;
                        } else {
                            Direction direction = blockHitResult.getDirection();
                            return new Contact(blockHitResult.getLocation(), new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ()));
                        }
                    }
                }, mc.player.position(), this.stains.getValue());
            }
        }
    }

    public static HitEffectModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(HitEffectModule.class);
    }

    public void trackAttack(Entity entity) {
        if (mc.level != null && mc.player != null && entity instanceof LivingEntity) {
            Vec3 vector = mc.hitResult instanceof EntityHitResult entityHitResult && 
                entityHitResult.getEntity() == entity ? entityHitResult.getLocation() : null;
            this.attacks.put(entity.getId(), new Attack(entity.getUUID(), System.nanoTime(), vector));
            trim(this.attacks);
            if (this.ownHits.getValue()) {
                this.impact(entity);
            }
        }
    }

    @Subscribe
    public void reload(ResourceReloadEvent event) {
        this.clear();
    }

    public void impact(Entity entity) {
        if (this.isEnabled() && 
            mc.level != null && 
            mc.player != null && 
            entity instanceof LivingEntity && 
            !entity.isRemoved() && 
            !(entity.distanceToSqr(mc.player) > 576.0)) {
            long time = System.nanoTime();
            Burst burst = this.bursts.get(entity.getId());
            if (burst == null || !burst.id.equals(entity.getUUID()) || time - burst.time >= 85000000L) {
                this.bursts.put(entity.getId(), new Burst(entity.getUUID(), time));
                trim(this.bursts);
                Attack attack = this.attacks.remove(entity.getId());
                Vec3 vector = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0);
                Vec3 vector2 = vector.subtract(mc.player.getEyePosition());
                Vec3 vector3 = vector2.lengthSqr() > 1.0E-8 ? vector2.normalize() : new Vec3(0.0, 0.0, 1.0);
                Vec3 vector4 = vector.subtract(vector3.scale(Math.max(0.1, entity.getBbWidth() * 0.48)));
                if (attack != null && 
                    attack.id.equals(entity.getUUID()) && 
                    time - attack.time < 700000000L && 
                    attack.position != null && 
                    entity.getBoundingBox()
                    .inflate(0.25)
                    .contains(attack.position)) {
                    vector4 = attack.position;
                }
                String var10 = this.style.getValue();
                Style style = switch(var10) {
                    case "Искры" ->
                        Style.SPARKS;
                    case "Лёд" ->
                        Style.ICE;
                    case "Импульс" ->
                        Style.ENERGY;
                    case "Дым" ->
                        Style.SMOKE;
                    case "Случайный" ->
                        Style.values()[this.random.nextInt(Style.values().length)];
                    default ->
                        Style.BLOOD;
                };
                int var14;
                if (this.colorMode.is("Свой")) {
                    var14 = this.color.getValue();
                } else if (this.colorMode.is("Тема")) {
                    var14 = AccentColors.getAccent();
                } else {
                    switch(style) {
                        case BLOOD:
                            var14 = -5368283;
                            break;
                        case SPARKS:
                            var14 = -22454;
                            break;
                        case ICE:
                            var14 = -8332816;
                            break;
                        case ENERGY:
                            var14 = -5534209;
                            break;
                        case SMOKE:
                            var14 = -7170661;
                            break;
                        default:
                            throw new MatchException(null, null);
                    }
                }
                int color = var14;
                this.system.burst(
                    style, 
                    vector4, 
                    vector3, 
                    this.amount.getValue()
                    .intValue(), 
                    this.size.getValue()
                    .floatValue(), 
                    this.force.getValue()
                    .floatValue(), 
                    this.lifetime.getValue()
                    .floatValue(), 
                    color);
            }
        }
    }

    public void renderWorld(float var1) {
        this.renderer.render(this.system, Math.clamp(var1, 0.0F, 1.0F));
    }

    private static void trim(Map<?, ?> map) {
        while (map.size() > 128) {
            map.remove(map.keySet().iterator().next());
        }
    }

    private void clear() {
        this.system.clear();
        this.attacks.clear();
        this.bursts.clear();
        this.renderer.release();
    }

    record Attack(UUID id, long time, Vec3 position) {
    }

    record Burst(UUID id, long time) {
    }
}
