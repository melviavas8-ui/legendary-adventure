package klodovka.klaifmvp.autobuy;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.autobuy.AuctionItemMarker.Type;
import klodovka.klaifmvp.server.item.DonorItemCatalog;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Category;
import klodovka.klaifmvp.server.item.DonorItemCatalog.DonItem;
import klodovka.klaifmvp.server.item.DonorItemCatalog.FunTime;
import klodovka.klaifmvp.server.item.DonorItemCatalog.HolyWorld;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Server;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class SpecialAuctionItems {

    public static boolean isUniversalKey(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && auctionItemRule.donItem == HolyWorld.UNIVERSAL_KEY) {
            return true;
        } else {
            String var2 = (auctionItemRule != null && 
                auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule != null && 
                auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionItemRule != null && 
                auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword : "");
            String var3 = auctionListing != null && auctionListing.name != null ? auctionListing.name : "";
            return AuctionText.normalize(var2).contains("универсальный ключ") || AuctionText.normalize(var3).contains("универсальный ключ");
        }
    }

    public static boolean hasUniversalKeyLore(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = AuctionText.normalize(var0);
            return var1.contains("секретным хранилищем") || var1.contains("данжа") && var1.contains("ключ");
        } else {
            return false;
        }
    }

    private static boolean matchDeltaCrusherMace(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else {
            int var2 = 0;
            if (checkEnch(auctionListing, var1, "density", 5) || checkEnch(auctionListing, var1, "плотность", 5)) {
                var2++;
            }
            if (checkEnch(auctionListing, var1, "breach", 3) || checkEnch(auctionListing, var1, "пробивание", 3)) {
                var2++;
            }
            if (checkEnch(auctionListing, var1, "sharpness", 7) || checkEnch(auctionListing, var1, "острота", 7)) {
                var2++;
            }
            int var3 = 0;
            if (var1.contains("опытный") || auctionListing.customEnch.contains("experienced")) {
                var3++;
            }
            if (var1.contains("вампиризм") || auctionListing.customEnch.contains("vampirism")) {
                var3++;
            }
            if (var1.contains("окисление") || auctionListing.customEnch.contains("oxidation")) {
                var3++;
            }
            if (var1.contains("яд") || auctionListing.customEnch.contains("poison")) {
                var3++;
            }
            if (var1.contains("детекция") || auctionListing.customEnch.contains("detection")) {
                var3++;
            }
            return var2 >= 1 && var3 >= 2 || var3 >= 3;
        }
    }

    public static FunTimeSphere resolveFunTimeSphere(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return null;
        } else if (auctionItemRule.donItem instanceof FunTime funTime) {
            return switch(funTime) {
                case CHAOS_SPHERE ->
                    FunTimeSphere.CHAOS;
                case SATYR_SPHERE ->
                    FunTimeSphere.SATYR;
                case BEAST_SPHERE ->
                    FunTimeSphere.BEAST;
                case ARES_SPHERE ->
                    FunTimeSphere.ARES;
                case HYDRA_SPHERE ->
                    FunTimeSphere.HYDRA;
                case ICARUS_SPHERE ->
                    FunTimeSphere.ICARUS;
                case ATHENA_SPHERE ->
                    FunTimeSphere.ATHENA;
                case TITAN_SPHERE ->
                    FunTimeSphere.TITAN;
                case ERIS_SPHERE ->
                    FunTimeSphere.ERIS;
                default ->
                    null;
            };
        } else {
            String var1 = normalizeId(auctionItemRule.itemId);
            if (!var1.isEmpty() && !var1.equals("player_head")) {
                return null;
            } else {
                String var9 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "")).toLowerCase(Locale.ROOT);
                String var3 = AuctionText.normalize(var9);
                if (!var3.contains("сфер") && !var1.equals("player_head")) {
                    return null;
                } else {
                    for (FunTimeSphere funTimeSphere : FunTimeSphere.values()) {
                        if (var3.contains(funTimeSphere.stem)) {
                            return funTimeSphere;
                        }
                    }
                    return null;
                }
            }
        }
    }

    private static boolean hasGenuineBackpackProof(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionListing == null) {
            return false;
        } else if (hasBackpackLore(auctionListing.lore)) {
            return true;
        } else {
            List<AuctionItemMarker> auctionItemMarkers = auctionItemRule != null ? auctionItemRule.resolveMarkers() : null;
            boolean var3 = false;
            if (auctionItemMarkers != null) {
                for (AuctionItemMarker auctionItemMarker : auctionItemMarkers) {
                    if (auctionItemMarker != null && 
                        auctionItemMarker.type == Type.PBV && 
                        auctionItemMarker.key != null && 
                        auctionItemMarker.key.toLowerCase(Locale.ROOT)
                        .contains("backpack")) {
                        var3 = true;
                        if (markerMatches(auctionItemMarker, auctionListing)) {
                            return true;
                        }
                    }
                }
            }
            return var3 ? false : hasAnyBackpackMarker(auctionListing);
        }
    }

    public static boolean matches(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && auctionListing != null) {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            if (!auctionItemRule.matchesServer(autoBuyConfig.server)) {
                return false;
            } else {
                boolean var3 = autoBuyConfig.server != null && 
                    (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
                    autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
                if (auctionItemRule.donItem == null) {
                    auctionItemRule.donItem = DonorItemCatalog.resolveByName(auctionItemRule.displayName)
                        .or(() -> DonorItemCatalog.resolveByName(auctionItemRule.searchQuery))
                        .orElse(null);
                    if (auctionItemRule.donItem == null && var3) {
                        String var4 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword : "")).toLowerCase(Locale.ROOT);
                        if (!var4.contains("крушител") && !var4.contains("krush") && (!var4.contains("кру") || !var4.contains("ител"))) {
                            if (var4.contains("карател") || var4.contains("karat") || var4.contains("карая")) {
                                auctionItemRule.donItem = FunTime.PUNISHER_TALISMAN;
                            }
                        } else {
                            auctionItemRule.donItem = FunTime.CRUSHER_TALISMAN;
                        }
                    }
                }
                if (auctionItemRule.donItem != null && auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
                    var optional = var3 ? DonorItemCatalog.find(auctionListing.stack, Server.FUNTIME) : DonorItemCatalog.find(auctionListing.stack);
                    if (optional.isPresent() && optional.get() != auctionItemRule.donItem) {
                        return false;
                    }
                }
                if (auctionItemRule.donItem != null && 
                    auctionListing.stack != null && 
                    !auctionListing.stack.isEmpty() && 
                    DonorItemCatalog.requiresProof(auctionItemRule.donItem) && 
                    !hasGenuineDonProof(auctionItemRule, auctionListing)) {
                    return false;
                } else {
                    if (var3) {
                        FunTimeTalisman funTimeTalisman = resolveFunTimeTalisman(auctionItemRule);
                        FunTimeTalisman funTimeTalisman2 = resolveFunTimeTalisman(auctionListing);
                        if (funTimeTalisman != null || funTimeTalisman2 != null) {
                            if (funTimeTalisman != null && funTimeTalisman2 != null) {
                                return funTimeTalisman == funTimeTalisman2;
                            }
                            if (funTimeTalisman != null) {
                                if (funTimeTalisman == FunTimeTalisman.CRUSHER) {
                                    return isCrusherTalisman(auctionListing);
                                }
                                if (funTimeTalisman == FunTimeTalisman.PUNISHER) {
                                    return isPunisherTalisman(auctionListing);
                                }
                                return false;
                            }
                            if (funTimeTalisman2 != null) {
                                return false;
                            }
                        }
                    }
                    if (var3) {
                        FunTimeSphere funTimeSphere = resolveFunTimeSphere(auctionItemRule);
                        FunTimeSphere funTimeSphere2 = resolveFunTimeSphere(auctionListing);
                        if (funTimeSphere != null || funTimeSphere2 != null) {
                            return funTimeSphere != null && funTimeSphere == funTimeSphere2;
                        }
                    }
                    if (var3) {
                        if (matchFunTimeDeltaItem(auctionItemRule, auctionListing)) {
                            return true;
                        }
                        if (isCrusherEntry(auctionItemRule) && isCrusherTalisman(auctionListing)) {
                            return true;
                        }
                        if (isPunisherEntry(auctionItemRule) && isPunisherTalisman(auctionListing)) {
                            return true;
                        }
                    }
                    if (matchTalisman(auctionItemRule, auctionListing)) {
                        return true;
                    } else if (matchSphere(auctionItemRule, auctionListing)) {
                        return true;
                    } else {
                        boolean var19 = false;
                        if (auctionItemRule.donItem != null && 
                            auctionListing.stack != null && 
                            !auctionListing.stack.isEmpty() && 
                            DonorItemCatalog.matches(auctionListing.stack, auctionItemRule.donItem)) {
                            var19 = true;
                        }
                        if (!var19 && auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
                            var optional2 = DonorItemCatalog.find(auctionListing.stack);
                            if (optional2.isPresent() && auctionItemRule.donItem != null && optional2.get() == auctionItemRule.donItem) {
                                var19 = true;
                            }
                        }
                        String var22 = normalizeId(auctionItemRule.itemId);
                        String var6 = normalizeId(auctionListing.itemId);
                        if (auctionItemRule.matchAnySword) {
                            if (var6.isEmpty() || !var6.endsWith("_sword")) {
                                return false;
                            }
                        } else if (var22.isEmpty() || !var22.equals(var6) && !isPotionMatch(var22, var6)) {
                            boolean var7 = var19 && 
                                auctionItemRule.displayName != null && 
                                auctionItemRule.displayName.toLowerCase(Locale.ROOT)
                                .contains("изумрудн") && 
                                (var6.contains("diamond_") || 
                                var6.contains("netherite_"));
                            if (!var7 && !var19) {
                                return false;
                            }
                        }
                        List<AuctionItemMarker> auctionItemMarkers = auctionItemRule.resolveMarkers();
                        boolean var8 = false;
                        if (auctionItemMarkers != null && !auctionItemMarkers.isEmpty()) {
                            for (AuctionItemMarker auctionItemMarker : auctionItemMarkers) {
                                if (markerMatches(auctionItemMarker, auctionListing)) {
                                    var8 = true;
                                    break;
                                }
                            }
                        }
                        boolean var24 = auctionItemRule.loreKeyword != null && !auctionItemRule.loreKeyword.isBlank();
                        boolean var25 = var24 && 
                            (AuctionText.keywordIn(auctionListing.lore, auctionItemRule.loreKeyword) || 
                            AuctionText.keywordIn(auctionListing.name, auctionItemRule.loreKeyword));
                        boolean var11 = auctionItemRule.donItem != null && 
                            auctionItemRule.donItem.loreKeywords()
                            .stream()
                            .anyMatch(var1x -> AuctionText.keywordIn(auctionListing.lore, var1x));
                        if (isTntCannon(auctionItemRule, auctionListing) && !hasTntCannonLore(auctionListing.lore)) {
                            return false;
                        } else if (isBackpack(auctionItemRule, auctionListing) && 
                            !hasGenuineBackpackProof(auctionItemRule, auctionListing)) {
                            return false;
                        } else if (isUniversalKey(auctionItemRule, auctionListing) && 
                            !hasGenuineUniversalKeyProof(auctionItemRule, auctionListing)) {
                            return false;
                        } else if (var3 && 
                            requiresOriginalMarker(auctionItemRule, auctionListing) && 
                            !hasOriginalItemMarker(auctionListing.lore)) {
                            return false;
                        } else {
                            boolean hasOriginalItemMarker2 = hasOriginalItemMarker(auctionListing.lore);
                            boolean var13 = var19 || 
                                var8 || 
                                var25 || 
                                var11 || 
                                hasOriginalItemMarker2 || 
                                verifiedGoldenSpawner(auctionItemRule, auctionListing) || 
                                auctionItemRule.requireCustom && 
                                auctionListing.hasMarkers;
                            if (auctionItemRule.requireCustom && !var13) {
                                return false;
                            } else {
                                boolean var14 = autoBuyConfig.server == null || autoBuyConfig.server.equalsIgnoreCase("HolyWorld");
                                if (var14 && autoBuyConfig.checkDurabilityNoMending && auctionListing.damageable) {
                                    if (!auctionListing.hasMending) {
                                        int var15 = Math.max(autoBuyConfig.minDurabilityNoMending, auctionItemRule.minDurabilityPercent);
                                        if (auctionListing.durability < var15) {
                                            return false;
                                        }
                                    }
                                } else if (auctionItemRule.minDurabilityPercent > 0 && 
                                    auctionListing.durability < auctionItemRule.minDurabilityPercent) {
                                    return false;
                                }
                                if (var24 && !var25 && !var19 && !var11) {
                                    return false;
                                } else if (auctionItemRule.potionEffect != null && !auctionItemRule.potionEffect.isBlank()) {
                                    return auctionListing.potionEffects.contains(auctionItemRule.potionEffect);
                                } else {
                                    boolean var26 = auctionItemRule.displayName != null && !auctionItemRule.displayName.isBlank();
                                    return !var26 || AuctionText.nameMatches(auctionItemRule.displayName, auctionListing.name);
                                }
                            }
                        }
                    }
                }
            }
        } else {
            return false;
        }
    }

    public static boolean matchTalisman(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && auctionListing != null) {
            String var2 = normalizeId(auctionItemRule.itemId);
            String var3 = normalizeId(auctionListing.itemId);
            if (!var3.isEmpty() && !var3.equals("totem_of_undying")) {
                return false;
            } else if (!var2.isEmpty() && !var2.equals("totem_of_undying")) {
                return false;
            } else {
                FunTimeTalisman funTimeTalisman = resolveFunTimeTalisman(auctionItemRule);
                FunTimeTalisman funTimeTalisman2 = resolveFunTimeTalisman(auctionListing);
                return funTimeTalisman == null && 
                    funTimeTalisman2 == null ? false : funTimeTalisman != null && 
                    funTimeTalisman == funTimeTalisman2;
            }
        } else {
            return false;
        }
    }

    public static boolean isCrusherTalisman(AuctionListing auctionListing) {
        if (auctionListing == null) {
            return false;
        } else {
            String var1 = normalizeId(auctionListing.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return false;
            } else {
                String var2 = AuctionText.normalize(auctionListing.lore);
                String var3 = AuctionText.normalize(auctionListing.name);
                if (!var3.contains("демон") && 
                    !var3.contains("мрак") && 
                    !var3.contains("вихр") && 
                    !var3.contains("раздор") && 
                    !var3.contains("ярост") && 
                    !var3.contains("тиран") && 
                    !var3.contains("карател") && 
                    !var3.contains("карат") && 
                    !var3.contains("карая")) {
                    if (!var2.contains("ломающая преграды") && 
                        !var2.contains("несокрушимая мощь") && 
                        !var2.contains("легендарный символ") && 
                        (!var2.contains("преграды") || 
                        !var2.contains("несокрушимая"))) {
                        if (!var3.contains("крушител") && (!var3.contains("кру") || !var3.contains("ител")) && !var3.contains("круш")) {
                            int var4 = 0;
                            if (var2.contains("+4") && (var2.contains("здоров") || var2.contains("health") || var2.contains("хп"))) {
                                var4++;
                            }
                            if (var2.contains("+3") && (var2.contains("урон") || var2.contains("damage") || var2.contains("attack"))) {
                                var4++;
                            }
                            if (var2.contains("+2") && (var2.contains("брон") || var2.contains("armor") || var2.contains("стойкост"))) {
                                var4++;
                            }
                            return var4 >= 2;
                        } else {
                            return true;
                        }
                    } else {
                        return true;
                    }
                } else {
                    return false;
                }
            }
        }
    }

    public static FunTimeSphere resolveFunTimeSphere(AuctionListing auctionListing) {
        if (auctionListing == null) {
            return null;
        } else {
            String var1 = normalizeId(auctionListing.itemId);
            if (!var1.isEmpty() && !var1.equals("player_head")) {
                return null;
            } else {
                if (auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
                    var optional = DonorItemCatalog.find(auctionListing.stack, Server.FUNTIME);
                    if (optional.isPresent() && optional.get() instanceof FunTime funTime) {
                        switch(funTime) {
                            case CHAOS_SPHERE:
                                return FunTimeSphere.CHAOS;
                            case SATYR_SPHERE:
                                return FunTimeSphere.SATYR;
                            case BEAST_SPHERE:
                                return FunTimeSphere.BEAST;
                            case ARES_SPHERE:
                                return FunTimeSphere.ARES;
                            case HYDRA_SPHERE:
                                return FunTimeSphere.HYDRA;
                            case ICARUS_SPHERE:
                                return FunTimeSphere.ICARUS;
                            case ATHENA_SPHERE:
                                return FunTimeSphere.ATHENA;
                            case TITAN_SPHERE:
                                return FunTimeSphere.TITAN;
                            case ERIS_SPHERE:
                                return FunTimeSphere.ERIS;
                        }
                    }
                }
                String var7 = AuctionText.normalize(auctionListing.name != null ? auctionListing.name : "");
                for (FunTimeSphere funTimeSphere : FunTimeSphere.values()) {
                    if (var7.contains(funTimeSphere.stem)) {
                        return funTimeSphere;
                    }
                }
                return null;
            }
        }
    }

    private static boolean matchDeltaCrusherCrossbow(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else {
            int var2 = 0;
            if (checkEnch(auctionListing, var1, "piercing", 5) || checkEnch(auctionListing, var1, "пронзающая", 5)) {
                var2++;
            }
            if (checkEnch(auctionListing, var1, "quick_charge", 3) || checkEnch(auctionListing, var1, "быстрая перезарядка", 3)) {
                var2++;
            }
            if (var1.contains("multishot") || var1.contains("тройной выстрел")) {
                var2++;
            }
            return var2 >= 1;
        }
    }

    public static boolean hasBackpackLore(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = AuctionText.normalize(var0);
            return var1.contains("нельзя поставить на землю") || 
                var1.contains("вместимость") && 
                var1.contains("слотов") || 
                var1.contains("открыть через") && 
                var1.contains("пкм");
        } else {
            return false;
        }
    }

    private static boolean matchDeltaCrusherTrident(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else {
            int var2 = 0;
            if (var1.contains("скаут")) {
                var2++;
            }
            if (var1.contains("ступор")) {
                var2++;
            }
            if (var1.contains("притяжение")) {
                var2++;
            }
            if (var1.contains("возвращение")) {
                var2++;
            }
            if (var1.contains("подрывник")) {
                var2++;
            }
            return var2 >= 2;
        }
    }

    public static boolean hasTntCannonLore(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = AuctionText.normalize(var0);
            return var1.contains("летящий динамит") || 
                var1.contains("чужом привате") || 
                var1.contains("особых динамитов") || 
                var1.contains("динамит") && 
                var1.contains("блоков");
        } else {
            return false;
        }
    }

    public static boolean isBackpack(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && 
            auctionItemRule.donItem instanceof HolyWorld holyWorld && 
            holyWorld.category() == Category.BACKPACK) {
            return true;
        } else {
            String var4 = (auctionItemRule != null && 
                auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule != null && 
                auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionItemRule != null && 
                auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword : "");
            String var5 = auctionListing != null && auctionListing.name != null ? auctionListing.name : "";
            return AuctionText.normalize(var4).contains("рюкзак") || AuctionText.normalize(var5).contains("рюкзак");
        }
    }

    public static boolean hasOriginalItemMarker(String var0) {
        if (var0 != null && !var0.isEmpty()) {
            String var1 = var0.toLowerCase(Locale.ROOT);
            if (var1.contains("оригинальный предмет")) {
                return true;
            } else {
                String var2 = AuctionText.normalize(var0);
                return var2.contains("оригинальный предмет");
            }
        } else {
            return false;
        }
    }

    private static boolean isPotionMatch(String var0, String var1) {
        if (var0 != null && var1 != null) {
            boolean var2 = var0.equals("minecraft:potion") || 
                var0.equals("minecraft:splash_potion") || 
                var0.equals("minecraft:lingering_potion");
            boolean var3 = var1.equals("minecraft:potion") || 
                var1.equals("minecraft:splash_potion") || 
                var1.equals("minecraft:lingering_potion");
            return var2 && var3;
        } else {
            return false;
        }
    }

    private static boolean matchDeltaCrusherPickaxe(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!var1.contains("бульдозер") && !auctionListing.customEnch.contains("bulldozer")) {
            int var2 = 0;
            if (var1.contains("опытный")) {
                var2++;
            }
            if (var1.contains("магнит")) {
                var2++;
            }
            if (var1.contains("авто плавка") || var1.contains("авто-плавка")) {
                var2++;
            }
            if (var1.contains("паутина")) {
                var2++;
            }
            if (var1.contains("пингер")) {
                var2++;
            }
            if (checkEnch(auctionListing, var1, "efficiency", 10) || checkEnch(auctionListing, var1, "эффективность", 10)) {
                var2 += 2;
            }
            if (checkEnch(auctionListing, var1, "fortune", 5) || checkEnch(auctionListing, var1, "удача", 5)) {
                var2 += 2;
            }
            return var2 >= 3;
        } else {
            return true;
        }
    }

    private static boolean matchDeltaCrusherHelmet(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "protection", 5) && !checkEnch(auctionListing, var1, "защита", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "fire_protection", 5) && !checkEnch(auctionListing, var1, "огнестойкость", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "blast_protection", 5) && !checkEnch(auctionListing, var1, "взрывоустойчивость", 5)) {
            return false;
        } else {
            return !checkEnch(auctionListing, var1, "projectile_protection", 5) && 
                !checkEnch(auctionListing, var1, "снарядов", 5) ? false : !hasEnch(auctionListing, var1, "thorns") && 
                !hasEnch(auctionListing, var1, "шипы");
        }
    }

    public static boolean isPunisherTalisman(AuctionListing auctionListing) {
        if (auctionListing == null) {
            return false;
        } else {
            String var1 = normalizeId(auctionListing.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return false;
            } else {
                String var2 = AuctionText.normalize(auctionListing.lore);
                String var3 = AuctionText.normalize(auctionListing.name);
                if (!var3.contains("демон") && 
                    !var3.contains("мрак") && 
                    !var3.contains("вихр") && 
                    !var3.contains("раздор") && 
                    !var3.contains("ярост") && 
                    !var3.contains("тиран") && 
                    !var3.contains("крушител") && 
                    !var3.contains("круш")) {
                    if (!var2.contains("строгий приговор") && 
                        !var2.contains("карая всех врагов") && 
                        !var2.contains("ослабляя тело") && 
                        (!var2.contains("приговор") || 
                        !var2.contains("карая"))) {
                        if (!var3.contains("карател") && !var3.contains("карат") && !var3.contains("карая")) {
                            int var4 = 0;
                            if (var2.contains("+7") && (var2.contains("урон") || var2.contains("damage") || var2.contains("attack"))) {
                                var4++;
                            }
                            if ((var2.contains("-4") || 
                                var2.contains("4")) && 
                                (var2.contains("здоров") || 
                                var2.contains("health") || 
                                var2.contains("хп"))) {
                                var4++;
                            }
                            if (var2.contains("10%") || var2.contains("скорост") || var2.contains("speed")) {
                                var4++;
                            }
                            return var4 >= 2;
                        } else {
                            return true;
                        }
                    } else {
                        return true;
                    }
                } else {
                    return false;
                }
            }
        }
    }

    private static boolean hasGenuineUniversalKeyProof(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionListing == null) {
            return false;
        } else if (hasUniversalKeyLore(auctionListing.lore)) {
            return true;
        } else {
            List<AuctionItemMarker> auctionItemMarkers = auctionItemRule != null ? auctionItemRule.resolveMarkers() : null;
            if (auctionItemMarkers != null) {
                for (AuctionItemMarker auctionItemMarker : auctionItemMarkers) {
                    if (auctionItemMarker != null && 
                        auctionItemMarker.type == Type.CUSTOM_DATA && 
                        auctionItemMarker.key != null && 
                        auctionItemMarker.key.toLowerCase(Locale.ROOT)
                        .contains("custommodeldata") && 
                        markerMatches(auctionItemMarker, auctionListing)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    public static boolean isPunisherEntry(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return false;
        } else if (auctionItemRule.donItem == FunTime.PUNISHER_TALISMAN) {
            return true;
        } else {
            String var1 = normalizeId(auctionItemRule.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return false;
            } else {
                String var2 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword : "")).toLowerCase(Locale.ROOT);
                boolean var3 = var2.contains("талисман") || var2.contains("talisman") || var1.equals("totem_of_undying");
                return var3 && (var2.contains("карател") || var2.contains("karat") || var2.contains("карая"));
            }
        }
    }

    private static boolean matchDeltaCrusherSword(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "sharpness", 7) && !checkEnch(auctionListing, var1, "острота", 7)) {
            return false;
        } else if (!hasEnch(auctionListing, var1, "knockback") && !hasEnch(auctionListing, var1, "откидывание")) {
            int var2 = 0;
            if (var1.contains("опытный") || auctionListing.customEnch.contains("experienced")) {
                var2++;
            }
            if (var1.contains("вампиризм") || auctionListing.customEnch.contains("vampirism")) {
                var2++;
            }
            if (var1.contains("окисление") || auctionListing.customEnch.contains("oxidation")) {
                var2++;
            }
            if (var1.contains("яд") || auctionListing.customEnch.contains("poison")) {
                var2++;
            }
            if (var1.contains("детекция") || auctionListing.customEnch.contains("detection")) {
                var2++;
            }
            return var2 >= 2;
        } else {
            return false;
        }
    }

    public static boolean isCrusherEntry(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return false;
        } else if (auctionItemRule.donItem == FunTime.CRUSHER_TALISMAN) {
            return true;
        } else {
            String var1 = normalizeId(auctionItemRule.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return false;
            } else {
                String var2 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword : "")).toLowerCase(Locale.ROOT);
                boolean var3 = var2.contains("талисман") || var2.contains("talisman") || var1.equals("totem_of_undying");
                return var3 && (var2.contains("крушител") || var2.contains("krush") || var2.contains("кру") && var2.contains("ител"));
            }
        }
    }

    private static boolean hasGenuineDonProof(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        DonItem donItem = auctionItemRule.donItem;
        if (donItem != null && auctionListing != null) {
            if (auctionListing.stack != null && 
                !auctionListing.stack.isEmpty() && 
                DonorItemCatalog.matches(auctionListing.stack, donItem)) {
                return true;
            } else {
                List<AuctionItemMarker> auctionItemMarkers = auctionItemRule.resolveMarkers();
                if (auctionItemMarkers != null) {
                    for (AuctionItemMarker auctionItemMarker : auctionItemMarkers) {
                        if (markerMatches(auctionItemMarker, auctionListing)) {
                            return true;
                        }
                    }
                }
                for (String var7 : donItem.loreKeywords()) {
                    if (AuctionText.keywordIn(auctionListing.lore, var7)) {
                        return true;
                    }
                }
                return DonorItemCatalog.matchesPotionProfile(auctionListing.stack, donItem, true, false).orElse(false);
            }
        } else {
            return false;
        }
    }

    public static boolean markerMatches(AuctionItemMarker auctionItemMarker, AuctionListing auctionListing) {
        if (auctionItemMarker != null && auctionItemMarker.type != null && auctionItemMarker.key != null && auctionListing != null) {
            switch(auctionItemMarker.type) {
                case PBV:
                    String var2 = auctionListing.pbv.get(auctionItemMarker.key);
                    if (var2 == null) {
                        if (auctionItemMarker.key.contains(":")) {
                            var2 = auctionListing.pbv.get(auctionItemMarker.key.substring(auctionItemMarker.key.indexOf(58) + 1));
                        } else {
                            var2 = auctionListing.pbv.get("minecraft:" + auctionItemMarker.key);
                        }
                    }
                    return var2 == null ? false : auctionItemMarker.value == null || 
                        auctionItemMarker.value.isEmpty() || 
                        var2.equalsIgnoreCase(auctionItemMarker.value);
                case CUSTOM_ENCH:
                    return auctionListing.customEnch.contains(auctionItemMarker.key);
                case CUSTOM_DATA:
                    String var3 = auctionListing.customData.get(auctionItemMarker.key);
                    if (var3 == null) {
                        return false;
                    } else {
                        if (auctionItemMarker.value != null && !auctionItemMarker.value.isEmpty()) {
                            if (var3.equalsIgnoreCase(auctionItemMarker.value)) {
                                return true;
                            }
                            try {
                                double var4 = Double.parseDouble(var3);
                                double var6 = Double.parseDouble(auctionItemMarker.value);
                                if (Math.abs(var4 - var6) < 0.001) {
                                    return true;
                                }
                            } catch (Throwable failure) {
                            }
                            return false;
                        }
                        return true;
                    }
                default:
                    return false;
            }
        } else {
            return false;
        }
    }

    private SpecialAuctionItems() {
    }

    public static String normalizeId(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            if (var1.startsWith("minecraft:")) {
                var1 = var1.substring("minecraft:".length());
            }
            return var1;
        }
    }

    private static boolean matchDeltaCrusherChestplate(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "protection", 5) && !checkEnch(auctionListing, var1, "защита", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "fire_protection", 5) && !checkEnch(auctionListing, var1, "огнестойкость", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "blast_protection", 5) && !checkEnch(auctionListing, var1, "взрывоустойчивость", 5)) {
            return false;
        } else {
            return !checkEnch(auctionListing, var1, "projectile_protection", 5) && 
                !checkEnch(auctionListing, var1, "снарядов", 5) ? false : !hasEnch(auctionListing, var1, "thorns") && 
                !hasEnch(auctionListing, var1, "шипы");
        }
    }

    public static boolean matchSphere(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && auctionListing != null) {
            String var2 = normalizeId(auctionItemRule.itemId);
            String var3 = normalizeId(auctionListing.itemId);
            if (!var3.isEmpty() && !var3.equals("player_head")) {
                return false;
            } else if (!var2.isEmpty() && !var2.equals("player_head")) {
                return false;
            } else {
                FunTimeSphere funTimeSphere = resolveFunTimeSphere(auctionItemRule);
                FunTimeSphere funTimeSphere2 = resolveFunTimeSphere(auctionListing);
                return funTimeSphere == null && funTimeSphere2 == null ? false : funTimeSphere != null && funTimeSphere == funTimeSphere2;
            }
        } else {
            return false;
        }
    }

    private static boolean matchDeltaCrusherBoots(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "protection", 5) && !checkEnch(auctionListing, var1, "защита", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "fire_protection", 5) && !checkEnch(auctionListing, var1, "огнестойкость", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "blast_protection", 5) && !checkEnch(auctionListing, var1, "взрывоустойчивость", 5)) {
            return false;
        } else {
            return !checkEnch(auctionListing, var1, "projectile_protection", 5) && 
                !checkEnch(auctionListing, var1, "снарядов", 5) ? false : !hasEnch(auctionListing, var1, "thorns") && 
                !hasEnch(auctionListing, var1, "шипы");
        }
    }

    private static boolean hasEnch(AuctionListing auctionListing, String var1, String var2) {
        if (auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
            ItemEnchantments itemEnchantments = auctionListing.stack.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantments != null) {
                for (Entry entry : itemEnchantments.entrySet()) {
                    String var6 = ((Holder<?>) entry.getKey()).unwrapKey()
                        .map(resourceKey -> resourceKey.identifier()
                        .getPath()
                        .toLowerCase(Locale.ROOT))
                        .orElse("");
                    if (var6.equals(var2) || var6.endsWith(var2)) {
                        return true;
                    }
                }
            }
        }
        return var1.contains(var2);
    }

    public static boolean isTntCannon(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        String var2 = auctionItemRule != null && auctionItemRule.displayName != null ? auctionItemRule.displayName : "";
        String var3 = auctionListing != null && auctionListing.name != null ? auctionListing.name : "";
        String var4 = AuctionText.normalize(var2);
        String var5 = AuctionText.normalize(var3);
        String var6 = auctionListing != null ? normalizeId(auctionListing.itemId) : "";
        String var7 = auctionItemRule != null ? normalizeId(auctionItemRule.itemId) : "";
        boolean var8 = (var6.isEmpty() || var6.equals("dispenser")) && (var7.isEmpty() || var7.equals("dispenser"));
        boolean var9 = var4.contains("тнт пушк") || var4.contains("тнтпушк") || var5.contains("тнт пушк") || var5.contains("тнтпушк");
        boolean var10 = auctionItemRule != null && auctionItemRule.donItem == HolyWorld.TNT_CANNON;
        return var8 && (var9 || var10);
    }

    public static FunTimeTalisman resolveFunTimeTalisman(AuctionListing auctionListing) {
        if (auctionListing == null) {
            return null;
        } else {
            String var1 = normalizeId(auctionListing.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return null;
            } else {
                if (auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
                    var optional = DonorItemCatalog.find(auctionListing.stack, Server.FUNTIME);
                    if (optional.isPresent() && optional.get() instanceof FunTime funTime) {
                        switch(funTime) {
                            case DARKNESS_TALISMAN:
                                return FunTimeTalisman.DARKNESS;
                            case WHIRLWIND_TALISMAN:
                                return FunTimeTalisman.WHIRLWIND;
                            case DEMON_TALISMAN:
                                return FunTimeTalisman.DEMON;
                            case DISCORD_TALISMAN:
                                return FunTimeTalisman.DISCORD;
                            case FURY_TALISMAN:
                                return FunTimeTalisman.FURY;
                            case CRUSHER_TALISMAN:
                                return FunTimeTalisman.CRUSHER;
                            case PUNISHER_TALISMAN:
                                return FunTimeTalisman.PUNISHER;
                            case TYRANT_TALISMAN:
                                return FunTimeTalisman.TYRANT;
                        }
                    }
                }
                if (auctionListing.customData != null) {
                    String var6 = auctionListing.customData.get("CustomModelData");
                    if (var6 != null) {
                        try {
                            int var8 = (int) Math.round(Double.parseDouble(var6));
                            switch(var8) {
                                case 1:
                                    return FunTimeTalisman.DARKNESS;
                                case 2:
                                    return FunTimeTalisman.WHIRLWIND;
                                case 3:
                                    return FunTimeTalisman.DEMON;
                                case 4:
                                    return FunTimeTalisman.DISCORD;
                                case 5:
                                    return FunTimeTalisman.FURY;
                                case 6:
                                    return FunTimeTalisman.CRUSHER;
                                case 7:
                                    return FunTimeTalisman.PUNISHER;
                                case 8:
                                    return FunTimeTalisman.TYRANT;
                            }
                        } catch (Throwable failure) {
                        }
                    }
                }
                String var7 = AuctionText.normalize(auctionListing.name != null ? auctionListing.name : "");
                if (var7.contains("демон")) {
                    return FunTimeTalisman.DEMON;
                } else if (var7.contains("ярост")) {
                    return FunTimeTalisman.FURY;
                } else if (var7.contains("мрак")) {
                    return FunTimeTalisman.DARKNESS;
                } else if (var7.contains("вихр")) {
                    return FunTimeTalisman.WHIRLWIND;
                } else if (var7.contains("раздор")) {
                    return FunTimeTalisman.DISCORD;
                } else if (var7.contains("тиран")) {
                    return FunTimeTalisman.TYRANT;
                } else if (!var7.contains("крушител") && !var7.contains("круш") && (!var7.contains("кру") || !var7.contains("ител"))) {
                    if (!var7.contains("карател") && !var7.contains("карат") && !var7.contains("карая")) {
                        String var9 = AuctionText.normalize(auctionListing.lore != null ? auctionListing.lore : "");
                        if (var9.contains("ломающая преграды") || 
                            var9.contains("несокрушимая мощь") || 
                            var9.contains("легендарный символ")) {
                            return FunTimeTalisman.CRUSHER;
                        } else {
                            return !var9.contains("строгий приговор") && 
                                !var9.contains("карая всех врагов") && 
                                !var9.contains("ослабляя тело") ? null : FunTimeTalisman.PUNISHER;
                        }
                    } else {
                        return FunTimeTalisman.PUNISHER;
                    }
                } else {
                    return FunTimeTalisman.CRUSHER;
                }
            }
        }
    }

    private static boolean hasAnyBackpackMarker(AuctionListing auctionListing) {
        if (auctionListing != null && auctionListing.pbv != null && !auctionListing.pbv.isEmpty()) {
            String var1 = auctionListing.pbv.get("litebackpacks:backpack");
            if (var1 == null) {
                var1 = auctionListing.pbv.get("backpack");
            }
            if (var1 == null) {
                return false;
            } else {
                String var2 = var1.trim().toLowerCase(Locale.ROOT);
                return var2.equals("mini") || var2.equals("normal") || var2.equals("big") || var2.equals("huge") || var2.equals("infinity");
            }
        } else {
            return false;
        }
    }

    public static boolean matchFunTimeDeltaItem(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if (auctionItemRule != null && auctionListing != null) {
            String var2 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "")).toLowerCase(Locale.ROOT);
            String var3 = AuctionText.normalize(var2);
            String var4 = normalizeId(auctionListing.itemId);
            String var5 = auctionListing.lore != null ? auctionListing.lore : "";
            String var6 = AuctionText.normalize(var5);
            if (var3.contains("крушител") || var3.contains("krush")) {
                if (var4.equals("netherite_helmet") && 
                    (var3.contains("шлем") || 
                    var3.contains("helmet") || 
                    var3.contains("голов") || 
                    auctionItemRule.isArmor)) {
                    return matchDeltaCrusherHelmet(auctionListing, var6);
                }
                if (var4.equals("netherite_chestplate") && 
                    (var3.contains("нагрудник") || 
                    var3.contains("chestplate") || 
                    var3.contains("тело") || 
                    auctionItemRule.isArmor)) {
                    return matchDeltaCrusherChestplate(auctionListing, var6);
                }
                if (var4.equals("netherite_leggings") && 
                    (var3.contains("поножи") || 
                    var3.contains("leggings") || 
                    var3.contains("штаны") || 
                    auctionItemRule.isArmor)) {
                    return matchDeltaCrusherLeggings(auctionListing, var6);
                }
                if (var4.equals("netherite_boots") && 
                    (var3.contains("ботинки") || 
                    var3.contains("boots") || 
                    var3.contains("боты") || 
                    auctionItemRule.isArmor)) {
                    return matchDeltaCrusherBoots(auctionListing, var6);
                }
                if (var4.equals("netherite_sword") && (var3.contains("меч") || var3.contains("sword"))) {
                    return matchDeltaCrusherSword(auctionListing, var6);
                }
                if (var4.equals("mace") && (var3.contains("булав") || var3.contains("mace"))) {
                    return matchDeltaCrusherMace(auctionListing, var6);
                }
                if (var4.equals("trident") && (var3.contains("трезубец") || var3.contains("trident"))) {
                    return matchDeltaCrusherTrident(auctionListing, var6);
                }
                if (var4.equals("netherite_pickaxe") && (var3.contains("кирк") || var3.contains("pickaxe"))) {
                    return matchDeltaCrusherPickaxe(auctionListing, var6);
                }
                if (var4.equals("crossbow") && (var3.contains("арбалет") || var3.contains("crossbow"))) {
                    return matchDeltaCrusherCrossbow(auctionListing, var6);
                }
            }
            if (var4.equals("netherite_scrap") && (var3.contains("трапк") || var3.contains("trap"))) {
                return var6.contains("каст нерушимая клетка") || var6.contains("нерушимая клетка");
            } else if (var4.equals("sugar") && (var3.contains("явная пыль") || var3.contains("пыль") || var3.contains("dust"))) {
                return var6.contains("каст световая вспышка") || var6.contains("световая вспышка");
            } else if (var4.equals("snowball") && (var3.contains("снежок") || var3.contains("заморозк") || var3.contains("freezeball"))) {
                return var6.contains("каст ледяная сфера") || var6.contains("ледяная сфера");
            } else if (var4.equals("phantom_membrane") && 
                (var3.contains("божья аура") || 
                var3.contains("божья") || 
                var3.contains("аура"))) {
                return var6.contains("каст божественная аура") || var6.contains("божественная аура");
            } else if (var4.equals("ender_eye") && (var3.contains("дезориент") || var3.contains("desorientation"))) {
                return var6.contains("каст звуковая волна") || var6.contains("звуковая волна");
            } else if (var4.equals("dried_kelp") && (var3.contains("пласт") || var3.contains("stratum"))) {
                return var6.contains("каст нерушимая стена") || var6.contains("нерушимая стена");
            } else if (var3.contains("отмычка") && var6.contains("с сферами")) {
                return true;
            } else {
                return var3.contains("божье касание") && 
                    var6.contains("может добыть спавнер") ? true : var3.contains("мощный удар") && 
                    var6.contains("может разрушить бедрок");
            }
        } else {
            return false;
        }
    }

    private static boolean matchDeltaCrusherLeggings(AuctionListing auctionListing, String var1) {
        if (!hasOriginalItemMarker(auctionListing.lore)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "protection", 5) && !checkEnch(auctionListing, var1, "защита", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "fire_protection", 5) && !checkEnch(auctionListing, var1, "огнестойкость", 5)) {
            return false;
        } else if (!checkEnch(auctionListing, var1, "blast_protection", 5) && !checkEnch(auctionListing, var1, "взрывоустойчивость", 5)) {
            return false;
        } else {
            return !checkEnch(auctionListing, var1, "projectile_protection", 5) && 
                !checkEnch(auctionListing, var1, "снарядов", 5) ? false : !hasEnch(auctionListing, var1, "thorns") && 
                !hasEnch(auctionListing, var1, "шипы");
        }
    }

    public static FunTimeTalisman resolveFunTimeTalisman(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return null;
        } else if (auctionItemRule.donItem instanceof FunTime funTime) {
            return switch(funTime) {
                case DARKNESS_TALISMAN ->
                    FunTimeTalisman.DARKNESS;
                case WHIRLWIND_TALISMAN ->
                    FunTimeTalisman.WHIRLWIND;
                case DEMON_TALISMAN ->
                    FunTimeTalisman.DEMON;
                case DISCORD_TALISMAN ->
                    FunTimeTalisman.DISCORD;
                case FURY_TALISMAN ->
                    FunTimeTalisman.FURY;
                case CRUSHER_TALISMAN ->
                    FunTimeTalisman.CRUSHER;
                case PUNISHER_TALISMAN ->
                    FunTimeTalisman.PUNISHER;
                case TYRANT_TALISMAN ->
                    FunTimeTalisman.TYRANT;
                default ->
                    null;
            };
        } else {
            String var1 = normalizeId(auctionItemRule.itemId);
            if (!var1.isEmpty() && !var1.equals("totem_of_undying")) {
                return null;
            } else {
                String var5 = ((auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "")).toLowerCase(Locale.ROOT);
                String var3 = AuctionText.normalize(var5);
                if (!var3.contains("талисман") && !var1.equals("totem_of_undying")) {
                    return null;
                } else if (var3.contains("демон")) {
                    return FunTimeTalisman.DEMON;
                } else if (var3.contains("ярост")) {
                    return FunTimeTalisman.FURY;
                } else if (var3.contains("мрак")) {
                    return FunTimeTalisman.DARKNESS;
                } else if (var3.contains("вихр")) {
                    return FunTimeTalisman.WHIRLWIND;
                } else if (var3.contains("раздор")) {
                    return FunTimeTalisman.DISCORD;
                } else if (var3.contains("тиран")) {
                    return FunTimeTalisman.TYRANT;
                } else if (!var3.contains("крушител") && 
                    !var3.contains("круш") && 
                    !var3.contains("krush") && 
                    (!var3.contains("кру") || 
                    !var3.contains("ител"))) {
                    return !var3.contains("карател") && 
                        !var3.contains("карат") && 
                        !var3.contains("карая") && 
                        !var3.contains("karat") ? null : FunTimeTalisman.PUNISHER;
                } else {
                    return FunTimeTalisman.CRUSHER;
                }
            }
        }
    }

    public static boolean isGearItem(String var0) {
        if (var0 == null) {
            return false;
        } else {
            String var1 = normalizeId(var0);
            return var1.endsWith("_helmet") || 
                var1.endsWith("_chestplate") || 
                var1.endsWith("_leggings") || 
                var1.endsWith("_boots") || 
                var1.equals("turtle_helmet") || 
                var1.equals("elytra") ? true : var1.endsWith("_sword") || 
                var1.endsWith("_axe") || 
                var1.endsWith("_pickaxe") || 
                var1.endsWith("_shovel") || 
                var1.endsWith("_hoe") || 
                var1.equals("mace") || 
                var1.equals("bow") || 
                var1.equals("crossbow") || 
                var1.equals("trident") || 
                var1.equals("shield");
        }
    }

    private static boolean verifiedGoldenSpawner(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        if ("spawner".equals(normalizeId(auctionItemRule.itemId)) && "spawner".equals(normalizeId(auctionListing.itemId))) {
            String var2 = AuctionText.normalize(auctionItemRule.displayName);
            String var3 = AuctionText.normalize(auctionListing.name);
            String var4 = AuctionText.normalize(auctionListing.lore);
            return var2.contains("золотой спавнер") && 
                var3.contains("золотой спавнер") && 
                var4.contains("виртуально фармит мобов") && 
                var4.contains("без спавна сущностей");
        } else {
            return false;
        }
    }

    public static boolean requiresOriginalMarker(AuctionItemRule auctionItemRule, AuctionListing auctionListing) {
        String var2 = auctionItemRule != null ? normalizeId(auctionItemRule.itemId) : "";
        String var3 = auctionListing != null ? normalizeId(auctionListing.itemId) : "";
        boolean var4 = isGearItem(var3) || isGearItem(var2);
        String var5 = ((auctionItemRule != null && 
            auctionItemRule.displayName != null ? auctionItemRule.displayName : "") + " " + (auctionItemRule != null && 
            auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery : "") + " " + (auctionListing != null && 
            auctionListing.name != null ? auctionListing.name : "")).toLowerCase(Locale.ROOT);
        String var6 = AuctionText.normalize(var5);
        boolean var7 = var6.contains("крушител") || 
            var6.contains("карател") || 
            var6.contains("титан") || 
            var6.contains("афин") || 
            var6.contains("вихр") || 
            var6.contains("мрак") || 
            var6.contains("демон") || 
            var6.contains("раздор") || 
            var6.contains("ярост") || 
            var6.contains("арес") || 
            var6.contains("бести") || 
            var6.contains("гидр") || 
            var6.contains("икар") || 
            var6.contains("сатир") || 
            var6.contains("хаос") || 
            var6.contains("эрид");
        if (var4 && var7) {
            return true;
        } else {
            return auctionItemRule != null && 
                auctionItemRule.requireCustom && 
                var4 ? true : auctionItemRule != null && 
                auctionItemRule.donItem != null && 
                (auctionItemRule.donItem.category() == Category.ARMOR || 
                auctionItemRule.donItem.category() == Category.WEAPON);
        }
    }

    private static boolean checkEnch(AuctionListing auctionListing, String var1, String var2, int var3) {
        if (auctionListing.stack != null && !auctionListing.stack.isEmpty()) {
            ItemEnchantments itemEnchantments = auctionListing.stack.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantments != null) {
                for (Entry entry : itemEnchantments.entrySet()) {
                    String var7 = ((Holder<?>) entry.getKey()).unwrapKey()
                        .map(resourceKey -> resourceKey.identifier()
                        .getPath()
                        .toLowerCase(Locale.ROOT))
                        .orElse("");
                    if ((var7.equals(var2) || var7.endsWith(var2)) && entry.getIntValue() >= var3) {
                        return true;
                    }
                }
            }
        }
        String var8 = switch(var3) {
            case 1 ->
                " i";
            case 2 ->
                " ii";
            case 3 ->
                " iii";
            case 4 ->
                " iv";
            case 5 ->
                " v";
            default ->
                " " + var3;
            case 7 ->
                " vii";
            case 10 ->
                " x";
        };
        return var1.contains(var2 + var8) || var1.contains(var2 + " " + var3);
    }

    public static enum FunTimeSphere {

        CHAOS("хаос"),
        SATYR("сатир"),
        BEAST("бести"),
        ARES("арес"),
        HYDRA("гидр"),
        ICARUS("икар"),
        ATHENA("афин"),
        TITAN("титан"),
        ERIS("эрид");

        public final String stem;

        private FunTimeSphere(String stem) {
            this.stem = stem;
        }
    }

    public static enum FunTimeTalisman {

        DARKNESS("мрак", 1.0F),
        WHIRLWIND("вихр", 2.0F),
        DEMON("демон", 3.0F),
        DISCORD("раздор", 4.0F),
        FURY("ярост", 5.0F),
        CRUSHER("круш", 6.0F),
        PUNISHER("карат", 7.0F),
        TYRANT("тиран", 8.0F);

        public final float model;

        public final String stem;

        private FunTimeTalisman(String stem, float model) {
            this.stem = stem;
            this.model = model;
        }
    }
}
