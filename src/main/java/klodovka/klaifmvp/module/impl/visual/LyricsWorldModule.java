package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ShutdownEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.music.SpotifyLyricsClient;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import net.minecraft.client.Minecraft;

public final class LyricsWorldModule extends Module {

    public final NumberSetting size;

    public final ModeSetting colorMode = this.register(SyncedColor.setting().configKey("lyricsworld.colorMode"));

    public final ButtonSetting importLyrics;

    public final ColorSetting color = this.register(new ColorSetting("Color", -724481).visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));

    public final ButtonSetting reconnect;

    public final BooleanSetting throughWalls;

    public final NumberSetting distance = this.register(new NumberSetting("Distance", 5.0, 2.0, 12.0, 0.5, " blocks"));

    public final NumberSetting offset;

    public final NumberSetting glow;

    private SpotifyLyricsClient spotify;

    public final NumberSetting linger;

    public final NumberSetting depth;

    public SpotifyLyricsClient spotify() {
        return this.spotify;
    }

    @Subscribe
    public void shutdown(ShutdownEvent event) {
        this.onDisable();
    }

    public LyricsWorldModule() {
        super("LyricsWorld", "Animated music lyrics in the world", ModuleCategory.VISUAL, -1);
        this.size = this.register(new NumberSetting("Text Size", 1.0, 0.4, 2.5, 0.1, ""));
        this.depth = this.register(new NumberSetting("Text Depth", 0.2, 0.05, 0.5, 0.025, " blocks"));
        this.glow = this.register(new NumberSetting("Glow", 0.8, 0.0, 2.0, 0.1, ""));
        this.linger = this.register(new NumberSetting("Trail Lifetime", 3.0, 1.0, 6.0, 0.25, " s"));
        this.offset = this.register(new NumberSetting("Sync Offset", 0.0, -5000.0, 5000.0, 50.0, " ms"));
        this.throughWalls = this.register(new BooleanSetting("Through Walls", false));
        this.reconnect = this.register(new ButtonSetting("Media player", "Reconnect", () -> {
            if (this.spotify != null) {
                this.spotify.reconnect();
            }
        }));
        this.importLyrics = this.register(new ButtonSetting("LRC / TXT", "Import clipboard", () -> {
            if (this.spotify != null) {
                this.spotify.importLyrics(Minecraft.getInstance().keyboardHandler.getClipboard());
            }
        }));
    }

    public int resolvedColor() {
        return SyncedColor.resolve(this.colorMode, this.color);
    }

    @Override
    public void onDisable() {
        if (this.spotify != null) {
            this.spotify.close();
            this.spotify = null;
        }
    }

    @Override
    public void onEnable() {
        this.spotify = new SpotifyLyricsClient();
        this.spotify.start();
    }

    public static LyricsWorldModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(LyricsWorldModule.class);
    }
}
