package klodovka.klaifmvp.module.impl.misc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.server.item.DonorItemCatalog;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Category;
import klodovka.klaifmvp.server.item.DonorItemCatalog.DonItem;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Server;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class AuctionHelperModule extends Module {

    private static final Pattern PAGE_FRACTION = Pattern.compile("(?U)\\b\\d+\\s*/\\s*\\d+\\b");

    private static final Pattern AMOUNT = Pattern.compile("(?iu)(\\d+(?:[\\s\\u00A0,_.'’]\\d+)*)(?:\\s*([kкmмbб]))?");

    public final ModeSetting server = this.register(new ModeSetting("Server", "FunTime", "FunTime", "HolyWorld", "ReallyWorld"));

    private static final Pattern EXPIRED = Pattern.compile("(?Ui)\\b(?:ист[её]к|истекло|просрочен(?:а|о|ы)?|expired|outdated)\\b");

    public final BooleanSetting moreThanOne = this.register(new BooleanSetting("Больше одного", false));

    private static final Pattern LEGACY_FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");

    private static AbstractContainerScreen<?> cachedScreen = null;

    private static int cachedMenuHash = 0;

    private static long cachedMenuTime = 0L;

    public final BooleanSetting priceForOneItem = this.register(new BooleanSetting("Цена за 1 предмет", true));

    private static Map<Slot, Integer> cachedRanks = new HashMap<>();

    private static AbstractContainerScreen<?> lastAuctionScreen = null;

    private static int lastAuctionHash = 0;

    private static AuctionHelperModule instance;

    private static boolean lastAuctionResult = false;

    private static long lastAuctionCheckTime = 0L;

    public static boolean isAuctionTitle(String var0) {
        if (instance != null && instance.isEnabled() && var0 != null && !var0.isBlank()) {
            AuctionServer auctionServer = instance.selectedServer();
            return auctionServer.matchesTitle(var0) ? true : AuctionServer.FUNTIME.matchesTitle(var0) || 
                AuctionServer.HOLYWORLD.matchesTitle(var0) || 
                AuctionServer.REALLYWORLD.matchesTitle(var0);
        } else {
            return false;
        }
    }

    private static String getItemKey(ItemStack stack, AuctionServer auctionServer) {
        if (auctionServer.catalogue != null) {
            var optional = DonorItemCatalog.find(stack, auctionServer.catalogue);
            if (optional.isPresent()) {
                return "don:" + ((DonItem) optional.get()).server() + ":" + ((DonItem) optional.get()).displayName();
            }
        }
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        if (potionContents != null) {
            StringBuilder textBuilder = new StringBuilder("potion:").append(stack.getItem().toString());
            potionContents.potion()
                .ifPresent(holder -> textBuilder.append(';')
                .append(holder.unwrapKey()
                .map(resourceKey -> resourceKey.identifier()
                .toString())
                .orElse("")));
            potionContents.getAllEffects()
                .forEach(mobEffectInstance -> textBuilder.append(';')
                .append(mobEffectInstance.getDescriptionId())
                .append(':')
                .append(mobEffectInstance.getAmplifier())
                .append(':')
                .append(mobEffectInstance.getDuration()));
            textBuilder.append(';').append(DonorItemCatalog.normalizeName(stack.getHoverName().getString()));
            return textBuilder.toString();
        } else {
            ItemEnchantments enchantments = stack.getEnchantments();
            if (!enchantments.isEmpty()) {
                StringBuilder textBuilder2 = new StringBuilder("ench:").append(stack.getItem().toString());
                enchantments.entrySet()
                    .stream()
                    .sorted(Comparator.comparing(entry -> ((Holder<?>) entry.getKey()).unwrapKey()
                    .map(resourceKey2 -> resourceKey2.identifier()
                    .toString())
                    .orElse("")))
                    .forEach(entry2 -> {
                    String var2x = ((Holder<?>) entry2.getKey()).unwrapKey()
                        .map(resourceKey3 -> resourceKey3.identifier()
                        .getPath())
                        .orElse("");
                    textBuilder2.append(';').append(var2x).append(':').append(entry2.getIntValue());
                });
                return textBuilder2.toString();
            } else {
                return stack.has(DataComponents.CUSTOM_NAME) ? "custom:" + stack.getItem()
                    .toString() + ":" + DonorItemCatalog.normalizeName(stack.getHoverName()
                    .getString()) : "item:" + stack.getItem()
                    .toString();
            }
        }
    }

    private static String roman(int var0) {
        return switch(var0) {
            case 1 ->
                "I";
            case 2 ->
                "II";
            case 3 ->
                "III";
            case 4 ->
                "IV";
            case 5 ->
                "V";
            case 6 ->
                "VI";
            case 7 ->
                "VII";
            case 8 ->
                "VIII";
            case 9 ->
                "IX";
            case 10 ->
                "X";
            default ->
                String.valueOf(var0);
        };
    }

    public static boolean isAuctionScreen(AbstractContainerScreen<?> lastAuctionScreen2) {
        if (instance != null && instance.isEnabled() && lastAuctionScreen2 != null) {
            long lastAuctionCheckTime2 = System.currentTimeMillis();
            int lastAuctionHash2 = computeMenuHash(lastAuctionScreen2.getMenu());
            if (lastAuctionScreen2 == lastAuctionScreen && 
                lastAuctionHash2 == lastAuctionHash && 
                lastAuctionCheckTime2 - lastAuctionCheckTime < 250L) {
                return lastAuctionResult;
            } else {
                boolean lastAuctionResult2 = checkIsAuctionScreen(lastAuctionScreen2);
                lastAuctionScreen = lastAuctionScreen2;
                lastAuctionHash = lastAuctionHash2;
                lastAuctionCheckTime = lastAuctionCheckTime2;
                lastAuctionResult = lastAuctionResult2;
                return lastAuctionResult2;
            }
        } else {
            return false;
        }
    }

    public static int slotOverlayColor(String var0, ItemStack stack) {
        if (instance != null && instance.isEnabled() && isAuctionTitle(var0) && stack != null && !stack.isEmpty()) {
            AuctionServer auctionServer = detectServer(var0);
            if (auctionServer.extractPrice(stack) <= 0L && !auctionServer.hasListingMarker(stack)) {
                return 0;
            } else if (isOutdated(stack)) {
                return Colors.rgba(255, 52, 62, 105);
            } else {
                if (auctionServer != AuctionServer.REALLYWORLD) {
                    Optional<DonItem> optional = auctionServer.catalogue != null ? DonorItemCatalog.find(stack, auctionServer.catalogue) : Optional.empty();
                    if (optional.isPresent()) {
                        return categoryOverlay(((DonItem) optional.get()).category());
                    }
                    if (hasRealPotionEffects(stack, auctionServer, optional)) {
                        return Colors.rgba(185, 85, 255, 68);
                    }
                }
                return 0;
            }
        } else {
            return 0;
        }
    }

    private static ChatFormatting categoryFormatting(Category category) {
        return switch(category) {
            case WEAPON, COMBAT_ITEM, EXPLOSIVE ->
                ChatFormatting.RED;
            case ARMOR, TOOL ->
                ChatFormatting.BLUE;
            case POTION, SPHERE, CUSTOM_ENCHANTMENT ->
                ChatFormatting.LIGHT_PURPLE;
            case ARROW, BACKPACK ->
                ChatFormatting.AQUA;
            case TALISMAN ->
                ChatFormatting.GOLD;
            case RUNE ->
                ChatFormatting.GREEN;
            case MISC ->
                ChatFormatting.GRAY;
        };
    }

    public static int slotOverlayColor(AbstractContainerScreen<?> abstractContainerScreen, Slot slot) {
        if (instance == null || !instance.isEnabled() || abstractContainerScreen == null || slot == null || !slot.hasItem()) {
            return 0;
        } else if (!isAuctionScreen(abstractContainerScreen)) {
            return 0;
        } else {
            ItemStack item = slot.getItem();
            if (item.isEmpty()) {
                return 0;
            } else {
                AuctionServer auctionServer = instance.selectedServer();
                if (auctionServer.extractPrice(item) <= 0L && !auctionServer.hasListingMarker(item)) {
                    return 0;
                } else if (isOutdated(item)) {
                    return Colors.rgba(255, 52, 62, 105);
                } else {
                    int slotRank = getSlotRank(abstractContainerScreen, slot);
                    if (slotRank == 1) {
                        return Colors.rgba(0, 230, 80, 110);
                    } else {
                        if (instance.moreThanOne.getValue()) {
                            if (slotRank == 2) {
                                return Colors.rgba(255, 215, 0, 100);
                            }
                            if (slotRank == 3) {
                                return Colors.rgba(255, 140, 0, 100);
                            }
                        }
                        if (auctionServer != AuctionServer.REALLYWORLD) {
                            Optional<DonItem> optional = auctionServer.catalogue != null ? DonorItemCatalog.find(item, auctionServer.catalogue) : Optional.empty();
                            if (optional.isPresent()) {
                                return categoryOverlay(((DonItem) optional.get()).category());
                            }
                            if (hasRealPotionEffects(item, auctionServer, optional)) {
                                return Colors.rgba(185, 85, 255, 68);
                            }
                        }
                        return 0;
                    }
                }
            }
        }
    }

    private static int computeMenuHash(AbstractContainerMenu abstractContainerMenu) {
        int var1 = abstractContainerMenu.slots.size();
        for (Slot slot : abstractContainerMenu.slots) {
            if (slot.hasItem()) {
                ItemStack item = slot.getItem();
                var1 = 31 * var1 + item.getItem().hashCode() + item.getCount();
            }
        }
        return var1;
    }

    public static String formatPrice(long var0) {
        return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ');
    }

    public static AuctionServer detectServer(String var0) {
        if (instance != null) {
            return instance.selectedServer();
        } else if (var0 != null && !var0.isBlank()) {
            String var1 = DonorItemCatalog.normalizeName(var0);
            return !var1.contains("торговая площадка") && !var1.contains("holyworld") ? AuctionServer.FUNTIME : AuctionServer.HOLYWORLD;
        } else {
            return AuctionServer.FUNTIME;
        }
    }

    private static boolean hasRealPotionEffects(ItemStack stack, AuctionServer auctionServer, Optional<DonItem> optional) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) {
            return false;
        } else {
            ArrayList list = new ArrayList();
            potionContents.getAllEffects().forEach(list::add);
            if (list.isEmpty()) {
                return false;
            } else if (auctionServer == AuctionServer.HOLYWORLD && 
                optional.filter(donItem -> donItem.category() == Category.POTION)
                .isPresent() && 
                list.size() == 1) {
                MobEffectInstance first = (MobEffectInstance) list.getFirst();
                return !first.getDescriptionId().endsWith("instant_health") || first.getDuration() > 1;
            } else {
                return true;
            }
        }
    }

    // $VF: Removed empty exception range
    private static long parseAmount(String var0, String var1) {
        String var4 = var1 == null ? "" : var1.toLowerCase(Locale.ROOT);
        long var2 = switch(var4) {
            case "k", "к" ->
                1000L;
            case "m", "м" ->
                1000000L;
            case "b", "б" ->
                1000000000L;
            default ->
                1L;
        };
        try {
            if (var2 > 1L) {
                var4 = var0.replaceAll("[\\s\\u00A0_'’]", "");
                int var11 = Math.max(var4.lastIndexOf(46), var4.lastIndexOf(44));
                if (var11 >= 0 && var4.length() - var11 - 1 <= 2) {
                    double var6 = Double.parseDouble(var4.replace(',', '.'));
                    return Math.round(var6 * var2);
                }
            }
            var4 = var0.replaceAll("\\D", "");
            if (var4.isEmpty()) {
                return -1L;
            } else {
                long var12 = Long.parseLong(var4);
                return var2 != 1L && var12 > Long.MAX_VALUE / var2 ? Long.MAX_VALUE : var12 * var2;
            }
        } catch (NumberFormatException failure) {
            return -1L;
        }
    }

    private static boolean checkIsAuctionScreen(AbstractContainerScreen<?> abstractContainerScreen) {
        String string = abstractContainerScreen.getTitle().getString();
        if (isAuctionTitle(string)) {
            return true;
        } else {
            AbstractContainerMenu menu = abstractContainerScreen.getMenu();
            if (menu == null) {
                return false;
            } else {
                Minecraft client = Minecraft.getInstance();
                AuctionServer auctionServer = instance.selectedServer();
                for (Slot slot : menu.slots) {
                    if (slot != null && slot.hasItem() && (client.player == null || slot.container != client.player.getInventory())) {
                        ItemStack item = slot.getItem();
                        if (auctionServer.hasListingMarker(item) || auctionServer.extractPrice(item) > 0L) {
                            return true;
                        }
                    }
                }
                return false;
            }
        }
    }

    private static void appendPotionEffects(
        List<Component> texts, 
        ItemStack stack, 
        AuctionServer auctionServer, 
        Optional<DonItem> optional, 
        boolean var4) {
        if (hasRealPotionEffects(stack, auctionServer, optional)) {
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            if (potionContents != null) {
                texts.add(Component.literal("Эффекты:").withStyle(ChatFormatting.DARK_GRAY));
                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    String string = mobEffectInstance.getEffect().value().getDisplayName().getString();
                    String var9 = !var4 ? "" : (mobEffectInstance.isInfiniteDuration() ? "∞" : formatDuration(mobEffectInstance.getDuration()));
                    String var10 = var9.isEmpty() ? "" : " • " + var9;
                    texts.add(Component.literal(" • " + string + " " + roman(mobEffectInstance.getAmplifier() + 1) + var10)
                        .withStyle(mobEffectInstance.getEffect()
                        .value()
                        .getCategory()
                        .getTooltipFormatting()));
                }
            }
        }
    }

    public static List<Component> augmentTooltip(AbstractContainerScreen<?> abstractContainerScreen, ItemStack stack, List<Component> texts) {
        return abstractContainerScreen == null ? augmentTooltip("", stack, texts, null) : augmentTooltip(abstractContainerScreen.getTitle()
            .getString(), stack, texts, abstractContainerScreen);
    }

    public static boolean activeFor(String var0) {
        return instance != null && instance.isEnabled() && isAuctionTitle(var0);
    }

    private static int getSlotRank(AbstractContainerScreen<?> abstractContainerScreen, Slot slot) {
        if (instance != null && abstractContainerScreen != null && slot != null) {
            AbstractContainerMenu menu = abstractContainerScreen.getMenu();
            if (menu == null) {
                return 0;
            } else {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null && slot.container == client.player.getInventory()) {
                    return 0;
                } else {
                    var map = computeMenuRanks(abstractContainerScreen);
                    return map.getOrDefault(slot, 0);
                }
            }
        } else {
            return 0;
        }
    }

    private static List<Component> lore(ItemStack stack) {
        ItemLore itemLore = stack.get(DataComponents.LORE);
        return itemLore == null ? List.of() : itemLore.lines();
    }

    public static long extractPrice(ItemStack stack) {
        return instance == null ? -1L : instance.selectedServer().extractPrice(stack);
    }

    private static Map<Slot, Integer> computeMenuRanks(AbstractContainerScreen<?> cachedScreen2) {
        AbstractContainerMenu menu = cachedScreen2.getMenu();
        if (menu == null) {
            return Map.of();
        } else {
            long cachedMenuTime2 = System.currentTimeMillis();
            int cachedMenuHash2 = computeMenuHash(menu);
            if (cachedScreen2 == cachedScreen && cachedMenuHash2 == cachedMenuHash && cachedMenuTime2 - cachedMenuTime < 250L) {
                return cachedRanks;
            } else {
                Minecraft client = Minecraft.getInstance();
                AuctionServer auctionServer = instance != null ? instance.selectedServer() : detectServer(cachedScreen2.getTitle()
                    .getString());
                boolean var7 = auctionServer == AuctionServer.REALLYWORLD;
                ArrayList<SlotPrice> slotPrices = new ArrayList();
                HashMap<String, List<SlotPrice>> map = new HashMap();
                for (Slot slot : menu.slots) {
                    if (slot != null && slot.hasItem() && (client.player == null || slot.container != client.player.getInventory())) {
                        ItemStack item = slot.getItem();
                        if (!item.isEmpty() && !isOutdated(item)) {
                            long totalPrice = auctionServer.extractPrice(item);
                            if (totalPrice > 0L) {
                                int var15 = Math.max(1, item.getCount());
                                double unitPrice = instance != null && 
                                    instance.priceForOneItem.getValue() ? (double) totalPrice / var15 : totalPrice;
                                SlotPrice slotPrice = new SlotPrice(slot, item, unitPrice, totalPrice);
                                if (var7) {
                                    slotPrices.add(slotPrice);
                                } else {
                                    String itemKey = getItemKey(item, auctionServer);
                                    map.computeIfAbsent(itemKey, var0x -> new ArrayList<>()).add(slotPrice);
                                }
                            }
                        }
                    }
                }
                HashMap<Slot, Integer> cachedRanks2 = new HashMap();
                boolean var23 = instance != null && instance.moreThanOne.getValue();
                if (var7) {
                    if (!slotPrices.isEmpty()) {
                        slotPrices.sort(Comparator.comparingDouble(slotPrice2 -> slotPrice2.unitPrice));
                        double var24 = ((SlotPrice) slotPrices.get(0)).unitPrice;
                        double var14 = -1.0;
                        double var28 = -1.0;
                        for (SlotPrice slotPrice3 : slotPrices) {
                            if (Math.abs(slotPrice3.unitPrice - var24) < 0.001) {
                                cachedRanks2.put(slotPrice3.slot, 1);
                            } else if (var23) {
                                if (var14 < 0.0 || Math.abs(slotPrice3.unitPrice - var14) < 0.001) {
                                    var14 = slotPrice3.unitPrice;
                                    cachedRanks2.put(slotPrice3.slot, 2);
                                } else if (var28 < 0.0 || Math.abs(slotPrice3.unitPrice - var28) < 0.001) {
                                    var28 = slotPrice3.unitPrice;
                                    cachedRanks2.put(slotPrice3.slot, 3);
                                }
                            }
                        }
                    }
                } else {
                    for (List<SlotPrice> slotPrices2 : map.values()) {
                        if (slotPrices2.size() >= 2) {
                            slotPrices2.sort(Comparator.comparingDouble(slotPrice4 -> slotPrice4.unitPrice));
                            double var27 = ((SlotPrice) slotPrices2.get(0)).unitPrice;
                            double var29 = -1.0;
                            double var31 = -1.0;
                            for (SlotPrice slotPrice5 : slotPrices2) {
                                if (Math.abs(slotPrice5.unitPrice - var27) < 0.001) {
                                    cachedRanks2.put(slotPrice5.slot, 1);
                                } else if (var23) {
                                    if (var29 < 0.0 || Math.abs(slotPrice5.unitPrice - var29) < 0.001) {
                                        var29 = slotPrice5.unitPrice;
                                        cachedRanks2.put(slotPrice5.slot, 2);
                                    } else if (var31 < 0.0 || Math.abs(slotPrice5.unitPrice - var31) < 0.001) {
                                        var31 = slotPrice5.unitPrice;
                                        cachedRanks2.put(slotPrice5.slot, 3);
                                    }
                                }
                            }
                        }
                    }
                }
                cachedScreen = cachedScreen2;
                cachedMenuHash = cachedMenuHash2;
                cachedMenuTime = cachedMenuTime2;
                cachedRanks = cachedRanks2;
                return cachedRanks2;
            }
        }
    }

    private static String formatDuration(int var0) {
        if (var0 <= 0) {
            return "";
        } else {
            long var1 = Math.max(1L, (var0 + 19L) / 20L);
            long var3 = var1 / 3600L;
            long var5 = var1 % 3600L / 60L;
            long var7 = var1 % 60L;
            return var3 > 0L ? String.format(
                Locale.ROOT, 
                "%d:%02d:%02d", 
                var3, 
                var5, 
                var7) : String.format(Locale.ROOT, "%d:%02d", var5, var7);
        }
    }

    public static boolean isOutdated(ItemStack stack) {
        for (Component text : lore(stack)) {
            String string = text.getString();
            String var4 = LEGACY_FORMATTING.matcher(string).replaceAll("");
            String var5 = DonorItemCatalog.normalizeName(var4);
            if (!var5.contains("истекает через") && 
                !var5.contains("время действия") && 
                !var5.contains("истекает") && 
                (EXPIRED.matcher(var4)
                .find() || 
                var5.contains("снят с продажи") || 
                var5.contains("уже куплен") || 
                var5.contains("лот просрочен") || 
                var5.contains("срок истек") || 
                var5.contains("товар недоступен") || 
                var5.contains("listing unavailable"))) {
                return true;
            }
        }
        return false;
    }

    public AuctionServer selectedServer() {
        if (this.server.is("HolyWorld")) {
            return AuctionServer.HOLYWORLD;
        } else {
            return this.server.is("ReallyWorld") ? AuctionServer.REALLYWORLD : AuctionServer.FUNTIME;
        }
    }

    private static int categoryOverlay(Category category) {
        return switch(category) {
            case WEAPON ->
                Colors.rgba(255, 74, 84, 62);
            case ARMOR ->
                Colors.rgba(70, 145, 255, 62);
            case COMBAT_ITEM, EXPLOSIVE ->
                Colors.rgba(255, 130, 45, 68);
            case POTION ->
                Colors.rgba(190, 80, 255, 72);
            case ARROW ->
                Colors.rgba(55, 210, 255, 68);
            case TALISMAN ->
                Colors.rgba(255, 205, 55, 72);
            case SPHERE ->
                Colors.rgba(215, 100, 255, 72);
            case CUSTOM_ENCHANTMENT ->
                Colors.rgba(170, 105, 255, 62);
            case RUNE ->
                Colors.rgba(85, 255, 145, 62);
            case BACKPACK ->
                Colors.rgba(50, 190, 205, 58);
            case TOOL ->
                Colors.rgba(90, 180, 255, 58);
            case MISC ->
                Colors.rgba(210, 210, 220, 42);
        };
    }

    private static List<Component> augmentTooltip(String var0, ItemStack stack, List<Component> texts, AbstractContainerScreen<?> abstractContainerScreen) {
        if (instance != null && instance.isEnabled() && stack != null && !stack.isEmpty() && texts != null) {
            if (abstractContainerScreen != null ? isAuctionScreen(abstractContainerScreen) : isAuctionTitle(var0)) {
                AuctionServer auctionServer = instance.selectedServer();
                long var5 = auctionServer.extractPrice(stack);
                if (var5 <= 0L && !auctionServer.hasListingMarker(stack)) {
                    return texts;
                } else {
                    ArrayList<Component> texts2 = new ArrayList(texts);
                    Optional<DonItem> optional = auctionServer.catalogue != null ? DonorItemCatalog.find(stack, auctionServer.catalogue) : Optional.empty();
                    optional.ifPresent(donItem -> insertDonItemInfo(texts2, donItem));
                    if (instance.priceForOneItem.getValue() && var5 > 0L && stack.getCount() > 1) {
                        long var9 = Math.max(1L, var5 / stack.getCount());
                        auctionServer.insertAfterPrice(texts2, Component.literal(auctionServer.unitPriceLabel(formatPrice(var9))));
                    }
                    appendPotionEffects(texts2, stack, auctionServer, optional, true);
                    if (abstractContainerScreen != null && !isOutdated(stack)) {
                        int stackRankOnScreen = getStackRankOnScreen(abstractContainerScreen, stack);
                        MutableComponent text = null;
                        if (stackRankOnScreen == 1) {
                            text = Component.literal("§a✔ Самый выгодный лот");
                        } else if (instance.moreThanOne.getValue()) {
                            if (stackRankOnScreen == 2) {
                                text = Component.literal("§e✔ 2-й по выгоде лот");
                            } else if (stackRankOnScreen == 3) {
                                text = Component.literal("§6✔ 3-й по выгоде лот");
                            }
                        }
                        if (text != null) {
                            int var11 = -1;
                            for (int index = 0; index < texts2.size(); index++) {
                                String var13 = DonorItemCatalog.normalizeName(((Component) texts2.get(index)).getString());
                                if (var13.contains("нажмите чтобы купить") || 
                                    var13.contains("click to buy") || 
                                    var13.contains("купить сейчас")) {
                                    var11 = index;
                                    break;
                                }
                            }
                            if (var11 >= 0) {
                                texts2.add(var11, text);
                            } else {
                                texts2.add(text);
                            }
                        }
                    }
                    return texts2;
                }
            } else {
                return texts;
            }
        } else {
            return texts;
        }
    }

    private static long parseLargestAmount(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = LEGACY_FORMATTING.matcher(var0).replaceAll("");
            long var2 = -1L;
            Matcher matcher = AMOUNT.matcher(var1);
            while (matcher.find()) {
                long amount = parseAmount(matcher.group(1), matcher.group(2));
                var2 = Math.max(var2, amount);
            }
            if (var2 <= 0L) {
                OptionalLong optionalLong = ServerAmounts.largestAmount(var1);
                if (optionalLong.isPresent()) {
                    var2 = Math.max(var2, optionalLong.getAsLong());
                }
            }
            return var2;
        } else {
            return -1L;
        }
    }

    private static void insertDonItemInfo(List<Component> texts, DonItem donItem) {
        String var2 = donItem.server() == Server.FUNTIME ? "FunTime" : "HolyWorld";
        String var3 = var2 + " • " + donItem.displayName();
        if (!texts.stream().anyMatch(text -> text.getString().equals(var3))) {
            texts.add(Math.min(1, texts.size()), Component.literal(var3).withStyle(categoryFormatting(donItem.category())));
        }
    }

    public static List<Component> augmentTooltip(String var0, ItemStack stack, List<Component> texts) {
        return augmentTooltip(var0, stack, texts, null);
    }

    public AuctionHelperModule() {
        super("AuctionHelper", "Подсветка выгодных лотов и цен на аукционе FunTime / HolyWorld / ReallyWorld", ModuleCategory.MISC, -1);
        instance = this;
    }

    private static int getStackRankOnScreen(AbstractContainerScreen<?> abstractContainerScreen, ItemStack stack) {
        if (abstractContainerScreen == null) {
            return 0;
        } else {
            var map = computeMenuRanks(abstractContainerScreen);
            Slot hoveredSlot = ((AbstractContainerScreenAccessor) abstractContainerScreen).getHoveredSlot();
            if (hoveredSlot != null && map.containsKey(hoveredSlot)) {
                return (Integer) map.get(hoveredSlot);
            } else {
                for (java.util.Map.Entry entry : map.entrySet()) {
                    if (((Slot) entry.getKey()).getItem() == stack) {
                        return (Integer) entry.getValue();
                    }
                }
                return 0;
            }
        }
    }

    public static enum AuctionServer {

        FUNTIME(Server.FUNTIME), HOLYWORLD(Server.HOLYWORLD), REALLYWORLD(null);

        public final Server catalogue;

        public boolean hasListingMarker(ItemStack stack) {
            for (Component text : AuctionHelperModule.lore(stack)) {
                String var4 = AuctionHelperModule.LEGACY_FORMATTING.matcher(text.getString()).replaceAll("");
                String var5 = DonorItemCatalog.normalizeName(var4);
                if (var5.contains("нажмите чтобы купить") || 
                    var5.contains("нажмите для покупки") || 
                    var5.contains("нажмите лкм") || 
                    var5.contains("нажмите") || 
                    var5.contains("продавец") || 
                    var5.contains("seller") || 
                    var5.contains("click to buy") || 
                    var5.contains("купить сейчас") || 
                    var5.contains("истекает через") || 
                    var5.contains("время действия") || 
                    var5.contains("истекает")) {
                    return true;
                }
            }
            return false;
        }

        public String unitPriceLabel(String var1) {
            if (this == FUNTIME) {
                return "$ За штуку: $" + var1;
            } else {
                return this == REALLYWORLD ? "§7Цена за 1 шт: §6" + var1 : "Цена за штуку: " + var1;
            }
        }

        public boolean isPriceLine(String var1) {
            if (var1 != null && !var1.isBlank()) {
                String var2 = AuctionHelperModule.LEGACY_FORMATTING.matcher(var1).replaceAll("");
                String var3 = DonorItemCatalog.normalizeName(var2);
                return !var3.contains("продавец") && 
                    !var3.contains("seller") && 
                    !var3.contains("истекает") ? var3.contains("цена") || 
                    var3.contains("стоимост") || 
                    var3.contains("купить") || 
                    var3.contains("price") || 
                    var3.contains("cost") || 
                    var3.contains("монет") || 
                    var3.contains("за штуку") || 
                    var3.contains("за 1 шт") || 
                    var2.contains("$") || 
                    var2.contains("⛃") || 
                    var2.contains("₽") : false;
            } else {
                return false;
            }
        }

        public void insertAfterPrice(List<Component> texts, Component text) {
            for (int index = 0; index < texts.size(); index++) {
                if (this.isPriceLine(((Component) texts.get(index)).getString())) {
                    texts.add(index + 1, text);
                    return;
                }
            }
            texts.add(text);
        }

        private AuctionServer(Server catalogue) {
            this.catalogue = catalogue;
        }

        public long extractPrice(ItemStack stack) {
            long var2 = -1L;
            for (Component text : AuctionHelperModule.lore(stack)) {
                String string = text.getString();
                if (this.isPriceLine(string)) {
                    var2 = Math.max(var2, AuctionHelperModule.parseLargestAmount(string));
                }
            }
            if (var2 <= 0L) {
                OptionalLong optionalLong = AuctionLore.listingPrice(stack);
                if (optionalLong.isPresent()) {
                    var2 = optionalLong.getAsLong();
                }
            }
            return var2;
        }

        public boolean matchesTitle(String var1) {
            if (var1 != null && !var1.isBlank()) {
                String var2 = AuctionHelperModule.LEGACY_FORMATTING.matcher(var1).replaceAll("");
                String var3 = DonorItemCatalog.normalizeName(var2);
                if (!var3.contains("донат магазин") && 
                    !var3.contains("все для pvp") && 
                    !var3.startsWith("помощь") && 
                    !var3.contains("премиум магазин")) {
                    boolean var4 = var3.contains("аукцион") || 
                        var3.contains("auction") || 
                        var3.contains("поиск") || 
                        var3.contains("search");
                    if (this == REALLYWORLD) {
                        return var4 || var3.contains("рынок") || var3.contains("товары") || var3.contains("лоты");
                    } else {
                        return this == FUNTIME ? var4 || 
                            var1.contains("漢:") || 
                            var1.contains(":") && 
                            AuctionHelperModule.PAGE_FRACTION.matcher(var1)
                            .find() : var4 || 
                            var3.contains("торговая площадка");
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    record SlotPrice(Slot slot, ItemStack stack, double unitPrice, long totalPrice) {
    }
}
