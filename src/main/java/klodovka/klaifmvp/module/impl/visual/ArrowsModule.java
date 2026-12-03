package klodovka.klaifmvp.module.impl.visual;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import klodovka.klaifmvp.animation.Animation;
import klodovka.klaifmvp.animation.Animation.Easing;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.combat.AntiBotModule;
import klodovka.klaifmvp.render.TextureRegistry.Hud;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenBounds;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import klodovka.klaifmvp.util.NpcDetection;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public final class ArrowsModule extends Module implements MinecraftAccess {

    public final BooleanSetting ignoreNaked;

    public final ModeSetting armorColorMode;

    private static final float BASE_ARROW_SIZE = 32.0F;

    public final BooleanSetting ignoreNpc;

    public final ModeSetting colorMode;

    private static final long SCREEN_CLOSE_MILLIS = 300L;

    public final ColorSetting color;

    private static final int FRIEND_COLOR = -10099342;

    public final BooleanSetting onlyIfNotVisible;

    public final BooleanSetting showDistance;

    private float lastRadiusTarget;

    private static final long SCREEN_OPEN_MILLIS = 360L;

    public final BooleanSetting onlyFriends;

    public final BooleanSetting armorColorEnabled;

    public final ColorSetting armorColor;

    public final NumberSetting scale;

    public final BooleanSetting filled;

    private final Set<UUID> listedPlayerIds;

    private final Set<UUID> touched;

    private final Map<UUID, ArrowState> arrowStates;

    private Screen lastScreen;

    private boolean radiusInitialized;

    private static final long RADIUS_ADJUST_MILLIS = 180L;

    private final Animation radiusAnimation;

    public final NumberSetting radius = this.register(new NumberSetting(
        "Radius", 
        10.0, 
        8.0, 
        15.0, 
        1.0, 
        "").configKey("render.arrows.radius"));

    private static final float GENERIC_SCREEN_EXPANSION = 32.0F;

    private static final float RADIUS_TO_GUI_PIXELS = 7.0F;

    private long lastFrameNanos;

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clearAnimations();
    }

    @Override
    public void onDisable() {
        this.clearAnimations();
    }

    private static boolean hasArmor(Player player) {
        return !player.getItemBySlot(EquipmentSlot.HEAD)
            .isEmpty() || 
            !player.getItemBySlot(EquipmentSlot.CHEST)
            .isEmpty() || 
            !player.getItemBySlot(EquipmentSlot.LEGS)
            .isEmpty() || 
            !player.getItemBySlot(EquipmentSlot.FEET)
            .isEmpty();
    }

    private boolean eligible(Player player, Set<UUID> uUIDs) {
        if (player == mc.player || player.isRemoved() || !player.isAlive() || player.isSpectator()) {
            return false;
        } else if (AntiBotModule.isBot(player)) {
            return false;
        } else if (this.ignoreNpc.getValue() && NpcDetection.isNpc(player, uUIDs)) {
            return false;
        } else {
            boolean friend = FriendManager.INSTANCE.isFriend(player.getGameProfile().name());
            return this.onlyFriends.getValue() && !friend ? false : !this.ignoreNaked.getValue() || hasArmor(player);
        }
    }

    private void updateState(ArrowState arrowState, float var2) {
        float var3 = smoothing(18.0F, var2);
        arrowState.angle = arrowState.angle + shortestAngle(arrowState.angle, arrowState.targetAngle) * var3;
        float var4 = arrowState.targetVisible ? 1.0F : 0.0F;
        float var5 = arrowState.targetVisible ? 13.0F : 10.0F;
        arrowState.alpha = arrowState.alpha + (var4 - arrowState.alpha) * smoothing(var5, var2);
        float var6 = arrowState.targetVisible ? 1.0F : 0.78F;
        arrowState.scale = arrowState.scale + (var6 - arrowState.scale) * smoothing(15.0F, var2);
    }

    private static float smoothing(float var0, float var1) {
        return 1.0F - (float) Math.exp(-var0 * var1);
    }

    private static float maximumRadius(float var0, float var1, float var2) {
        return Math.max(8.0F, Math.min(var0, var1) * 0.5F - var2 * 0.55F - 8.0F);
    }

    private static float shortestAngle(float var0, float var1) {
        return (float) Math.atan2(Math.sin(var1 - var0), Math.cos(var1 - var0));
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (mc.level != null && mc.player != null && mc.gameRenderer != null) {
            float var2 = this.frameDelta();
            float gameTimeDeltaPartialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            float var4 = event.getGuiGraphicsExtractor().guiWidth();
            float var5 = event.getGuiGraphicsExtractor().guiHeight();
            float var6 = var4 * 0.5F;
            float var7 = var5 * 0.5F;
            float var8 = 32.0F * this.scale.getValue().floatValue();
            Screen screen = mc.gui.screen();
            float var10 = maximumRadius(var4, var5, var8);
            float lastRadiusTarget = this.targetRadius(screen, var4, var5, var8, var10);
            float var12 = Math.clamp(this.animateRadius(lastRadiusTarget, screen), 8.0F, var10);
            Camera camera = mc.gameRenderer.mainCamera();
            Vec3 vector = camera.position();
            double var15 = Math.toRadians(camera.yRot());
            double var17 = Math.sin(var15);
            double var19 = Math.cos(var15);
            int var21 = SyncedColor.resolve(this.colorMode, this.color);
            this.touched.clear();
            this.listedPlayerIds.clear();
            if (mc.getConnection() != null) {
                for (PlayerInfo playerInfo : mc.getConnection().getListedOnlinePlayers()) {
                    this.listedPlayerIds.add(playerInfo.getProfile().id());
                }
            }
            for (Player player : mc.level.players()) {
                if (this.eligible(player, this.listedPlayerIds)) {
                    Vec3 vector2 = WorldProjection.interpolatedPosition(player, gameTimeDeltaPartialTick);
                    double var25 = vector2.x - vector.x;
                    double var27 = vector2.z - vector.z;
                    double var29 = -(var27 * var19 - var25 * var17);
                    double var31 = -(var25 * var19 + var27 * var17);
                    if (!(var31 * var31 + var29 * var29 < 1.0E-4)) {
                        boolean targetVisible = !this.onlyIfNotVisible.getValue() || !this.isOnScreen(player, vector2, var4, var5, var8);
                        UUID uUID = player.getUUID();
                        ArrowState arrowState = this.arrowStates.get(uUID);
                        if (arrowState != null || targetVisible) {
                            float targetAngle = (float) Math.atan2(var29, var31);
                            if (arrowState == null) {
                                arrowState = new ArrowState(targetAngle);
                                this.arrowStates.put(uUID, arrowState);
                            }
                            arrowState.targetAngle = targetAngle;
                            arrowState.targetVisible = targetVisible;
                            arrowState.color = this.resolveColor(player, var21, this.listedPlayerIds);
                            arrowState.distance = Math.max(1, Math.round(mc.player.distanceTo(player)));
                            this.touched.add(uUID);
                        }
                    }
                }
            }
            this.arrowStates.forEach((uUID2, arrowState2) -> {
                if (!this.touched.contains(uUID2)) {
                    arrowState2.targetVisible = false;
                }
            });
            var iterator = this.arrowStates.values().iterator();
            while (iterator.hasNext()) {
                ArrowState arrowState3 = (ArrowState) iterator.next();
                this.updateState(arrowState3, var2);
                if (!arrowState3.targetVisible && arrowState3.alpha < 0.01F) {
                    iterator.remove();
                } else {
                    float var41 = arrowState3.angle;
                    float x = var6 + (float) Math.cos(var41) * var12;
                    float var26 = var7 + (float) Math.sin(var41) * var12;
                    float width = var8 * arrowState3.scale;
                    this.drawArrow(event, x, var26, width, var41, arrowState3.color, arrowState3.alpha);
                    if (this.showDistance.getValue()) {
                        this.drawDistance(event, arrowState3.distance, x, var26, width, arrowState3.alpha);
                    }
                }
            }
        } else {
            this.clearAnimations();
        }
    }

    @Override
    public void onEnable() {
        this.clearAnimations();
    }

    private void drawDistance(Render2DEvent event, int var2, float x, float var4, float var5, float var6) {
        SdfFont sdfFont = Fonts.sfPro(500);
        float size = Math.max(5.0F, var5 * 0.265625F);
        float y = sdfFont.centeredTextY(var4 + var5 * 0.48F, size);
        GuiRenderer.text(x, y, size, var2 + "m")
            .font(sdfFont)
            .atlasOnly()
            .style(FontWeight.MEDIUM)
            .align(TextAlignment.CENTER)
            .color(klodovka.klaifmvp.util.Colors.multiplyAlpha(klodovka.klaifmvp.render.AccentColors.Colors.TEXT_TEXT, var6))
            .draw();
    }

    private float frameDelta() {
        long lastFrameNanos = System.nanoTime();
        float var3 = this.lastFrameNanos == 0L ? 0.016666668F : (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F;
        this.lastFrameNanos = lastFrameNanos;
        return Math.clamp(var3, 0.001F, 0.05F);
    }

    private static float distance(float var0, float var1, float var2, float var3) {
        return (float) Math.hypot(var2 - var0, var3 - var1);
    }

    private void clearAnimations() {
        this.arrowStates.clear();
        this.touched.clear();
        this.listedPlayerIds.clear();
        this.lastScreen = null;
        this.lastRadiusTarget = Float.NaN;
        this.lastFrameNanos = 0L;
        this.radiusInitialized = false;
    }

    private void drawArrow(Render2DEvent event, float var2, float var3, float width, float var5, int var6, float var7) {
        Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
        pose.pushMatrix();
        pose.translate(var2, var3);
        pose.rotate(var5);
        GuiRenderer.texture(
            -width * 0.5F, 
            -width * 0.5F, 
            width, 
            width, 
            this.filled.getValue() ? Hud.ARROW_FILLED : Hud.ARROW_OUTLINE)
            .color(klodovka.klaifmvp.util.Colors.multiplyAlpha(var6, 0.95F * var7))
            .draw();
        pose.popMatrix();
    }

    private boolean isOnScreen(Player player, Vec3 vector, float var3, float var4, float var5) {
        AABB bounds = player.getBoundingBox().move(vector.x - player.getX(), vector.y - player.getY(), vector.z - player.getZ());
        ScreenBounds screenBounds = WorldProjection.projectBoxBounds(
            mc, 
            bounds.minX, 
            bounds.minY, 
            bounds.minZ, 
            bounds.maxX, 
            bounds.maxY, 
            bounds.maxZ);
        if (screenBounds == null) {
            return false;
        } else {
            float var8 = var5 * 0.2F;
            return screenBounds.maxX() >= var8 && 
                screenBounds.minX() <= var3 - var8 && 
                screenBounds.maxY() >= var8 && 
                screenBounds.minY() <= var4 - var8;
        }
    }

    private int resolveColor(Player player, int var2, Set<UUID> uUIDs) {
        if (!NpcDetection.isNpc(player, uUIDs) && FriendManager.INSTANCE.isFriend(player.getGameProfile().name())) {
            return -10099342;
        } else {
            return this.armorColorEnabled.getValue() && hasArmor(player) ? SyncedColor.resolve(this.armorColorMode, this.armorColor) : var2;
        }
    }

    public ArrowsModule() {
        super("Arrows", "Points toward players outside the visible screen", ModuleCategory.VISUAL, -1);
        this.scale = this.register(new NumberSetting("Scale", 1.0, 0.4, 1.0, 0.1, "x").configKey("render.arrows.scale"));
        this.showDistance = this.register(new BooleanSetting("Show Distance", false).configKey("render.arrows.showDistance"));
        this.onlyIfNotVisible = this.register(new BooleanSetting("Only If Not Visible", false).configKey("render.arrows.onlyIfNotVisible"));
        this.onlyFriends = this.register(new BooleanSetting("Only Friends", false).configKey("render.arrows.onlyFriend"));
        this.filled = this.register(new BooleanSetting("Filled", false).configKey("render.arrows.filled"));
        this.ignoreNaked = this.register(new BooleanSetting("Ignore Naked", false).configKey("render.arrows.ignoreNaked"));
        this.ignoreNpc = this.register(new BooleanSetting("Ignore NPCs", true).configKey("render.arrows.ignoreNpc"));
        this.colorMode = this.register(SyncedColor.setting().configKey("render.arrows.colorMode"));
        this.color = this.register(new ColorSetting("Color", -1).configKey("render.arrows.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.armorColorEnabled = this.register(new BooleanSetting("Armor Color", false).configKey("render.arrows.armorColorEnabled"));
        this.armorColorMode = this.register(SyncedColor.setting()
            .configKey("render.arrows.armorColorMode")
            .visibleWhen(() -> this.armorColorEnabled.getValue()));
        this.armorColor = this.register(new ColorSetting("Armor Color Value", -49088).configKey("render.arrows.armorColor")
            .visibleWhen(() -> this.armorColorEnabled.getValue() && 
            SyncedColor.isCustom(this.armorColorMode)));
        this.radiusAnimation = new Animation(0L, Easing.EASE_OUT_CUBIC);
        this.arrowStates = new HashMap<>();
        this.touched = new HashSet<>();
        this.listedPlayerIds = new HashSet<>();
        this.lastRadiusTarget = Float.NaN;
    }

    private float targetRadius(Screen screen, float var2, float var3, float var4, float var5) {
        float var6 = this.radius.getValue().floatValue() * 7.0F;
        if (screen == null) {
            return Math.min(var6, var5);
        } else {
            float var7 = var6 + 32.0F;
            if (screen instanceof AbstractContainerScreen abstractContainerScreen) {
                AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) abstractContainerScreen;
                float leftPos = abstractContainerScreenAccessor.getLeftPos();
                float topPos = abstractContainerScreenAccessor.getTopPos();
                float var12 = leftPos + abstractContainerScreenAccessor.getImageWidth();
                float var13 = topPos + abstractContainerScreenAccessor.getImageHeight();
                float var14 = var2 * 0.5F;
                float var15 = var3 * 0.5F;
                float var16 = Math.max(Math.max(distance(var14, var15, leftPos, topPos), distance(var14, var15, var12, topPos)), Math.max(distance(var14, var15, leftPos, var13), distance(var14, var15, var12, var13)));
                var7 = Math.max(var7, var16 + var4 * 0.6F + 10.0F);
            }
            return Math.min(var7, var5);
        }
    }

    private float animateRadius(float lastRadiusTarget, Screen lastScreen) {
        if (!this.radiusInitialized) {
            this.radiusAnimation.animate(lastRadiusTarget, lastRadiusTarget, 0L, Easing.EASE_OUT_CUBIC);
            this.radiusInitialized = true;
            this.lastScreen = lastScreen;
            this.lastRadiusTarget = lastRadiusTarget;
            return lastRadiusTarget;
        } else {
            boolean var3 = lastScreen != this.lastScreen;
            boolean var4 = Math.abs(lastRadiusTarget - this.lastRadiusTarget) > 0.25F;
            if (var3 || var4) {
                boolean var5 = this.lastScreen == null && lastScreen != null;
                boolean var6 = this.lastScreen != null && lastScreen == null;
                long durationMillis = var5 ? 360L : (var6 ? 300L : 180L);
                Easing easing = var5 ? Easing.EASE_OUT_BACK : Easing.EASE_OUT_CUBIC;
                this.radiusAnimation.animate(this.radiusAnimation.getValue(), lastRadiusTarget, durationMillis, easing);
                this.lastScreen = lastScreen;
                this.lastRadiusTarget = lastRadiusTarget;
            }
            return this.radiusAnimation.getValue();
        }
    }

    static final class ArrowState {

        float alpha;

        int distance;

        boolean targetVisible;

        int color;

        float scale = 0.72F;

        float targetAngle;

        float angle;

        ArrowState(float angle) {
            this.angle = angle;
            this.targetAngle = angle;
        }
    }
}
