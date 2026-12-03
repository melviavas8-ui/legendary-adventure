package klodovka.klaifmvp.prank;

import java.util.stream.IntStream;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.render.FinalGuiRenderEvent;
import klodovka.klaifmvp.render.gui.ManagedTexture;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PrankOverlay {

    private SimpleSoundInstance sound;

    public static final PrankOverlay INSTANCE = new PrankOverlay();

    private static final Logger LOGGER = LoggerFactory.getLogger(PrankOverlay.class);

    private long playbackStartedAt;

    private static final Identifier IMAGE = Identifier.parse("daamky:textures/pranks/noticed.png");

    private String variant;

    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:prank.noticed"));

    private Screen offerScreen;

    private static final Identifier[] VIDEO_PAGES = IntStream.range(0, 3)
        .mapToObj(var0 -> Identifier.parse("daamky:textures/pranks/tushonka/" + var0 + ".png"))
        .toArray(Identifier[]::new);

    private static final SoundEvent VIDEO_SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:prank.tushonka"));

    private final PrankVisibility timeline = new PrankVisibility();

    public void clear() {
        this.timeline.clear();
        this.playbackStartedAt = -1L;
        this.stopSound();
        Minecraft client = Minecraft.getInstance();
        if (this.offerScreen != null && client.gui.screen() == this.offerScreen) {
            client.gui.setScreen(null);
        }
        this.offerScreen = null;
    }

    private void stopSound() {
        if (this.sound != null) {
            Minecraft.getInstance().getSoundManager().stop(this.sound);
            this.sound = null;
        }
    }

    public void offer(String variant) {
        if (!UnhookState.isActive() && 
            this.offerScreen == null && 
            !this.timeline.active(now()) && 
            (variant.equals("noticed") || 
            variant.equals("tushonka"))) {
            Minecraft client = Minecraft.getInstance();
            if (client.isWindowActive() && client.gui.screen() == null) {
                String var3 = variant.equals("tushonka") ? "Тушоночка" : "Вас заметили";
                this.offerScreen = new ConfirmScreen(var3x -> {
                    client.gui.setScreen(null);
                    this.offerScreen = null;
                    if (var3x && !UnhookState.isActive()) {
                        this.variant = variant;
                        this.playbackStartedAt = -1L;
                        this.timeline.request(now());
                    }
                }, Component.literal("Показать пранк «" + var3 + "»?"), Component.literal("Видео/изображение со звуком на минуту. Esc закрывает показ."));
                client.gui.setScreen(this.offerScreen);
            }
        }
    }

    @Subscribe
    public void shutdown(ShutdownEvent event) {
        this.clear();
    }

    public void start() {
        this.offer("noticed");
    }

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    @Subscribe(priority = -2000)
    public void render(FinalGuiRenderEvent event) {
        if (UnhookState.isActive()) {
            this.clear();
        } else {
            Minecraft client = event.getClient();
            if (!this.timeline.visible(now(), client.isWindowActive())) {
                this.stopSound();
            } else {
                GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                try {
                    if (this.playbackStartedAt < 0L) {
                        this.playbackStartedAt = now();
                    }
                    Identifier identifier = IMAGE;
                    float var7 = 0.0F;
                    float var8 = 1.0F;
                    float var9 = 0.0F;
                    float var10 = 1.0F;
                    if (this.variant.equals("tushonka")) {
                        int var11 = Math.min(184, (int) ((now() - this.playbackStartedAt) % 12630L * 15L / 1000L));
                        identifier = VIDEO_PAGES[var11 / 64];
                        int var12 = var11 % 64;
                        var7 = var12 % 8 / 8.0F;
                        var8 = var7 + 0.125F;
                        var9 = var12 / 8 / 8.0F;
                        var10 = var9 + 0.125F;
                    }
                    TextureSetup textureSetup = ManagedTexture.load(identifier).textureSetup();
                    guiGraphicsExtractor.fill(0, 0, guiScaledWidth, guiScaledHeight, -16777216);
                    guiGraphicsExtractor.blit(
                        textureSetup.texure0(), 
                        textureSetup.sampler0(), 
                        0, 
                        0, 
                        guiScaledWidth, 
                        guiScaledHeight, 
                        var7, 
                        var8, 
                        var9, 
                        var10);
                    if (this.sound == null) {
                        this.sound = SimpleSoundInstance.forUI(this.variant.equals("tushonka") ? VIDEO_SOUND : SOUND, 1.0F, 0.6F);
                        client.getSoundManager().play(this.sound);
                        LOGGER.info("Screen prank displayed; the 60-second deadline stops image and audio");
                    }
                } catch (LinkageError | RuntimeException failure) {
                    this.clear();
                    LOGGER.warn("Screen prank cancelled after a rendering/audio failure", failure);
                }
            }
        }
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        if (UnhookState.isActive()) {
            this.clear();
        } else {
            if (this.sound != null && (!this.timeline.active(now()) || !event.getClient().isWindowActive())) {
                this.stopSound();
            }
        }
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.clear();
    }

    @Subscribe
    public void reload(ResourceReloadEvent event) {
        this.clear();
    }

    @Subscribe
    public void keyboard(KeyboardInputEvent event) {
        if (event.getAction() == 1 && event.getKey() == 256) {
            this.clear();
        }
    }

    private PrankOverlay() {
        this.variant = "noticed";
        this.playbackStartedAt = -1L;
    }
}
