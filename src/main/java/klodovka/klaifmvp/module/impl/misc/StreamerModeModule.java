package klodovka.klaifmvp.module.impl.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;

public final class StreamerModeModule extends Module {

    public final BooleanSetting hideGrief;

    private volatile String originalDonate;

    private static final Pattern DONATE = Pattern.compile("(?iu)(?:донат|ранг)\\s*[:：]\\s*(.+)$");

    public final BooleanSetting hideKillsDeaths;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "ReallyWorld", "ReallyWorld", "Funtime"));

    private static final Pattern GRIEF = Pattern.compile("(?iu)(гриф\\s*#?\\s*\\d+)");

    private volatile String originalClan;

    public final BooleanSetting hideServer;

    private static StreamerModeModule instance;

    public final BooleanSetting hideDonate = this.register(new BooleanSetting("Hide donate", true));

    public final BooleanSetting hideClan;

    private static final Pattern KILLS_DEATHS = Pattern.compile("(?iu)у\\s*/\\s*с\\s*[:：]?\\s*(\\d+\\s*/\\s*\\d+)");

    public final ModeSetting donate = this.register(new ModeSetting(
        "Donate", 
        "ADMIN", 
        "D.HELPER", 
        "HELPER", 
        "ML.MODER", 
        "MODER", 
        "MODER+", 
        "ST.MODER", 
        "GL.MODER", 
        "ML.ADMIN", 
        "ADMIN", 
        "MEDIA", 
        "YT"));

    private static final Pattern CLAN = Pattern.compile("(?iu)клан\\s*[:：]\\s*(.+)$");

    private static final Pattern SERVER = Pattern.compile("(?iu)((?:mc\\.)?reallyworld\\.(?:ru|net)|mc\\.reallyworld\\.me)");

    public static Component filterOwnChat(Component text) {
        StreamerModeModule streamerModeModule = getInstance();
        if (streamerModeModule != null && streamerModeModule.active() && text != null) {
            Minecraft client = Minecraft.getInstance();
            return client.player != null && 
                containsIgnoreCase(text.getString(), client.player.getGameProfile()
                .name()) ? streamerModeModule.filterIdentity(text, client.player.getGameProfile()
                .name()) : text;
        } else {
            return text;
        }
    }

    private static Style styleAt(List<Segment> segments, int var1) {
        for (Segment segment : segments) {
            if (var1 >= segment.start && var1 < segment.end) {
                return segment.style;
            }
        }
        return Style.EMPTY;
    }

    public static boolean replacesOwnDonate() {
        StreamerModeModule streamerModeModule = getInstance();
        return streamerModeModule != null && streamerModeModule.active() && streamerModeModule.hideDonate.getValue();
    }

    private void remember(Component text, Pattern pattern, boolean var3) {
        Matcher matcher = pattern.matcher(text.getString());
        if (matcher.find()) {
            String originalDonate = matcher.group(1).trim();
            if (!originalDonate.isEmpty() && !originalDonate.equalsIgnoreCase("бурмалда")) {
                if (var3) {
                    this.originalDonate = originalDonate;
                } else {
                    this.originalClan = originalDonate;
                }
            }
        }
    }

    private static void appendReplacement(MutableComponent text, List<Segment> segments, String var2, int var3, int var4, Integer var5) {
        int var6 = Math.max(1, var4 - var3);
        for (int index = 0; index < var2.length(); index++) {
            int var8 = var3 + Math.min(var6 - 1, index * var6 / Math.max(1, var2.length()));
            Style style = styleAt(segments, var8);
            text.append(Component.literal(String.valueOf(var2.charAt(index)))
                .withStyle(var5 == null ? style : style.withColor(TextColor.fromRgb(var5))));
        }
    }

    public StreamerModeModule() {
        super("StreamerMode", "Hides personal data in scoreboard and chat", ModuleCategory.MISC, -1);
        this.hideGrief = this.register(new BooleanSetting("Hide grief", true));
        this.hideKillsDeaths = this.register(new BooleanSetting("Hide kills/deaths", true));
        this.hideClan = this.register(new BooleanSetting("Hide clan", true));
        this.hideServer = this.register(new BooleanSetting("Hide ReallyWorld.ru", true));
        instance = this;
    }

    public static boolean replacesOwnClan() {
        StreamerModeModule streamerModeModule = getInstance();
        return streamerModeModule != null && streamerModeModule.active() && streamerModeModule.hideClan.getValue();
    }

    private static Pattern literal(String var0) {
        return Pattern.compile("(?iu)(" + Pattern.quote(var0) + ")");
    }

    public static String selectedDonateName() {
        StreamerModeModule streamerModeModule = getInstance();
        return streamerModeModule == null ? "ADMIN" : Rank.byName(streamerModeModule.donate.getValue()).name();
    }

    private static void appendRange(MutableComponent text, List<Segment> segments, int var2, int var3) {
        for (Segment segment : segments) {
            int var6 = Math.max(var2, segment.start);
            int var7 = Math.min(var3, segment.end);
            if (var6 < var7) {
                text.append(Component.literal(segment.value.substring(var6 - segment.start, var7 - segment.start))
                    .withStyle(segment.style));
            }
        }
    }

    private static List<Segment> segments(Component text) {
        ArrayList<Segment> segments = new ArrayList();
        int[] values = new int[] { 0 };
        text.visit((style, var3) -> {
            int start = values[0];
            values[0] += var3.length();
            segments.add(new Segment(start, values[0], var3, style));
            return Optional.empty();
        }, Style.EMPTY);
        return segments;
    }

    public static String filterOwnTag(Player player, String var1) {
        StreamerModeModule streamerModeModule = getInstance();
        if (streamerModeModule != null && streamerModeModule.active() && var1 != null && player != null) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != player) {
                return var1;
            } else {
                String var4 = var1;
                if (streamerModeModule.hideDonate.getValue()) {
                    Rank rank = Rank.byName(streamerModeModule.donate.getValue());
                    if (streamerModeModule.originalDonate != null && !streamerModeModule.originalDonate.isEmpty()) {
                        var4 = var1.replaceAll("(?iu)" + Pattern.quote(streamerModeModule.originalDonate), String.valueOf(rank.symbol()));
                    }
                }
                if (streamerModeModule.hideClan.getValue() && 
                    streamerModeModule.originalClan != null && 
                    !streamerModeModule.originalClan.isEmpty()) {
                    var4 = var4.replaceAll("(?iu)" + Pattern.quote(streamerModeModule.originalClan), "бурмалда");
                }
                return var4;
            }
        } else {
            return var1;
        }
    }

    private boolean isReallyWorld() {
        return this.mode.is("ReallyWorld");
    }

    private static Component replace(Component text, Pattern pattern, String var2, Integer var3) {
        String string = text.getString();
        Matcher matcher = pattern.matcher(string);
        if (!matcher.find()) {
            return text;
        } else {
            int var6 = matcher.start(1);
            int var7 = matcher.end(1);
            while (var7 > var6 && Character.isWhitespace(string.charAt(var7 - 1))) {
                var7--;
            }
            var segments2 = segments(text);
            MutableComponent text2 = Component.empty();
            appendRange(text2, segments2, 0, var6);
            appendReplacement(text2, segments2, var2, var6, var7, var3);
            appendRange(text2, segments2, var7, string.length());
            return text2;
        }
    }

    private Component filterIdentity(Component text, String var2) {
        Component text2 = text;
        if (this.hideDonate.getValue() && this.originalDonate != null) {
            Rank rank = Rank.byName(this.donate.getValue());
            text2 = replace(text, literal(this.originalDonate), String.valueOf(rank.symbol()), 16777215);
            Pattern pattern = Pattern.compile("(?iu)(\\S+)\\s+(?=" + Pattern.quote(var2) + ")");
            text2 = replace(text2, pattern, String.valueOf(rank.symbol()), 16777215);
        }
        if (this.hideClan.getValue() && this.originalClan != null) {
            text2 = replace(text2, literal(this.originalClan), "бурмалда", 5636095);
        }
        return text2;
    }

    private static boolean containsIgnoreCase(String var0, String var1) {
        return var1 != null && !var1.isBlank() && var0.toLowerCase().contains(var1.toLowerCase());
    }

    private boolean active() {
        return this.isEnabled() && this.isReallyWorld();
    }

    public static Component filterOwnTag(Component text) {
        StreamerModeModule streamerModeModule = getInstance();
        if (streamerModeModule != null && streamerModeModule.active() && text != null) {
            Minecraft client = Minecraft.getInstance();
            return client.player != null ? streamerModeModule.filterIdentity(text, client.player.getGameProfile().name()) : text;
        } else {
            return text;
        }
    }

    public static Component filterScoreboard(Component text) {
        StreamerModeModule streamerModeModule = getInstance();
        if (streamerModeModule != null && streamerModeModule.isEnabled() && streamerModeModule.isReallyWorld() && text != null) {
            if (streamerModeModule.hideDonate.getValue()) {
                streamerModeModule.remember(text, DONATE, true);
                Rank rank = Rank.byName(streamerModeModule.donate.getValue());
                Component text2 = replace(text, DONATE, String.valueOf(rank.symbol()), 16777215);
                if (text2 != text) {
                    return text2;
                }
            }
            if (streamerModeModule.hideGrief.getValue()) {
                Component text3 = replace(text, GRIEF, "ГРИФ #DAAMKY", null);
                if (text3 != text) {
                    return text3;
                }
            }
            if (streamerModeModule.hideKillsDeaths.getValue()) {
                Component text4 = replace(text, KILLS_DEATHS, "6/7", null);
                if (text4 != text) {
                    return text4;
                }
            }
            if (streamerModeModule.hideClan.getValue()) {
                streamerModeModule.remember(text, CLAN, false);
                Component text5 = replace(text, CLAN, "бурмалда", 5636095);
                if (text5 != text) {
                    return text5;
                }
            }
            return streamerModeModule.hideServer.getValue() ? replace(text, SERVER, "daamkydlc.fun", null) : text;
        } else {
            return text;
        }
    }

    public static StreamerModeModule getInstance() {
        if (instance == null) {
            instance = ModuleManager.INSTANCE.getFeature(StreamerModeModule.class);
        }
        return instance;
    }

    record Rank(char symbol, String name) {

        private static final Rank[] VALUES = new Rank[] { 
            rank('ꕠ', "D.HELPER"), rank('ꔉ', "HELPER"), rank('ꔓ', "ML.MODER"), rank('ꔗ', "MODER"), rank('ꔡ', "MODER+"), rank('ꔥ', "ST.MODER"), rank('ꔩ', "GL.MODER"), rank('ꔳ', "ML.ADMIN"), 
            rank('ꔷ', "ADMIN"), rank('ꔁ', "MEDIA"), rank('ꔅ', "YT") };

        private static Rank rank(char symbol, String name) {
            return new Rank(symbol, name);
        }

        private static Rank byName(String var0) {
            for (Rank rank : VALUES) {
                if (rank.name.equals(var0)) {
                    return rank;
                }
            }
            return VALUES[8];
        }
    }

    record Segment(int start, int end, String value, Style style) {
    }
}
