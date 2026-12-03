package klodovka.klaifmvp.automation.mining;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.server.ServerProfile;

public final class MineServerAdapters {

    private static final MineServerAdapter GENERIC = new GenericMiningAdapter();

    private static final MineServerAdapter FUNTIME = new FunTimeMiningAdapter();

    public static MineServerAdapter forProfile(ServerProfile serverProfile) {
        return serverProfile == ServerProfile.FUNTIME ? FUNTIME : GENERIC;
    }

    private static int parseSeconds(Matcher matcher) {
        return Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
    }

    private MineServerAdapters() {
    }

    private static String normalize(String var0) {
        return var0 == null ? "" : Normalizer.normalize(var0, Form.NFKC).replaceAll("(?i)§[0-9A-FK-ORX]", "").trim();
    }

    public static MineServerAdapter resolve(String var0, ServerProfile serverProfile) {
        String var2 = var0 == null ? "auto" : var0.trim().toLowerCase(Locale.ROOT);
        if ("generic".equals(var2) || "holyworld".equals(var2) || "none".equals(var2)) {
            return GENERIC;
        } else if ("funtime".equals(var2)) {
            return FUNTIME;
        } else {
            return serverProfile == ServerProfile.FUNTIME ? FUNTIME : GENERIC;
        }
    }

    private static boolean safeArgument(String var0) {
        return var0.length() <= 32 && var0.matches("[A-Za-z0-9_.:-]+");
    }

    static final class FunTimeMiningAdapter extends GenericMiningAdapter {

        private static final Pattern NEXT = Pattern.compile("(?iu)следующая\\s*:\\s*(.+)");

        private static final Pattern TIMER = Pattern.compile("(?<!\\d)(\\d{1,3}):([0-5]\\d)(?!\\d)");

        private FunTimeMiningAdapter() {
        }

        @Override
        public Optional<String> warpMineCommand() {
            return Optional.of("warp mine");
        }

        @Override
        public Optional<MineTimer> parseMineTimer(List<String> list, long startedAtMillis) {
            if (list != null && list.size() >= 4) {
                for (int index = 0; index <= list.size() - 4; index++) {
                    String var5 = MineServerAdapters.normalize((String) list.get(index)).toLowerCase(Locale.ROOT);
                    String var6 = MineServerAdapters.normalize((String) list.get(index + 1));
                    String var7 = MineServerAdapters.normalize((String) list.get(index + 2)).toLowerCase(Locale.ROOT);
                    String var8 = MineServerAdapters.normalize((String) list.get(index + 3));
                    Matcher matcher = NEXT.matcher(var6);
                    Matcher matcher2 = TIMER.matcher(var8);
                    if ((var5.contains("авто-шахта") || 
                        var5.contains("авто шахта")) && 
                        matcher.find() && 
                        var7.contains("обновление через") && 
                        matcher2.matches()) {
                        return Optional.of(new MineTimer(matcher.group(1)
                            .trim(), MineServerAdapters.parseSeconds(matcher2), startedAtMillis));
                    }
                }
                return Optional.empty();
            } else {
                return Optional.empty();
            }
        }

        @Override
        public Optional<String> randomTeleportCommand(String var1) {
            return "Big".equalsIgnoreCase(var1) ? Optional.of("rtp far") : Optional.of("rtp");
        }

        @Override
        public Optional<String> anarchyCommand(int var1) {
            return var1 > 0 ? Optional.of("an " + var1) : Optional.empty();
        }

        @Override
        public Optional<String> homeCommand(String var1) {
            if (var1 != null && !var1.isBlank()) {
                String var2 = var1.trim();
                return MineServerAdapters.safeArgument(var2) ? Optional.of("home " + var2) : Optional.empty();
            } else {
                return Optional.of("home");
            }
        }
    }

    static class GenericMiningAdapter implements MineServerAdapter {

        private static final Pattern TIMER = Pattern.compile("(?<!\\d)(\\d{1,3}):([0-5]\\d)(?!\\d)");

        private static final Pattern NEXT = Pattern.compile("(?i)(?:next(?:\\s+mine)?|type)\\s*:\\s*(.+)");

        private GenericMiningAdapter() {
        }

        @Override
        public Optional<MineTimer> parseMineTimer(List<String> list, long startedAtMillis) {
            if (list != null && !list.isEmpty()) {
                String nextType = null;
                Integer initialSeconds = null;
                for (String var7 : list) {
                    String var8 = MineServerAdapters.normalize(var7);
                    Matcher matcher = NEXT.matcher(var8);
                    if (matcher.find()) {
                        nextType = matcher.group(1).trim();
                    }
                    Matcher matcher2 = TIMER.matcher(var8);
                    if (matcher2.find()) {
                        initialSeconds = MineServerAdapters.parseSeconds(matcher2);
                    }
                }
                return nextType != null && 
                    initialSeconds != null ? Optional.of(new MineTimer(nextType, initialSeconds, startedAtMillis)) : Optional.empty();
            } else {
                return Optional.empty();
            }
        }
    }
}
