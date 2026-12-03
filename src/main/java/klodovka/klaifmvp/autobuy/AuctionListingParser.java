package klodovka.klaifmvp.autobuy;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class AuctionListingParser {

    private static final Pattern UNIT_PRICE = Pattern.compile("(?iu)(?:цена\\s+за\\s+(?:1\\s*)?(?:ед|шт)\\.?|за\\s+(?:1\\s*)?(?:ед|шт)\\.?|\\(по|по)\\s*[:\\s]*[\\$€₽₴]?\\s*([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]*)[\\$€₽₴]?");

    private static final Pattern TOTAL_PRICE = Pattern.compile("(?iu)(?:^|\\n|\\r)[^\\n\\r0-9]*?(?:цена|стоимость|купить(?:\\s+за)?)\\s*[:\\s]*[\\$€₽₴]?\\s*([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]*)[\\$€₽₴]?");

    private static final Pattern DOLLAR_LINE_PRICE = Pattern.compile("(?iu)(?:^|\\n|\\r)[^\\n\\r0-9]*?\\$\\s*([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]+)");

    private static final Pattern TRAILING_DOLLAR_PRICE = Pattern.compile("(?iu)(?:^|\\n|\\r)[^\\n\\r0-9]*?([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]+)\\s*\\$");

    private static final Pattern FALLBACK_PRICE = Pattern.compile("(?iu)(?:цена|стоимость|купить)[^0-9\\n\\r]*?([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]*)");

    private static final Pattern DURABILITY = Pattern.compile("(?iu)(?:прочность|прочка|durability)[^\\d]*([\\d]+)\\s*%");

    private static final Pattern ITEM_ID = Pattern.compile("(minecraft|[a-z_]+):([a-z0-9_]+)");

    private static final Pattern SELLER = Pattern.compile("(?iu)(?:продавец|seller|игрок|владелец)[:\\s]+([A-Za-z0-9_]{2,32})");

    public static long number(Pattern pattern, String var1) {
        Matcher matcher = pattern.matcher(var1);
        if (!matcher.find()) {
            return -1L;
        } else {
            String var3 = matcher.group(1).replaceAll("[,\\.\\s\\u00A0\\u202F\\u2007\\u2009]+", "");
            if (var3.isEmpty()) {
                return -1L;
            } else {
                try {
                    return Long.parseLong(var3);
                } catch (NumberFormatException failure) {
                    return -1L;
                }
            }
        }
    }

    private static String text(Tag tag) {
        if (tag == null) {
            return "";
        } else {
            String var1 = tag.toString();
            if (!(tag instanceof StringTag)) {
                if (!var1.isEmpty()) {
                    char var2 = var1.charAt(var1.length() - 1);
                    if ("bBsSlLfFdD".indexOf(var2) >= 0 && var1.length() > 1) {
                        String var3 = var1.substring(0, var1.length() - 1);
                        if (var3.matches("-?\\d+(\\.\\d+)?")) {
                            return var3;
                        }
                    }
                }
                return var1;
            } else {
                if (var1.length() >= 2 && var1.charAt(0) == '"' && var1.charAt(var1.length() - 1) == '"') {
                    var1 = var1.substring(1, var1.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
                } else if (var1.length() >= 2 && var1.charAt(0) == '\'' && var1.charAt(var1.length() - 1) == '\'') {
                    var1 = var1.substring(1, var1.length() - 1).replace("\\'", "'").replace("\\\\", "\\");
                }
                return var1;
            }
        }
    }

    private static int durability(ItemStack stack, String var1) {
        Matcher matcher = DURABILITY.matcher(var1);
        if (matcher.find()) {
            try {
                return clampPercent(Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException failure) {
            }
        }
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            int var3 = stack.getMaxDamage() - stack.getDamageValue();
            return clampPercent((int) Math.round(var3 * 100.0 / stack.getMaxDamage()));
        } else {
            return 100;
        }
    }

    private static void appendTooltip(StringBuilder textBuilder, ItemStack stack) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.level == null) {
                return;
            }
            var tooltipLines = stack.getTooltipLines(TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
            for (int index = 1; index < tooltipLines.size(); index++) {
                textBuilder.append(AuctionText.foldFancyFont(AuctionText.stripFormatting(((Component) tooltipLines.get(index)).getString())))
                    .append('\n');
            }
        } catch (Throwable failure) {
        }
    }

    private AuctionListingParser() {
    }

    private static Set<String> potionEffects(ItemStack stack) {
        HashSet<String> set = new HashSet();
        try {
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            if (potionContents != null) {
                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    set.add(mobEffectInstance.getEffect().getRegisteredName());
                }
            }
        } catch (Throwable failure) {
        }
        return set;
    }

    public static AuctionListing parse(int slot, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            if (stack.getItem() == Items.BARRIER) {
                return AuctionListing.barrier(slot);
            } else {
                String name = AuctionText.foldFancyFont(AuctionText.stripFormatting(stack.getHoverName().getString()));
                StringBuilder textBuilder = new StringBuilder();
                ItemLore itemLore = stack.get(DataComponents.LORE);
                if (itemLore != null && !itemLore.lines().isEmpty()) {
                    for (Component text : itemLore.lines()) {
                        textBuilder.append(AuctionText.foldFancyFont(AuctionText.stripFormatting(text.getString()))).append('\n');
                    }
                }
                String var20 = textBuilder.toString();
                long unitPrice = number(UNIT_PRICE, var20);
                long totalPrice2 = totalPrice(var20);
                if (unitPrice <= 0L && totalPrice2 <= 0L) {
                    appendTooltip(textBuilder, stack);
                    var20 = textBuilder.toString();
                    unitPrice = number(UNIT_PRICE, var20);
                    totalPrice2 = totalPrice(var20);
                }
                String itemId2 = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (stack.getItem() == Items.PAPER) {
                    String var11 = itemId(var20);
                    if (var11 != null) {
                        itemId2 = var11;
                    }
                }
                int count = stack.getCount();
                if (unitPrice <= 0L && totalPrice2 > 0L && count > 0) {
                    unitPrice = totalPrice2 / count;
                }
                if (totalPrice2 <= 0L && unitPrice > 0L && count > 0) {
                    totalPrice2 = unitPrice * count;
                }
                if (unitPrice <= 0L) {
                    return null;
                } else {
                    int durability2 = durability(stack, var20);
                    String var13 = "";
                    Matcher matcher = SELLER.matcher(var20);
                    if (matcher.find()) {
                        var13 = matcher.group(1);
                    }
                    HashMap map = new HashMap();
                    HashSet set = new HashSet();
                    HashMap map2 = new HashMap();
                    boolean hasMarkers = markers(stack, map, set, map2);
                    AuctionListing auctionListing = new AuctionListing(
                        slot, 
                        itemId2, 
                        name, 
                        var20, 
                        var13, 
                        count, 
                        unitPrice, 
                        totalPrice2, 
                        durability2, 
                        false, 
                        hasMarkers, 
                        map, 
                        set, 
                        map2);
                    auctionListing.potionEffects = potionEffects(stack);
                    auctionListing.damageable = stack.isDamageableItem();
                    auctionListing.hasMending = hasMending(stack, var20);
                    auctionListing.stack = stack.copy();
                    return auctionListing;
                }
            }
        } else {
            return null;
        }
    }

    private static int clampPercent(int var0) {
        return Math.max(0, Math.min(100, var0));
    }

    public static boolean hasMending(ItemStack stack, String var1) {
        if (var1 != null && !var1.isEmpty()) {
            String var2 = AuctionText.normalize(var1);
            if (var2.contains("починка") || var2.contains("mending")) {
                return true;
            }
        }
        if (stack != null && !stack.isEmpty()) {
            try {
                ItemEnchantments itemEnchantments = stack.get(DataComponents.ENCHANTMENTS);
                if (itemEnchantments != null) {
                    for (Entry entry : itemEnchantments.entrySet()) {
                        String registeredName = ((Holder<?>) entry.getKey()).getRegisteredName();
                        if (registeredName.contains("mending") || registeredName.contains("починка")) {
                            return true;
                        }
                    }
                }
            } catch (Throwable failure) {
            }
            try {
                ItemEnchantments itemEnchantments2 = stack.get(DataComponents.STORED_ENCHANTMENTS);
                if (itemEnchantments2 != null) {
                    for (Entry entry2 : itemEnchantments2.entrySet()) {
                        String registeredName2 = ((Holder<?>) entry2.getKey()).getRegisteredName();
                        if (registeredName2.contains("mending") || registeredName2.contains("починка")) {
                            return true;
                        }
                    }
                }
            } catch (Throwable failure2) {
            }
        }
        return false;
    }

    private static long totalPrice(String var0) {
        long var1 = number(TOTAL_PRICE, var0);
        if (var1 <= 0L) {
            var1 = number(FALLBACK_PRICE, var0);
        }
        if (var1 <= 0L) {
            var1 = number(DOLLAR_LINE_PRICE, var0);
        }
        if (var1 <= 0L) {
            var1 = number(TRAILING_DOLLAR_PRICE, var0);
        }
        return var1;
    }

    public static AuctionListing parseForMatch(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.getItem() != Items.BARRIER) {
            String name = AuctionText.stripFormatting(stack.getHoverName().getString());
            StringBuilder textBuilder = new StringBuilder();
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null && !itemLore.lines().isEmpty()) {
                for (Component text : itemLore.lines()) {
                    textBuilder.append(AuctionText.stripFormatting(text.getString())).append('\n');
                }
            } else {
                try {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player != null && client.level != null) {
                        var tooltipLines = stack.getTooltipLines(TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
                        if (tooltipLines != null && tooltipLines.size() > 1) {
                            for (int index = 1; index < tooltipLines.size(); index++) {
                                textBuilder.append(AuctionText.stripFormatting(((Component) tooltipLines.get(index)).getString()))
                                    .append('\n');
                            }
                        }
                    }
                } catch (Throwable failure) {
                }
            }
            String var14 = textBuilder.toString();
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            int durability2 = durability(stack, var14);
            HashMap map = new HashMap();
            HashSet set = new HashSet();
            HashMap map2 = new HashMap();
            boolean hasMarkers = markers(stack, map, set, map2);
            AuctionListing auctionListing = new AuctionListing(
                -1, 
                itemId, 
                name, 
                var14, 
                "", 
                stack.getCount(), 
                0L, 
                0L, 
                durability2, 
                false, 
                hasMarkers, 
                map, 
                set, 
                map2);
            auctionListing.potionEffects = potionEffects(stack);
            auctionListing.damageable = stack.isDamageableItem();
            auctionListing.hasMending = hasMending(stack, var14);
            auctionListing.stack = stack.copy();
            return auctionListing;
        } else {
            return null;
        }
    }

    private static String itemId(String var0) {
        Matcher matcher = ITEM_ID.matcher(var0);
        return matcher.find() ? matcher.group(0) : null;
    }

    private static boolean markers(ItemStack stack, Map<String, String> map, Set<String> set, Map<String, String> map2) {
        boolean var4 = false;
        try {
            if (stack.get(DataComponents.CUSTOM_NAME) != null) {
                var4 = true;
            }
        } catch (Throwable failure) {
        }
        try {
            ItemEnchantments itemEnchantments = stack.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantments != null && !itemEnchantments.isEmpty()) {
                var4 = true;
            }
        } catch (Throwable failure2) {
        }
        try {
            CustomModelData customModelData = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            if (customModelData != null && !customModelData.floats().isEmpty()) {
                int var6 = Math.round(customModelData.getFloat(0));
                map2.put("CustomModelData", String.valueOf(var6));
                var4 = true;
            }
        } catch (Throwable failure3) {
        }
        try {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData == null || customData.isEmpty()) {
                return var4;
            }
            var4 = true;
            CompoundTag compoundTag = customData.copyTag();
            if (compoundTag == null) {
                return var4;
            }
            if (compoundTag.contains("CustomModelData")) {
                try {
                    float var7 = compoundTag.getFloat("CustomModelData").orElse(0.0F);
                    map2.put("CustomModelData", String.valueOf(Math.round(var7)));
                } catch (Throwable failure4) {
                }
            }
            if (compoundTag.get("PublicBukkitValues") instanceof CompoundTag compoundTag2) {
                for (String var9 : compoundTag2.keySet()) {
                    String var10 = text(compoundTag2.get(var9));
                    map.put(var9, var10);
                    if (var9.contains(":")) {
                        map.put(var9.substring(var9.indexOf(58) + 1), var10);
                    }
                }
            }
            Tag tag = compoundTag.get("Enchantments");
            if (tag instanceof ListTag) {
                for (Tag tag2 : (ListTag) tag) {
                    if (tag2 instanceof CompoundTag compoundTag3) {
                        Tag tag3 = compoundTag3.get("id");
                        if (tag3 != null) {
                            String var13 = text(tag3);
                            if (var13 != null && !var13.isEmpty() && !var13.startsWith("minecraft:")) {
                                set.add(var13);
                            }
                        }
                    }
                }
            }
            for (String var29 : compoundTag.keySet()) {
                if (!var29.equals("PublicBukkitValues") && 
                    !var29.equals("Enchantments") && 
                    !var29.equals("display") && 
                    !var29.equals("HideFlags") && 
                    !var29.startsWith("VV|")) {
                    Tag tag4 = compoundTag.get(var29);
                    if (tag4 != null) {
                        if (tag4 instanceof CompoundTag compoundTag4) {
                            for (String var34 : compoundTag4.keySet()) {
                                Tag tag5 = compoundTag4.get(var34);
                                if (tag5 != null && !(tag5 instanceof CompoundTag) && !(tag5 instanceof ListTag)) {
                                    map2.put(var29 + "." + var34, text(tag5));
                                }
                            }
                        } else if (!(tag4 instanceof ListTag)) {
                            map2.put(var29, text(tag4));
                        }
                    }
                }
            }
        } catch (Throwable failure5) {
        }
        return var4;
    }
}
