package klodovka.klaifmvp.module.impl.visual;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.WorldProjection.ScreenPoint;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.nametag.NameTagDetails;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public final class FireworkESPModule extends Module implements MinecraftAccess {

    public final NumberSetting scale;

    public final NumberSetting mergeRadius;

    private final List<Mark> marks;

    private ClientLevel level;

    private static final int BACKGROUND = Integer.MIN_VALUE;

    private static ItemStack icon;

    private static final long FADE_MS = 350L;

    public final NumberSetting markTime;

    private final Queue<Vec3> launches;

    public final BooleanSetting showTime = this.register(new BooleanSetting("Показывать время", true));

    private void addLaunch(Vec3 vector) {
        double var2 = this.mergeRadius.getValue() * this.mergeRadius.getValue();
        long var4 = System.currentTimeMillis();
        for (Mark mark : this.marks) {
            if (mark.pos.distanceToSqr(vector) <= var2 && mark.alpha(var4) > 0.1F) {
                return;
            }
        }
        this.marks.add(new Mark(vector, Math.round(this.markTime.getValue() * 1000.0)));
    }

    private void clear() {
        this.launches.clear();
        this.marks.clear();
        this.level = null;
    }

    public FireworkESPModule() {
        super("FireworkESP", "Показывает места запуска фейерверков", ModuleCategory.VISUAL, -1);
        this.markTime = this.register(new NumberSetting("Время метки", 5.0, 3.0, 20.0, 0.5, "s"));
        this.mergeRadius = this.register(new NumberSetting("Радиус объединения", 5.0, 1.0, 12.0, 0.5));
        this.scale = this.register(new NumberSetting("Scale", 1.0, 0.8, 1.2, 0.05, "x"));
        this.launches = new ConcurrentLinkedQueue<>();
        this.marks = new ArrayList<>();
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (event.getPacket() instanceof ClientboundSoundPacket clientboundSoundPacket && 
                clientboundSoundPacket.getSound()
                .value() == SoundEvents.FIREWORK_ROCKET_LAUNCH) {
                this.launches.add(new Vec3(clientboundSoundPacket.getX(), clientboundSoundPacket.getY(), clientboundSoundPacket.getZ()));
            }
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (!this.marks.isEmpty()) {
            Minecraft client = event.getClient();
            GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
            if (client != null && client.player != null && client.level != null && guiGraphicsExtractor != null) {
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                long var6 = System.currentTimeMillis();
                for (Mark mark : this.marks) {
                    float var10 = mark.alpha(var6);
                    if (!(var10 <= 0.0F)) {
                        long var11 = mark.remaining(var6);
                        Vec3 vector = mark.pos;
                        ScreenPoint screenPoint = WorldProjection.projectToScreen(client, vector);
                        if (screenPoint != null && 
                            !(screenPoint.x() < -48.0F) && 
                            !(screenPoint.x() > guiScaledWidth + 48) && 
                            !(screenPoint.y() < -48.0F) && 
                            !(screenPoint.y() > guiScaledHeight + 48)) {
                            String var15 = this.showTime.getValue() ? String.format(Locale.ROOT, "%.1fs", var11 / 1000.0) : "";
                            SdfFont fontForText = Fonts.getFontForText(var15.isEmpty() ? "0" : var15, 500);
                            float var17 = 10.0F;
                            float var18 = 3.0F;
                            float var19 = 3.0F;
                            float size = 10.0F;
                            float var21 = var15.isEmpty() ? 0.0F : var19 + fontForText.measureWidth(var15, size);
                            float width = var18 + var17 + var21 + var18;
                            float height = 14.0F;
                            float var24 = NameTagDetails.labelScale(this.scale.getValue(), client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.pos.distanceToSqr(vector), client.getWindow()
                                .getGuiScale());
                            float x = -width * 0.5F;
                            float y = -height * 0.5F;
                            Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                            pose.pushMatrix();
                            try {
                                pose.translate(screenPoint.x(), screenPoint.y());
                                pose.scale(var24, var24);
                                GuiRenderer.rect(x, y, width, height).color(withAlpha(Integer.MIN_VALUE, var10)).draw();
                                GuiRenderer.flush();
                                pose.pushMatrix();
                                try {
                                    pose.translate(x + var18, y + (height - var17) * 0.5F);
                                    pose.scale(var17 / 16.0F);
                                    guiGraphicsExtractor.item(icon(), 0, 0);
                                } finally {
                                    pose.popMatrix();
                                }
                                if (!var15.isEmpty()) {
                                    GuiRenderer.text(x + var18 + var17 + var19, fontForText.centeredTextY(y + height * 0.5F, size), size, var15)
                                        .font(fontForText)
                                        .color(withAlpha(-921103, var10))
                                        .draw();
                                }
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

    private static ItemStack icon() {
        if (icon == null) {
            icon = new ItemStack(Items.FIREWORK_ROCKET);
        }
        return icon;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.level != null && client.player != null) {
            if (this.level != client.level) {
                this.clear();
                this.level = client.level;
            }
            Vec3 vector;
            while ((vector = this.launches.poll()) != null) {
                this.addLaunch(vector);
            }
            long var4 = System.currentTimeMillis();
            this.marks.removeIf(mark -> mark.alpha(var4) <= 0.0F);
        } else {
            this.clear();
        }
    }

    private static int withAlpha(int var0, float var1) {
        int var2 = Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1)));
        return var2 << 24 | var0 & 16777215;
    }

    static final class Mark {

        private final long start;

        private final long duration;

        private final Vec3 pos;

        private long remaining(long var1) {
            return Math.max(0L, this.duration - (var1 - this.start));
        }

        private Mark(Vec3 pos, long duration) {
            this.pos = pos;
            this.start = System.currentTimeMillis();
            this.duration = duration;
        }

        private float alpha(long var1) {
            long var3 = var1 - this.start;
            return var3 <= this.duration ? 1.0F : Math.max(0.0F, 1.0F - (float) (var3 - this.duration) / 350.0F);
        }
    }
}
