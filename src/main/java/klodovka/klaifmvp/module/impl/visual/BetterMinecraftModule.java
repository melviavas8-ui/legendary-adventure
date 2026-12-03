package klodovka.klaifmvp.module.impl.visual;

import com.mojang.authlib.GameProfile;
import java.util.List;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;

public final class BetterMinecraftModule extends Module {

    public static final String REMOVE_SPAM = "Убрать спам";

    public static final String INVSEE = "/invsee в чате";

    public static final String INVENTORY = "Открытие инвентаря";

    private static final int FRIEND_ROW_COLOR = -2142254984;

    private static final int SELF_ROW_COLOR = -2141271822;

    public final MultiSelectSetting chat;

    public final MultiSelectSetting animate = this.register(new MultiSelectSetting(
        "Анимировать", 
        List.of("Сообщения в чат", "Открытие таба", "Открытие чата", "Открытие инвентаря"), 
        "Сообщения в чат", 
        "Открытие таба", 
        "Открытие чата", 
        "Открытие инвентаря"));

    public final BooleanSetting tabHighlight;

    public static final String HEADS = "Отображать головы";

    public static final String MESSAGES = "Сообщения в чат";

    public static final String TAB = "Открытие таба";

    public static final String CHAT = "Открытие чата";

    public static boolean shows(String var0) {
        BetterMinecraftModule enabled = ModuleManager.INSTANCE.getEnabled(BetterMinecraftModule.class);
        return enabled != null && enabled.chat.isSelected(var0);
    }

    @Override
    public void onDisable() {
        refreshChat();
    }

    @Override
    public void onStateChanged() {
        super.onStateChanged();
        refreshChat();
    }

    public BetterMinecraftModule() {
        super("BetterMinecraft", "Анимации интерфейса, головы игроков и быстрый /invsee", ModuleCategory.VISUAL, -1);
        this.chat = this.register(new MultiSelectSetting(
            "Чат", 
            List.of("Отображать головы", "/invsee в чате", "Убрать спам"), 
            "Отображать головы", 
            "/invsee в чате", 
            "Убрать спам"));
        this.tabHighlight = this.register(new BooleanSetting("Подсветка в табе", true));
    }

    public static boolean animates(String var0) {
        BetterMinecraftModule enabled = ModuleManager.INSTANCE.getEnabled(BetterMinecraftModule.class);
        return enabled != null && enabled.animate.isSelected(var0);
    }

    @Override
    public void onEnable() {
        refreshChat();
    }

    private static void refreshChat() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui != null && client.level != null) {
            client.gui.hud.getChat().rescaleChat();
        }
    }

    public static int tabRowBackground(PlayerInfo playerInfo, int var1) {
        BetterMinecraftModule enabled = ModuleManager.INSTANCE.getEnabled(BetterMinecraftModule.class);
        if (enabled != null && enabled.tabHighlight.getValue() && playerInfo != null) {
            LocalPlayer player = Minecraft.getInstance().player;
            GameProfile profile = playerInfo.getProfile();
            if (player != null && player.getUUID().equals(profile.id())) {
                return -2141271822;
            } else {
                return FriendManager.INSTANCE.isFriend(profile.name()) ? -2142254984 : var1;
            }
        } else {
            return var1;
        }
    }
}
