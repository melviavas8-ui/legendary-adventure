package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.nametag.NameTagDetails;
import klodovka.klaifmvp.render.world.TrajectoryGeometry.History;
import klodovka.klaifmvp.render.world.TrajectoryRenderer;
import klodovka.klaifmvp.render.world.TrajectoryRenderer.Path;
import klodovka.klaifmvp.render.world.WorldMeshRenderer;
import klodovka.klaifmvp.render.world.WorldMeshRenderer.Line;
import klodovka.klaifmvp.render.world.WorldMeshRenderer.PlaneRect;
import klodovka.klaifmvp.render.world.WorldMeshRenderer.WorldMesh;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public final class TrajectoriesModule extends Module implements MinecraftAccess {

    private final List<Landing> landings;

    private final Set<String> activePaths;

    private static final double ARROW_GRAVITY = 0.05;

    private static final double ENTITY_HIT_BOX_EXPAND = 0.028;

    private static final double AIR_INERTIA = 0.99;

    private static final double SPLASH_ENTITY_VERTICAL_RANGE = 2.0;

    private final List<klodovka.klaifmvp.render.world.TrajectoryRenderer.Ring> markers;

    private static final double POTION_GROUND_SEARCH_DOWN = 2.5;

    private static final int POTION_AREA_RING_SEGMENTS = 220;

    private final List<PlaneRect> planeRects;

    private static final double LINGERING_POTION_RADIUS = 3.0;

    private double animationTick;

    private static final int MINIMAL_LANDING_BACKGROUND = Integer.MIN_VALUE;

    private float animationTime;

    private final BooleanSetting throughWalls;

    private static final double POTION_GRAVITY = 0.05;

    private static final int SPLASH_LINE_END_COLOR = -42920;

    private final Map<String, Double> pathBirths;

    private final BooleanSetting flightRing;

    private static final int MAX_SIMULATION_TICKS = 300;

    private static final double ARROW_WATER_INERTIA = 0.6;

    private static final double SPLASH_LINE_MAX_ALPHA = 0.92;

    private static final double SPLASH_LINE_MIN_ALPHA = 0.38;

    public final NumberSetting scale;

    private static final double THROWABLE_WATER_INERTIA = 0.8;

    private final List<Path> paths;

    public final ModeSetting design = this.register(new ModeSetting("Вид дизайна", "Максимализм", "Минимализм", "Максимализм"));

    private static final float POTION_AREA_CONNECTOR_ALPHA = 0.67F;

    private final NumberSetting lineWidth;

    private final Map<UUID, Forecast> forecasts;

    private final Map<UUID, History> histories;

    private final TrajectoryRenderer renderer;

    private final NumberSetting glow;

    private static final double SPLASH_MIN_DISTANCE = 0.001;

    private static final float MINIMAL_LINE_WIDTH = 1.1F;

    private static final float POTION_AREA_ALPHA = 0.55F;

    private static final double POTION_AREA_Y_OFFSET = 0.012;

    private static final double SPLASH_POTION_RADIUS = 4.0;

    private static final double THROWABLE_GRAVITY = 0.03;

    private static final double TRIDENT_WATER_INERTIA = 0.99;

    private final Set<UUID> active;

    private static final float ENTITY_HIT_BOX_FILL_ALPHA = 0.09F;

    private final List<klodovka.klaifmvp.render.world.WorldMeshRenderer.Ring> rings;

    private static final float ENTITY_HIT_BOX_ALPHA = 0.94F;

    private static final double POTION_AREA_RING_HALF_WIDTH = 0.018;

    private static final double POTION_GROUND_SEARCH_UP = 0.35;

    private final List<Line> lines;

    private static final double EXPERIENCE_BOTTLE_GRAVITY = 0.07;

    private static final int SPLASH_LINE_START_COLOR = -12386427;

    private void clear() {
        this.lines.clear();
        this.rings.clear();
        this.planeRects.clear();
        this.active.clear();
        this.paths.clear();
        this.markers.clear();
        this.landings.clear();
        this.activePaths.clear();
        this.histories.clear();
        this.forecasts.clear();
        this.pathBirths.clear();
        this.renderer.release();
        WorldMeshRenderer.release();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    private double projectileGravity(Projectile projectile) {
        if (projectile.isNoGravity()) {
            return 0.0;
        } else if (projectile instanceof AbstractArrow) {
            return 0.05;
        } else if (projectile instanceof ThrownExperienceBottle) {
            return 0.07;
        } else if (projectile instanceof AbstractThrownPotion) {
            return 0.05;
        } else {
            return projectile instanceof ThrowableItemProjectile ? 0.03 : 0.03;
        }
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    private static ItemStack landingStack(Entity entity) {
        if (entity instanceof ThrowableItemProjectile throwableItemProjectile) {
            return throwableItemProjectile.getItem();
        } else if (entity instanceof ItemEntity itemEntity) {
            return itemEntity.getItem();
        } else if (entity instanceof ThrownTrident) {
            return new ItemStack(Items.TRIDENT);
        } else {
            return entity instanceof AbstractArrow ? new ItemStack(Items.ARROW) : new ItemStack(Items.ENDER_PEARL);
        }
    }

    private static String flightTime(Forecast forecast, float var1) {
        int var2 = Math.max(0, forecast.points().size() - 1);
        double var3 = Math.max(0.0, (double) (var2 - var1)) / 20.0;
        return String.format(Locale.ROOT, "%.1fs", var3);
    }

    private TrajectoryStep simulateProjectileStep(Projectile projectile, Vec3 vector, Vec3 vector2) {
        return projectile instanceof AbstractArrow abstractArrow ? this.simulateArrowStep(abstractArrow, vector, vector2) : this.simulateThrowableStep(projectile, vector, vector2);
    }

    private void addEntityHitBox(List<Line> lines, List<PlaneRect> planeRects, Entity entity) {
        AABB bounds = entity.getBoundingBox().inflate(0.028);
        Vec3 vector = new Vec3((bounds.minX + bounds.maxX) * 0.5, (bounds.minY + bounds.maxY) * 0.5, (bounds.minZ + bounds.maxZ) * 0.5);
        double halfLength = bounds.getXsize() * 0.5;
        double halfLength2 = bounds.getYsize() * 0.5;
        double halfWidth = bounds.getZsize() * 0.5;
        int color = Colors.applyAlpha(this.animatedAccentColor(22), 0.09F);
        planeRects.add(new PlaneRect(
            new Vec3(bounds.minX, vector.y, vector.z), 
            new Vec3(0.0, 1.0, 0.0), 
            new Vec3(0.0, 0.0, 1.0), 
            halfLength2, 
            halfWidth, 
            color));
        planeRects.add(new PlaneRect(
            new Vec3(bounds.maxX, vector.y, vector.z), 
            new Vec3(0.0, 1.0, 0.0), 
            new Vec3(0.0, 0.0, 1.0), 
            halfLength2, 
            halfWidth, 
            color));
        planeRects.add(new PlaneRect(
            new Vec3(vector.x, bounds.minY, vector.z), 
            new Vec3(1.0, 0.0, 0.0), 
            new Vec3(0.0, 0.0, 1.0), 
            halfLength, 
            halfWidth, 
            color));
        planeRects.add(new PlaneRect(
            new Vec3(vector.x, bounds.maxY, vector.z), 
            new Vec3(1.0, 0.0, 0.0), 
            new Vec3(0.0, 0.0, 1.0), 
            halfLength, 
            halfWidth, 
            color));
        planeRects.add(new PlaneRect(
            new Vec3(vector.x, vector.y, bounds.minZ), 
            new Vec3(1.0, 0.0, 0.0), 
            new Vec3(0.0, 1.0, 0.0), 
            halfLength, 
            halfLength2, 
            color));
        planeRects.add(new PlaneRect(
            new Vec3(vector.x, vector.y, bounds.maxZ), 
            new Vec3(1.0, 0.0, 0.0), 
            new Vec3(0.0, 1.0, 0.0), 
            halfLength, 
            halfLength2, 
            color));
        Vec3[] vectors = new Vec3[] { new Vec3(bounds.minX, bounds.minY, bounds.minZ), new Vec3(bounds.minX, bounds.minY, bounds.maxZ), new Vec3(bounds.minX, bounds.maxY, bounds.minZ), new Vec3(bounds.minX, bounds.maxY, bounds.maxZ), new Vec3(bounds.maxX, bounds.minY, bounds.minZ), new Vec3(bounds.maxX, bounds.minY, bounds.maxZ), new Vec3(bounds.maxX, bounds.maxY, bounds.minZ), new Vec3(bounds.maxX, bounds.maxY, bounds.maxZ) };
        int[][] matrix = new int[][] { 
            { 0, 1 }, { 0, 2 }, { 0, 4 }, { 1, 3 }, { 1, 5 }, { 2, 3 }, { 2, 6 }, { 3, 7 }, 
            { 4, 5 }, { 4, 6 }, { 5, 7 }, { 6, 7 } };
        for (int index = 0; index < matrix.length; index++) {
            int startColor = Colors.applyAlpha(this.animatedAccentColor(index * 11), 0.94F);
            lines.add(new Line(vectors[matrix[index][0]], vectors[matrix[index][1]], startColor));
        }
    }

    private boolean isInWater(Vec3 vector) {
        return mc.level != null && mc.level.getFluidState(BlockPos.containing(vector)).is(FluidTags.WATER);
    }

    private Forecast forecast(Entity entity) {
        Vec3 vector = entity.position();
        Vec3 deltaMovement = entity.getDeltaMovement();
        ArrayList<Vec3> vectors = new ArrayList();
        vectors.add(vector);
        HitResult hitResult = null;
        for (int index = 0; index < 300; index++) {
            TrajectoryStep trajectoryStep;
            if (entity instanceof Projectile projectile) {
                trajectoryStep = this.simulateProjectileStep(projectile, vector, deltaMovement);
            } else {
                Vec3 vector2 = deltaMovement.add(0.0, entity.isNoGravity() ? 0.0 : -0.04, 0.0);
                HitResult hitResult2 = this.raycastBlock(vector, vector.add(vector2), entity);
                boolean var11 = hitResult2.getType() != Type.MISS;
                trajectoryStep = new TrajectoryStep(var11 ? hitResult2.getLocation() : vector.add(vector2), vector2.scale(0.98), var11 ? hitResult2 : null);
            }
            vectors.add(trajectoryStep.nextPos());
            if (trajectoryStep.hitResult() != null || trajectoryStep.nextPos().y < mc.level.getMinY() - 16) {
                hitResult = trajectoryStep.hitResult();
                break;
            }
            vector = trajectoryStep.nextPos();
            deltaMovement = trajectoryStep.nextMotion();
        }
        return new Forecast(entity.tickCount, entity.position(), entity.getDeltaMovement(), List.copyOf(vectors), hitResult);
    }

    private TrajectoryStep simulateThrowableStep(Projectile projectile, Vec3 vector, Vec3 vector2) {
        Vec3 vector3 = vector2.add(0.0, -this.projectileGravity(projectile), 0.0).scale(this.isInWater(vector) ? 0.8 : 0.99);
        HitResult hitResult = this.raycastProjectile(vector, vector3, projectile);
        return new TrajectoryStep(hitResult != null ? hitResult.getLocation() : vector.add(vector3), vector3, hitResult);
    }

    private Vec3 resolvePotionAreaCenter(Projectile projectile, HitResult hitResult) {
        if (mc.level == null) {
            return hitResult.getLocation();
        } else {
            Vec3 vector = hitResult.getLocation().add(0.0, 0.35, 0.0);
            Vec3 vector2 = hitResult.getLocation().add(0.0, -2.5, 0.0);
            BlockHitResult blockHitResult = mc.level.clipIncludingBorder(new ClipContext(
                vector, 
                vector2, 
                Block.COLLIDER, 
                Fluid.NONE, 
                projectile));
            return blockHitResult.getType() != Type.MISS ? blockHitResult.getLocation().add(0.0, 0.012, 0.0) : hitResult.getLocation();
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (this.design.is("Минимализм") && !this.landings.isEmpty()) {
            Minecraft client = event.getClient();
            GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
            if (client != null && client.player != null && client.level != null && guiGraphicsExtractor != null) {
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                for (Landing landing : this.landings) {
                    if (!landing.stack.isEmpty()) {
                        ScreenPoint screenPoint = WorldProjection.projectToScreen(client, landing.pos);
                        if (screenPoint != null && 
                            !(screenPoint.x() < -48.0F) && 
                            !(screenPoint.x() > guiScaledWidth + 48) && 
                            !(screenPoint.y() < -48.0F) && 
                            !(screenPoint.y() > guiScaledHeight + 48)) {
                            String var9 = landing.label != null ? landing.label : Math.round(Math.sqrt(client.player.distanceToSqr(landing.pos))) + "m";
                            SdfFont fontForText = Fonts.getFontForText(var9, 500);
                            float var11 = 10.0F;
                            float var12 = 3.0F;
                            float var13 = 3.0F;
                            float size = 10.0F;
                            float width = var12 + var11 + var13 + fontForText.measureWidth(var9, size) + var12;
                            float height = 14.0F;
                            float var17 = NameTagDetails.labelScale(this.scale.getValue(), client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.pos.distanceToSqr(landing.pos), client.getWindow()
                                .getGuiScale());
                            float x = -width * 0.5F;
                            float y = -height * 0.5F;
                            Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                            pose.pushMatrix();
                            try {
                                pose.translate(screenPoint.x(), screenPoint.y());
                                pose.scale(var17, var17);
                                GuiRenderer.rect(x, y, width, height).color(Integer.MIN_VALUE).draw();
                                GuiRenderer.flush();
                                pose.pushMatrix();
                                try {
                                    pose.translate(x + var12, y + (height - var11) * 0.5F);
                                    pose.scale(var11 / 16.0F);
                                    guiGraphicsExtractor.item(landing.stack, 0, 0);
                                } finally {
                                    pose.popMatrix();
                                }
                                GuiRenderer.text(x + var12 + var11 + var13, fontForText.centeredTextY(y + height * 0.5F, size), size, var9)
                                    .font(fontForText)
                                    .color(-921103)
                                    .draw();
                                GuiRenderer.flush();
                            } finally {
                                pose.popMatrix();
                            }
                        }
                    }
                }
                GuiRenderer.flush();
            }
        }
    }

    private int animatedAccentColor(int var1) {
        return Colors.fade(8, var1 * 11, AccentColors.getAccent(), Colors.rgb(101, 228, 255));
    }

    private HitResult raycastBlock(Vec3 vector, Vec3 vector2, Entity entity) {
        return mc.level == null ? BlockHitResult.miss(vector2, Direction.UP, BlockPos.containing(vector2)) : mc.level.clipIncludingBorder(new ClipContext(
            vector, 
            vector2, 
            Block.COLLIDER, 
            Fluid.NONE, 
            entity));
    }

    private Double potionAreaRadius(Projectile projectile) {
        if (projectile instanceof ThrownSplashPotion) {
            return 4.0;
        } else {
            return projectile instanceof ThrownLingeringPotion ? 3.0 : null;
        }
    }

    private boolean canHitProjectileTarget(Projectile projectile, Entity entity) {
        if (!entity.canBeHitByProjectile()) {
            return false;
        } else {
            Entity owner = projectile.getOwner();
            if (owner == null) {
                return true;
            } else {
                return entity != owner && 
                    !owner.isPassengerOfSameVehicle(entity) ? !(projectile instanceof AbstractArrow && 
                    owner instanceof Player player) || 
                    !(entity instanceof Player player2 && 
                    !player.canHarmPlayer(player2)) : false;
            }
        }
    }

    public TrajectoriesModule() {
        super("Trajectories", "Predicts projectile paths and impact points", ModuleCategory.VISUAL, -1);
        this.scale = this.register(new NumberSetting("Scale", 1.0, 0.8, 1.2, 0.05, "x").visibleWhen(() -> this.design.is("Минимализм")));
        this.lineWidth = this.register(new NumberSetting(
            "Line Width", 
            1.8, 
            0.8, 
            4.0, 
            0.1, 
            "px").visibleWhen(() -> this.design.is("Максимализм")));
        this.glow = this.register(new NumberSetting("Glow", 1.0, 0.0, 2.0, 0.1, "").visibleWhen(() -> this.design.is("Максимализм")));
        this.flightRing = this.register(new BooleanSetting("Flight Ring", true).visibleWhen(() -> this.design.is("Максимализм")));
        this.throughWalls = this.register(new BooleanSetting("Through Walls", true).visibleWhen(() -> this.design.is("Максимализм")));
        this.renderer = new TrajectoryRenderer();
        this.paths = new ArrayList<>();
        this.markers = new ArrayList<>();
        this.histories = new HashMap<>();
        this.pathBirths = new HashMap<>();
        this.activePaths = new HashSet<>();
        this.forecasts = new HashMap<>();
        this.lines = new ArrayList<>();
        this.rings = new ArrayList<>();
        this.planeRects = new ArrayList<>();
        this.active = new HashSet<>();
        this.landings = new ArrayList<>();
    }

    public void renderWorld() {
        this.paths.clear();
        this.markers.clear();
        this.activePaths.clear();
        this.landings.clear();
        if (mc.level != null && mc.player != null) {
            boolean var1 = this.design.is("Минимализм");
            this.animationTick = (double) mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            this.animationTime = (float) (this.animationTick % 72000.0 / 20.0);
            this.lines.clear();
            this.rings.clear();
            this.planeRects.clear();
            this.active.clear();
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!entity.isRemoved() && 
                    (entity instanceof ThrowableItemProjectile || 
                    entity instanceof AbstractArrow || 
                    entity instanceof ItemEntity) && 
                    !this.isStationary(entity)) {
                    Vec3 deltaMovement = entity.getDeltaMovement();
                    float gameTimeDeltaPartialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                    Vec3 vector = WorldProjection.interpolatedPosition(entity, gameTimeDeltaPartialTick);
                    this.active.add(entity.getUUID());
                    Forecast forecast = this.forecastFor(entity, deltaMovement);
                    if (var1) {
                        this.paths.add(new Path(forecast.points(), -1, 1.0F, 1.0F));
                        if (forecast.hit() != null) {
                            this.landings.add(new Landing(forecast.hit()
                                .getLocation(), landingStack(entity), showsFlightTime(entity) ? flightTime(forecast, gameTimeDeltaPartialTick) : null));
                        }
                    } else {
                        History history = this.histories.computeIfAbsent(entity.getUUID(), uUID -> new History());
                        history.record(entity.tickCount, WorldProjection.interpolatedPosition(entity, 0.0F));
                        var vectors = history.through(vector);
                        float reveal = this.revealPath("entity:" + entity.getUUID());
                        if (this.flightRing.getValue() && entity instanceof Projectile) {
                            this.markers.add(klodovka.klaifmvp.render.world.TrajectoryRenderer.Ring.flight(vector, history.frame(deltaMovement), AccentColors.getAccent(), Mth.clamp((reveal - 0.9F) * 10.0F, 0.0F, 1.0F)));
                        }
                        vectors.addAll(forecast.points());
                        if (entity instanceof Projectile projectile && forecast.hit() != null) {
                            this.addImpactMarker(this.lines, this.rings, this.planeRects, projectile, forecast.hit());
                        }
                        this.paths.add(new Path(vectors, AccentColors.getAccent(), 0.92F, reveal));
                    }
                }
            }
            this.histories.keySet().retainAll(this.active);
            this.forecasts.keySet().retainAll(this.active);
            this.pathBirths.keySet().retainAll(this.activePaths);
            if (var1) {
                this.renderer.render(this.paths, List.of(), this.animationTime, 1.1F, 0.0F, true);
            } else {
                WorldMeshRenderer.render(new WorldMesh(this.lines, this.rings, this.planeRects), this.throughWalls.getValue());
                this.renderer.render(
                    this.paths, 
                    this.markers, 
                    this.animationTime, 
                    this.lineWidth.getValue()
                    .floatValue(), 
                    this.glow.getValue()
                    .floatValue(), 
                    this.throughWalls.getValue());
            }
        } else {
            this.clear();
        }
    }

    private void addImpactMarker(
        List<Line> lines, 
        List<klodovka.klaifmvp.render.world.WorldMeshRenderer.Ring> rings, 
        List<PlaneRect> planeRects, 
        Projectile projectile, 
        HitResult hitResult) {
        Direction direction = this.getDirection(hitResult);
        int color = hitResult.getType() == Type.ENTITY ? -48060 : this.animatedAccentColor(0);
        Vec3 vector = hitResult.getLocation().add(direction.getStepX() * 0.01, direction.getStepY() * 0.01, direction.getStepZ() * 0.01);
        Vec3 vector2;
        Vec3 vector3;
        switch(direction.getAxis()) {
            case X:
                vector2 = new Vec3(0.0, 1.0, 0.0);
                vector3 = new Vec3(0.0, 0.0, 1.0);
                break;
            case Y:
                vector2 = new Vec3(1.0, 0.0, 0.0);
                vector3 = new Vec3(0.0, 0.0, 1.0);
                break;
            case Z:
                vector2 = new Vec3(1.0, 0.0, 0.0);
                vector3 = new Vec3(0.0, 1.0, 0.0);
                break;
            default:
                vector2 = new Vec3(1.0, 0.0, 0.0);
                vector3 = new Vec3(0.0, 0.0, 1.0);
        }
        this.markers.add(new klodovka.klaifmvp.render.world.TrajectoryRenderer.Ring(vector, vector2, vector3, 0.34F, color, 0.88F));
        if (hitResult instanceof EntityHitResult entityHitResult && !(entityHitResult.getEntity() instanceof Player)) {
            this.addEntityHitBox(lines, planeRects, entityHitResult.getEntity());
        }
        Double radius = this.potionAreaRadius(projectile);
        if (radius != null) {
            Vec3 vector4 = this.resolvePotionAreaCenter(projectile, hitResult);
            int var13 = this.animatedAccentColor(0);
            rings.add(new klodovka.klaifmvp.render.world.WorldMeshRenderer.Ring(
                vector4, 
                new Vec3(1.0, 0.0, 0.0), 
                new Vec3(0.0, 0.0, 1.0), 
                radius, 
                0.018, 
                Colors.applyAlpha(var13, 0.55F), 
                220));
            if (vector4.distanceToSqr(hitResult.getLocation()) > 1.0E-4) {
                lines.add(new Line(hitResult.getLocation(), vector4, Colors.applyAlpha(var13, 0.67F)));
            }
            if (projectile instanceof ThrownSplashPotion thrownSplashPotion) {
                this.addSplashExposureLines(lines, thrownSplashPotion, hitResult, vector4);
            }
        }
    }

    private static boolean showsFlightTime(Entity entity) {
        return entity instanceof ThrownEnderpearl || entity instanceof AbstractArrow && !(entity instanceof ThrownTrident);
    }

    private void addSplashExposureLines(List<Line> lines, ThrownSplashPotion thrownSplashPotion, HitResult hitResult, Vec3 vector) {
        if (mc.level != null) {
            Entity entity = hitResult instanceof EntityHitResult entityHitResult ? entityHitResult.getEntity() : null;
            AABB bounds = new AABB(vector.x - 4.0, vector.y - 2.0, vector.z - 4.0, vector.x + 4.0, vector.y + 2.0, vector.z + 4.0);
            for (LivingEntity entity2 : mc.level.getEntitiesOfClass(LivingEntity.class, bounds, entity3 -> entity3.isAlive() && 
                !entity3.isRemoved())) {
                if (entity2 != mc.player) {
                    Vec3 vector2 = new Vec3(entity2.getX(), vector.y, entity2.getZ());
                    Vec3 vector3 = vector2.subtract(vector);
                    Vec3 vector4 = new Vec3(vector3.x, 0.0, vector3.z);
                    double var12 = Math.sqrt(vector4.x * vector4.x + vector4.z * vector4.z);
                    if (!(var12 > 4.0) && !(var12 < 0.001)) {
                        double var14 = entity2 == entity ? 1.0 : Mth.clamp(1.0 - var12 / 4.0, 0.0, 1.0);
                        float var16 = (float) (0.38 + 0.54 * var14);
                        lines.add(new Line(vector, vector2, Colors.applyAlpha(-12386427, var16), Colors.applyAlpha(-42920, var16)));
                    }
                }
            }
        }
    }

    private TrajectoryStep simulateArrowStep(AbstractArrow abstractArrow, Vec3 vector, Vec3 vector2) {
        boolean inWater = this.isInWater(vector);
        Vec3 vector3 = inWater ? vector2.scale(abstractArrow instanceof ThrownTrident ? 0.99 : 0.6) : vector2;
        HitResult hitResult = this.raycastProjectile(vector, vector3, abstractArrow);
        Vec3 vector4 = hitResult != null ? hitResult.getLocation() : vector.add(vector3);
        Vec3 vector5 = inWater ? vector3.add(0.0, -this.projectileGravity(abstractArrow), 0.0) : vector3.scale(0.99)
            .add(0.0, -this.projectileGravity(abstractArrow), 0.0);
        return new TrajectoryStep(vector4, vector5, hitResult);
    }

    private HitResult raycastProjectile(Vec3 vector, Vec3 vector2, Projectile projectile) {
        if (mc.level == null) {
            return null;
        } else {
            Vec3 vector3 = vector.add(vector2);
            HitResult hitResult = mc.level.clipIncludingBorder(new ClipContext(vector, vector3, Block.COLLIDER, Fluid.NONE, projectile));
            if (hitResult.getType() != Type.MISS) {
                vector3 = hitResult.getLocation();
            }
            AABB bounds = projectile.getBoundingBox().move(vector.subtract(projectile.position()));
            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
                mc.level, 
                projectile, 
                vector, 
                vector3, 
                bounds.expandTowards(vector2)
                .inflate(1.0), 
                entity -> this.canHitProjectileTarget(projectile, entity));
            if (entityHitResult != null) {
                hitResult = entityHitResult;
            }
            return (HitResult) (hitResult.getType() != Type.MISS ? hitResult : null);
        }
    }

    private boolean isStationary(Entity entity) {
        boolean var2 = entity.position()
            .distanceToSqr(WorldProjection.interpolatedPosition(entity, 0.0F)) < 1.0E-12 && 
            entity.getDeltaMovement()
            .lengthSqr() < 1.0E-10;
        boolean var3 = entity instanceof ItemEntity && 
            (entity.onGround() || 
            mc.level != null && 
            mc.level.getFluidState(entity.blockPosition())
            .is(FluidTags.WATER));
        return var2 || var3;
    }

    @Subscribe
    public void onResourceReload(ResourceReloadEvent event) {
        this.clear();
    }

    private Direction getDirection(HitResult hitResult) {
        if (hitResult instanceof BlockHitResult blockHitResult) {
            return blockHitResult.getDirection();
        } else if (mc.player == null) {
            return Direction.UP;
        } else {
            Vec3 vector = hitResult.getLocation().subtract(mc.player.getEyePosition()).normalize();
            return Direction.getApproximateNearest((float) vector.x, (float) vector.y, (float) vector.z);
        }
    }

    private float revealPath(String var1) {
        this.activePaths.add(var1);
        double var2 = this.pathBirths.computeIfAbsent(var1, var1x -> this.animationTick);
        float var4 = (float) Math.clamp((this.animationTick - var2) / 9.0, 0.0, 1.0);
        return 1.0F - (1.0F - var4) * (1.0F - var4);
    }

    private Forecast forecastFor(Entity entity, Vec3 vector) {
        Forecast forecast = this.forecasts.get(entity.getUUID());
        if (forecast == null || 
            forecast.tick() != entity.tickCount || 
            !forecast.position()
            .equals(entity.position()) || 
            !forecast.motion()
            .equals(vector)) {
            forecast = this.forecast(entity);
            this.forecasts.put(entity.getUUID(), forecast);
        }
        return forecast;
    }

    public static TrajectoriesModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(TrajectoriesModule.class);
    }

    record Forecast(int tick, Vec3 position, Vec3 motion, List<Vec3> points, HitResult hit) {
    }

    record Landing(Vec3 pos, ItemStack stack, String label) {
    }

    record TrajectoryStep(Vec3 nextPos, Vec3 nextMotion, HitResult hitResult) {
    }
}
