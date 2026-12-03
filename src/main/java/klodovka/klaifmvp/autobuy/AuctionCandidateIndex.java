package klodovka.klaifmvp.autobuy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AuctionCandidateIndex {

    private static final Map<String, List<AuctionItemRule>> BY_ID = new HashMap<>();

    private static final List<AuctionItemRule> SWORDS = new ArrayList<>();

    private static long signature = Long.MIN_VALUE;

    private static long lastCheck = 0L;

    public static List<AuctionItemRule> candidates(String var0) {
        if (var0 == null) {
            return Collections.emptyList();
        } else {
            List<AuctionItemRule> auctionItemRules = BY_ID.get(var0);
            boolean var2 = !SWORDS.isEmpty() && var0.endsWith("_sword");
            if (auctionItemRules == null) {
                return var2 ? SWORDS : Collections.emptyList();
            } else if (!var2) {
                return auctionItemRules;
            } else {
                ArrayList<AuctionItemRule> auctionItemRules2 = new ArrayList(auctionItemRules.size() + SWORDS.size());
                auctionItemRules2.addAll(auctionItemRules);
                auctionItemRules2.addAll(SWORDS);
                return auctionItemRules2;
            }
        }
    }

    public static boolean isCandidate(String var0) {
        if (var0 == null) {
            return false;
        } else {
            return BY_ID.containsKey(var0) ? true : !SWORDS.isEmpty() && var0.endsWith("_sword");
        }
    }

    public static void refresh(AutoBuyConfig autoBuyConfig) {
        long lastCheck2 = System.currentTimeMillis();
        if (lastCheck2 - lastCheck >= 250L || signature == Long.MIN_VALUE) {
            lastCheck = lastCheck2;
            long var3 = 1L;
            long signature2 = var3 * 31L + (autoBuyConfig.server == null ? 0 : autoBuyConfig.server.hashCode());
            int var5 = 0;
            for (int index = autoBuyConfig.entries.size(); var5 < index; var5++) {
                AuctionItemRule auctionItemRule = autoBuyConfig.entries.get(var5);
                var3 = signature2 * 31L + (auctionItemRule.itemId == null ? 0 : auctionItemRule.itemId.hashCode());
                var3 = var3 * 31L + (auctionItemRule.enabled ? 1L : 0L);
                var3 = var3 * 31L + auctionItemRule.maxUnitPrice;
                var3 = var3 * 31L + (auctionItemRule.matchAnySword ? 7L : 0L);
                signature2 = var3 * 31L + (auctionItemRule.server == null ? 0 : auctionItemRule.server.hashCode());
            }
            if (signature2 != signature) {
                signature = signature2;
                BY_ID.clear();
                SWORDS.clear();
                var5 = 0;
                for (int index2 = autoBuyConfig.entries.size(); var5 < index2; var5++) {
                    AuctionItemRule auctionItemRule2 = autoBuyConfig.entries.get(var5);
                    if (auctionItemRule2.enabled && 
                        auctionItemRule2.maxUnitPrice > 0L && 
                        auctionItemRule2.matchesServer(autoBuyConfig.server)) {
                        if (auctionItemRule2.matchAnySword) {
                            SWORDS.add(auctionItemRule2);
                        } else if (auctionItemRule2.itemId != null) {
                            BY_ID.computeIfAbsent(auctionItemRule2.itemId, var0x -> new ArrayList<>(2)).add(auctionItemRule2);
                            if (auctionItemRule2.itemId.equals("minecraft:splash_potion")) {
                                BY_ID.computeIfAbsent("minecraft:potion", var0x -> new ArrayList<>(2)).add(auctionItemRule2);
                                BY_ID.computeIfAbsent("minecraft:lingering_potion", var0x -> new ArrayList<>(2)).add(auctionItemRule2);
                            } else if (auctionItemRule2.itemId.equals("minecraft:potion")) {
                                BY_ID.computeIfAbsent("minecraft:splash_potion", var0x -> new ArrayList<>(2)).add(auctionItemRule2);
                                BY_ID.computeIfAbsent("minecraft:lingering_potion", var0x -> new ArrayList<>(2)).add(auctionItemRule2);
                            }
                        }
                    }
                }
            }
        }
    }

    public static boolean isEmpty() {
        return BY_ID.isEmpty() && SWORDS.isEmpty();
    }

    private AuctionCandidateIndex() {
    }
}
