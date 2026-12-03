package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.EntityRenderGeometry;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.world.PlayerBoxGeometry;
import klodovka.klaifmvp.render.world.PlayerBoxRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class BoxModule extends Module implements MinecraftAccess {

    public final BooleanSetting self;

    public static final String LINE = "Линия";

    public final BooleanSetting throughWalls;

    public static final String DASHED = "Пунктир";

    private final PlayerBoxGeometry geometry;

    public final ModeSetting mode = this.register(new ModeSetting("Вид", "Линия", "Линия", "Углы", "Пунктир"));

    public static final String CORNERS = "Углы";

    public final BooleanSetting fill = this.register(new BooleanSetting("Заполнение", false));

    public boolean shouldRender(Player player) {
        return player.isAlive() && 
            !player.isSpectator() && 
            (player != mc.player || 
            this.self.getValue() && 
            !mc.options.getCameraType()
            .isFirstPerson());
    }

    public static AABB interpolatedHitbox(Player player, float var1) {
        return EntityRenderGeometry.box(player).move(player.getPosition(var1).subtract(player.position()));
    }

    @Subscribe
    public void onReload(ResourceReloadEvent event) {
        this.clear();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    private void clear() {
        this.geometry.clear();
    }

    public BoxModule() {
        super("Box", "Отображает хитбоксы игроков", ModuleCategory.VISUAL, -1);
        this.throughWalls = this.register(new BooleanSetting("Через стены", true));
        this.self = this.register(new BooleanSetting("Себя", false));
        this.geometry = new PlayerBoxGeometry();
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    public void renderWorld(PlayerBoxRenderer playerBoxRenderer, float var2) {
        this.geometry.clear();
        if (this.isEnabled() && mc.player != null && mc.level != null && this.screen() == null && !ClickGuiManager.isOpen()) {
            int accent = AccentColors.getAccent();
            for (Player player : mc.level.players()) {
                if (this.shouldRender(player) && VisibilityVolumes.visible(interpolatedHitbox(player, var2).inflate(0.1))) {
                    int var6 = FriendManager.INSTANCE.isFriend(player.getGameProfile().name()) ? -11141291 : accent;
                    this.geometry.add(interpolatedHitbox(player, var2), var6, this.mode.getValue(), this.fill.getValue());
                }
            }
            playerBoxRenderer.render(this.geometry, this.throughWalls.getValue());
        }
    }

    public static BoxModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(BoxModule.class);
    }
}
