package klodovka.klaifmvp.automation;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

public final class RoleFinder {

    private static final Pattern FORMATTING_CODE = Pattern.compile("(?i)§[0-9A-FK-ORX]");

    private static final Pattern ROLE = Pattern.compile("(?<![\\p{L}\\p{N}])(?:admin(?:istrator)?|moderator|mod|staff|helper|curator|админ(?:истратор)?|модер(?:атор)?|хелпер|куратор|персонал|стаж[её]р)(?![\\p{L}\\p{N}])", 66);

    public static Optional<String> find(Minecraft client, LocalPlayer player) {
        if (client != null && player != null && client.getConnection() != null) {
            for (PlayerInfo playerInfo : client.getConnection().getOnlinePlayers()) {
                if (!player.getUUID().equals(playerInfo.getProfile().id()) && containsRole(roleText(playerInfo))) {
                    String var4 = playerInfo.getProfile().name();
                    if (var4 != null) {
                        return Optional.of(var4);
                    }
                }
            }
            if (client.level != null) {
                for (Player player2 : client.level.players()) {
                    if (player2 != player && 
                        !player.getUUID()
                        .equals(player2.getUUID()) && 
                        containsRole(roleText(player2.getDisplayName(), player2.getTeam()))) {
                        String var7 = player2.getGameProfile().name();
                        if (var7 != null) {
                            return Optional.of(var7);
                        }
                    }
                }
            }
            return Optional.empty();
        } else {
            return Optional.empty();
        }
    }

    private static String roleText(Component text, PlayerTeam playerTeam) {
        StringBuilder textBuilder = new StringBuilder();
        append(textBuilder, text);
        if (playerTeam != null) {
            append(textBuilder, playerTeam.getPlayerPrefix());
            append(textBuilder, playerTeam.getPlayerSuffix());
            textBuilder.append(' ').append(playerTeam.getName());
        }
        return textBuilder.toString();
    }

    private static String roleText(PlayerInfo playerInfo) {
        return roleText(playerInfo.getTabListDisplayName(), playerInfo.getTeam());
    }

    public static boolean containsRole(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = Normalizer.normalize(var0, Form.NFKC);
            var1 = FORMATTING_CODE.matcher(var1).replaceAll("");
            var1 = var1.toLowerCase(Locale.ROOT);
            return ROLE.matcher(var1).find();
        } else {
            return false;
        }
    }

    private static void append(StringBuilder textBuilder, Component text) {
        if (text != null) {
            textBuilder.append(' ').append(text.getString());
        }
    }

    private RoleFinder() {
    }
}
