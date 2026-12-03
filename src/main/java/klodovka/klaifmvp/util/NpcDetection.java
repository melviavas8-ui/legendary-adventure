package klodovka.klaifmvp.util;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class NpcDetection {

    private static final Pattern VALID_PLAYER_NAME = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");

    public static boolean isNpc(Player player, Set<UUID> uUIDs) {
        if (player == null) {
            return true;
        } else {
            Minecraft client = Minecraft.getInstance();
            if (player == client.player) {
                return false;
            } else if (player.hasCustomName()) {
                return true;
            } else {
                String var3 = player.getGameProfile().name();
                if (var3 == null || var3.isBlank()) {
                    return true;
                } else if (!VALID_PLAYER_NAME.matcher(var3).matches()) {
                    return true;
                } else {
                    String var4 = var3.toUpperCase(Locale.ROOT);
                    if (!var4.startsWith("CIT-") && 
                        !var4.equals("NPC") && 
                        !var4.startsWith("NPC_") && 
                        !var4.startsWith("NPC-") && 
                        !var4.startsWith("[ZNPC]")) {
                        if (player.getDisplayName() != null) {
                            String string = player.getDisplayName().getString();
                            if (string != null) {
                                String var6 = string.toUpperCase(Locale.ROOT);
                                if (var6.contains("[NPC]") || var6.contains("[ZNPC]")) {
                                    return true;
                                }
                            }
                        }
                        ClientPacketListener connection = client.getConnection();
                        if (uUIDs != null) {
                            if (!uUIDs.contains(player.getUUID())) {
                                return true;
                            }
                        } else if (connection != null) {
                            PlayerInfo playerInfo = connection.getPlayerInfo(player.getUUID());
                            if (playerInfo == null || !connection.getListedOnlinePlayers().contains(playerInfo)) {
                                return true;
                            }
                            boolean var7 = false;
                            for (PlayerInfo playerInfo2 : connection.getListedOnlinePlayers()) {
                                if (playerInfo2.getProfile().id().equals(player.getUUID())) {
                                    var7 = true;
                                    break;
                                }
                            }
                            if (!var7) {
                                return true;
                            }
                        }
                        if (connection != null) {
                            PlayerInfo playerInfo3 = connection.getPlayerInfo(player.getUUID());
                            if (playerInfo3 != null) {
                                if (!var3.equalsIgnoreCase(playerInfo3.getProfile().name())) {
                                    return true;
                                }
                                if (playerInfo3.getTabListDisplayName() != null) {
                                    String var14 = playerInfo3.getTabListDisplayName().getString().toUpperCase(Locale.ROOT);
                                    if (var14.contains("[NPC]") || var14.contains("[ZNPC]")) {
                                        return true;
                                    }
                                }
                            }
                        }
                        UUID uUID = player.getUUID();
                        if (uUID != null) {
                            int var15 = uUID.version();
                            if (var15 != 4 && var15 != 3) {
                                return true;
                            }
                        }
                        return false;
                    } else {
                        return true;
                    }
                }
            }
        }
    }

    public static boolean isNpc(Player player) {
        return isNpc(player, null);
    }

    public static boolean isNpc(Entity entity) {
        return entity instanceof Player player ? isNpc(player) : false;
    }

    private NpcDetection() {
    }
}
