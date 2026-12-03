package klodovka.klaifmvp.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DuelSequence {

    private final List<String> sent = new ArrayList<>();

    private long counterAt;

    private int currentPlayerIndex;

    private long retryAt;

    private static final Pattern NUMBER = Pattern.compile("(\\d[\\d\\s.,]*)");

    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");

    private String lastDuelTarget;

    private boolean duelMenuOpen;

    public void reset(long retryAt) {
        this.sent.clear();
        this.currentPlayerIndex = 0;
        this.lastDuelTarget = null;
        this.duelMenuOpen = false;
        this.counterAt = this.retryAt = retryAt;
    }

    public void beginStakeCheck() {
    }

    public void confirmStake(String var1, long var2) {
    }

    public void observeDuelMenu(boolean duelMenuOpen, long counterAt) {
        if (this.duelMenuOpen && !duelMenuOpen) {
            this.counterAt = counterAt;
        }
        this.duelMenuOpen = duelMenuOpen;
    }

    public String retryStake(long retryAt) {
        if (this.lastDuelTarget != null && retryAt - this.retryAt >= 250L) {
            this.counterAt = this.retryAt = retryAt;
            return this.lastDuelTarget;
        } else {
            return null;
        }
    }

    public boolean shouldRetryStake(boolean var1, long var2, long var4) {
        return var1 && var2 >= 0L && this.lastDuelTarget != null && var4 != var2;
    }

    public static String command(String var0, boolean var1, long var2) {
        return "duel " + var0 + (var1 ? " " + var2 : "");
    }

    public String nextPlayer(List<String> list, String var2, long counterAt) {
        if (this.duelMenuOpen) {
            return null;
        } else {
            if (counterAt - this.counterAt >= 800L * list.size()) {
                this.sent.clear();
                this.currentPlayerIndex = 0;
                this.counterAt = counterAt;
            }
            if (!list.isEmpty() && counterAt - this.counterAt >= 1000L) {
                if (this.currentPlayerIndex >= list.size()) {
                    this.currentPlayerIndex = 0;
                }
                String lastDuelTarget = (String) list.get(this.currentPlayerIndex++);
                this.counterAt = counterAt;
                if (!this.sent.contains(lastDuelTarget) && !lastDuelTarget.equals(var2)) {
                    this.sent.add(lastDuelTarget);
                    this.lastDuelTarget = lastDuelTarget;
                    return lastDuelTarget;
                } else {
                    return null;
                }
            } else {
                return null;
            }
        }
    }

    public static Long parseAmount(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = var0.strip().replaceAll("[\\s\\u00a0\\u202f]", "");
            if (!var1.matches("[0-9]+")) {
                return null;
            } else {
                try {
                    return Long.parseLong(var1);
                } catch (NumberFormatException failure) {
                    return null;
                }
            }
        }
    }

    public boolean canClick(long var1) {
        return var1 - this.counterAt >= 150L;
    }

    public void clicked(long counterAt) {
        this.counterAt = counterAt;
    }

    public static MenuKind menuKind(String var0) {
        String var1 = FORMATTING.matcher(var0).replaceAll("");
        if (var1.contains("Выбор набора")) {
            return MenuKind.KITS;
        } else {
            return var1.contains("Настройка поединка") ? MenuKind.CONFIRMATION : MenuKind.NONE;
        }
    }

    public static long extractStake(List<String> list) {
        for (String var2 : list) {
            String var3 = FORMATTING.matcher(var2).replaceAll("");
            if (var3.toLowerCase(Locale.ROOT).contains("ставка")) {
                Matcher matcher = Pattern.compile("(?i)(\\d+(?:[.,]\\d+)?)\\s*[kк]").matcher(var3);
                if (matcher.find()) {
                    try {
                        return Math.round(Double.parseDouble(matcher.group(1).replace(',', '.')) * 1000.0);
                    } catch (NumberFormatException failure) {
                        return 0L;
                    }
                }
                Matcher matcher2 = NUMBER.matcher(var3);
                Long var6 = null;
                while (matcher2.find()) {
                    try {
                        var6 = Long.parseLong(matcher2.group(1).replaceAll("[\\s\\u00a0\\u202f.,]", ""));
                    } catch (NumberFormatException failure2) {
                        return 0L;
                    }
                }
                if (var6 != null) {
                    return var6;
                }
            }
        }
        return 0L;
    }

    public static boolean shouldStop(String var0) {
        String var1 = var0.toLowerCase(Locale.ROOT);
        return var1.contains("начало поединка через") || 
            var1.contains("во время поединка") && 
            (var1.contains("запрещено использовать команды") || 
            var1.contains("нельзя использовать команды"));
    }

    public static enum Kit {

        Shield,
        Spikes,
        Bow,
        Totems,
        NoDebuff,
        Ball,
        Classic,
        CheatParadise,
        Netherite
    }

    public static enum MenuKind {

        NONE, KITS, CONFIRMATION
    }
}
