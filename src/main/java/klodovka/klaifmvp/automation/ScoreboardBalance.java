package klodovka.klaifmvp.automation;

import java.util.OptionalLong;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class ScoreboardBalance {

    private static final String[] LABELS = new String[] { "balance", "money", "coins", "баланс", "монет" };

    public static OptionalLong read(LocalPlayer player) {
        if (player == null) {
            return OptionalLong.empty();
        } else {
            Scoreboard scoreboard = player.level().getScoreboard();
            Objective displayObjective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
            if (displayObjective == null) {
                return OptionalLong.empty();
            } else {
                for (PlayerScoreEntry playerScoreEntry : scoreboard.listPlayerScores(displayObjective)) {
                    if (!playerScoreEntry.isHidden()) {
                        Object var5 = playerScoreEntry.display() == null ? Component.literal(playerScoreEntry.owner()) : playerScoreEntry.display();
                        PlayerTeam playersTeam = scoreboard.getPlayersTeam(playerScoreEntry.owner());
                        String string = PlayerTeam.formatNameForTeam(playersTeam, (Component) var5).getString();
                        if (ServerAmounts.containsAny(string, LABELS)) {
                            OptionalLong optionalLong = ServerAmounts.amountNearAnyLabel(string, LABELS);
                            if (optionalLong.isEmpty()) {
                                optionalLong = ServerAmounts.largestAmount(string);
                            }
                            if (optionalLong.isPresent()) {
                                return optionalLong;
                            }
                        }
                    }
                }
                return OptionalLong.empty();
            }
        }
    }

    private ScoreboardBalance() {
    }
}
