package klodovka.klaifmvp.module.impl.player;

import java.util.List;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;

public final class NoPushModule extends Module {

    public final MultiSelectSetting mode = this.register(new MultiSelectSetting(
        "Mode", 
        List.of("Entity", "Blocks", "Water", "Fishing Hook"), 
        "Entity", 
        "Blocks", 
        "Water", 
        "Fishing Hook"));

    public static boolean shouldCancelFishingHookPull(FishingHook fishingHook, Entity entity) {
        NoPushModule enabled = getEnabled();
        if (enabled != null && enabled.mode.isSelected("Fishing Hook")) {
            Player player = localPlayer();
            return player != null && entity == player && fishingHook != null && fishingHook.getOwner() != player;
        } else {
            return false;
        }
    }

    private static Player localPlayer() {
        return Minecraft.getInstance().player;
    }

    public static boolean shouldCancelClosestSpacePush(LocalPlayer player) {
        NoPushModule enabled = getEnabled();
        if (enabled != null && enabled.mode.isSelected("Blocks")) {
            Player player2 = localPlayer();
            return player2 != null && player == player2;
        } else {
            return false;
        }
    }

    public NoPushModule() {
        super("NoPush", "Prevents the player from being pushed", ModuleCategory.PLAYER, -1);
    }

    public static NoPushModule getInstance() {
        return ModuleManager.INSTANCE.getFeature(NoPushModule.class);
    }

    public static NoPushModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(NoPushModule.class);
    }

    public static boolean shouldCancelEntityPush(Entity entity, Entity entity2) {
        NoPushModule enabled = getEnabled();
        if (enabled != null && enabled.mode.isSelected("Entity")) {
            Player player = localPlayer();
            return player != null && entity == player && entity2 != player;
        } else {
            return false;
        }
    }

    public static boolean shouldCancelFluidPush(Player player) {
        NoPushModule enabled = getEnabled();
        if (enabled != null && enabled.mode.isSelected("Water")) {
            Player player2 = localPlayer();
            return player2 != null && player == player2;
        } else {
            return false;
        }
    }
}
