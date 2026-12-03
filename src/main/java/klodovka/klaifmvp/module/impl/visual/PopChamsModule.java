package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;

public final class PopChamsModule extends Module implements MinecraftAccess {

    public final NumberSetting glowRadius;

    public final BooleanSetting textured;

    public static final byte USE_TOTEM_STATUS = 35;

    public final ModeSetting colorMode;

    public final ColorSetting color;

    private static final long FALLBACK_ANIMATION_DURATION_NANOS = 1000000000L;

    public final BooleanSetting blending = this.register(new BooleanSetting("Additive Glow", true).configKey("render.popchams.blending"));

    private final List<Snapshot> snapshots;

    @Override
    public void onDisable() {
        this.clear();
    }

    public static PopChamsModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(PopChamsModule.class);
    }

    private void capture(ClientboundEntityEventPacket clientboundEntityEventPacket) {
        if (this.isEnabled() && mc.level != null) {
            if (clientboundEntityEventPacket.getEntity(mc.level) instanceof AbstractClientPlayer player) {
                Identifier identifier = player.getSkin().body().texturePath();
                if (identifier != null) {
                    this.snapshots.add(new Snapshot(
                        identifier, 
                        SyncedColor.resolve(this.colorMode, this.color), 
                        this.textured.getValue(), 
                        player.getX(), 
                        player.getY(), 
                        player.getZ(), 
                        player.yBodyRot, 
                        player.yHeadRot - player.yHeadRotO, 
                        player.getXRot(), 
                        player.walkAnimation.position(), 
                        player.walkAnimation.speed(), 
                        System.nanoTime()));
                }
            }
        }
    }

    public List<Snapshot> activeSnapshots(long var1) {
        this.snapshots.removeIf(snapshot -> snapshot.expired(var1));
        return this.snapshots.isEmpty() ? List.of() : List.copyOf(this.snapshots);
    }

    public int effectiveGlowRadius() {
        float var1 = this.glowRadius.getValue().floatValue();
        return var1 <= 0.0F ? 6 : Math.round(var1);
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && 
            event.getPacket() instanceof ClientboundEntityEventPacket clientboundEntityEventPacket && 
            clientboundEntityEventPacket.getEventId() == 35) {
            mc.execute(() -> this.capture(clientboundEntityEventPacket));
        }
    }

    public PopChamsModule() {
        super("PopChams", "Leaves a rising ghost model when a player uses a totem", ModuleCategory.VISUAL, -1);
        this.textured = this.register(new BooleanSetting("Textured", false).configKey("render.popchams.textured"));
        this.colorMode = this.register(SyncedColor.setting().configKey("render.popchams.colorMode"));
        this.color = this.register(new ColorSetting("Color", -1).configKey("render.popchams.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.glowRadius = this.register(new NumberSetting("Glow Radius", 6.0, 1.0, 12.0, 0.05, "px").configKey("render.chams.glowRadius"));
        this.snapshots = new ArrayList<>();
    }

    private void clear() {
        this.snapshots.clear();
    }

    public record Snapshot(Identifier texture, int baseColor, boolean textured, double x, double y, double z, float bodyYaw, float relativeHeadYaw, float pitch, float limbProgress, float limbSpeed, long startedAtNanos) {

        public float animation(long var1) {
            float var3 = Math.clamp((float) (var1 - this.startedAtNanos) / 1.0E9F, 0.0F, 1.0F);
            return 1.0F - easeOutQuart(var3);
        }

        private static float easeOutQuart(float var0) {
            float var1 = 1.0F - var0;
            return 1.0F - var1 * var1 * var1 * var1;
        }

        public boolean expired(long var1) {
            return var1 - this.startedAtNanos >= 1000000000L;
        }
    }
}
