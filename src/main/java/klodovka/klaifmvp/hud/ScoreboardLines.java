package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.module.impl.misc.StreamerModeModule;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class ScoreboardLines {

    public static final Comparator<PlayerScoreEntry> DISPLAY_ORDER = Comparator.comparing(PlayerScoreEntry::value)
        .reversed()
        .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    public static boolean isPadding(int var0) {
        return Character.isWhitespace(var0) || Character.isSpaceChar(var0) || Character.getType(var0) == 16;
    }

    public static Component displayText(Component text) {
        return NameProtection.protect(StreamerModeModule.filterScoreboard(text));
    }

    public static List<Line> collect(Objective objective, Font font) {
        Scoreboard scoreboard = objective.getScoreboard();
        NumberFormat numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        ArrayList<Line> lines = new ArrayList();
        scoreboard.listPlayerScores(objective)
            .stream()
            .filter(playerScoreEntry -> !playerScoreEntry.isHidden())
            .sorted(DISPLAY_ORDER)
            .limit(15L)
            .forEach(playerScoreEntry2 -> {
            PlayerTeam playersTeam = scoreboard.getPlayersTeam(playerScoreEntry2.owner());
            Component text = displayText(PlayerTeam.formatNameForTeam(playersTeam, playerScoreEntry2.ownerName()));
            boolean serverFooter = isServerFooter(text.getString());
            if (serverFooter) {
                text = trimComponent(stripNegativeSpacing(text, font));
            }
            lines.add(new Line(text, displayText(playerScoreEntry2.formatValue(numberFormat)), serverFooter));
        });
        return lines;
    }

    public static Component stripNegativeSpacing(Component text, Font font) {
        MutableComponent text2 = Component.empty();
        boolean[] values = new boolean[] { false };
        text.visit((style, var4) -> {
            StringBuilder textBuilder = new StringBuilder();
            var4.codePoints().forEach(var4x -> {
                String var5x = new String(Character.toChars(var4x));
                if (Character.getType(var4x) == 18 && font.width(Component.literal(var5x).withStyle(style)) < 0) {
                    values[0] = true;
                } else {
                    textBuilder.append(var5x);
                }
            });
            if (!textBuilder.isEmpty()) {
                text2.append(Component.literal(textBuilder.toString()).withStyle(style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return (Component) (values[0] ? text2 : text);
    }

    private ScoreboardLines() {
    }

    public static Component trimComponent(Component text) {
        String string = text.getString();
        int var2 = 0;
        while (var2 < string.length()) {
            int var3 = string.codePointAt(var2);
            if (!isPadding(var3)) {
                break;
            }
            var2 += Character.charCount(var3);
        }
        int var11 = string.length();
        while (var11 > var2) {
            int var4 = string.codePointBefore(var11);
            if (!isPadding(var4)) {
                break;
            }
            var11 -= Character.charCount(var4);
        }
        if (var2 == 0 && var11 == string.length()) {
            return text;
        } else if (var2 >= var11) {
            return Component.empty();
        } else {
            ArrayList<Segment> segments = new ArrayList();
            int[] values = new int[] { 0 };
            text.visit((style, var3x) -> {
                int start = values[0];
                values[0] += var3x.length();
                segments.add(new Segment(start, values[0], var3x, style));
                return Optional.empty();
            }, Style.EMPTY);
            MutableComponent text2 = Component.empty();
            for (Segment segment : segments) {
                int var9 = Math.max(var2, segment.start);
                int var10 = Math.min(var11, segment.end);
                if (var9 < var10) {
                    text2.append(Component.literal(segment.value.substring(var9 - segment.start, var10 - segment.start))
                        .withStyle(segment.style));
                }
            }
            return text2;
        }
    }

    public static boolean isServerFooter(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isEmpty()) {
            return false;
        } else if (!var1.contains(":") && !var1.contains("：")) {
            String var2 = var1.toLowerCase(Locale.ROOT);
            if (var2.contains("ник") || var2.contains("nick")) {
                return false;
            } else {
                return !var2.contains("дуолайт") && 
                    !var2.contains("duolight") && 
                    !var2.contains("дуоайт") && 
                    !var2.contains("duoлайт") ? var2.contains("reallyworld") || 
                    var2.contains("daamkydlc") || 
                    var2.contains("funtime") || 
                    var2.contains("holyworld") || 
                    var2.startsWith("mc.") || 
                    var2.endsWith(".ru") || 
                    var2.endsWith(".net") || 
                    var2.endsWith(".su") || 
                    var2.endsWith(".com") || 
                    var2.endsWith(".fun") : true;
            }
        } else {
            return false;
        }
    }

    public record Line(Component name, Component score, boolean footer) {
    }

    record Segment(int start, int end, String value, Style style) {
    }
}
