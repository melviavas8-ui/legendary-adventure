package klodovka.klaifmvp.server.item;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

public final class DonorItemCatalog {

    private static final Pattern LEGACY_FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");

    private static final Pattern DECORATIVE_X = Pattern.compile("(?iu)(^|\\s)[xх]{2,}(?=\\s|$)");

    private static final Pattern CUSTOM_GLYPHS = Pattern.compile("[\\u4E00-\\u9FFF\\u3400-\\u4DBF\\uF900-\\uFAFF\\uE000-\\uF8FF■□▲△▼▽◆◇○●★☆✓→←↑↓‡†¬∽]+");

    private static final Pattern NON_NAME_CHARACTER = Pattern.compile("[^\\p{L}\\p{N}]+");

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private static final double AMOUNT_EPSILON = 1.0E-6;

    private static String holderId(Holder<?> holder) {
        return holder.unwrapKey().map(resourceKey -> resourceKey.identifier().toString()).orElse("");
    }

    public static List<DonItem> all(Server server, Category category) {
        return server != null && 
            category != null ? all(server)
            .stream()
            .filter(donItem -> donItem.category() == category)
            .toList() : List.of();
    }

    public static Optional<DonItem> resolveByName(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = normalizeName(var0);
            for (DonItem donItem : Index.ITEMS_BY_SERVER.getOrDefault(Server.FUNTIME, List.of())) {
                if (normalizeName(donItem.displayName()).equals(var1) || rule(donItem).nameMatches(var1)) {
                    return Optional.of(donItem);
                }
            }
            for (DonItem donItem2 : Index.ITEMS_BY_SERVER.getOrDefault(Server.HOLYWORLD, List.of())) {
                if (normalizeName(donItem2.displayName()).equals(var1) || rule(donItem2).nameMatches(var1)) {
                    return Optional.of(donItem2);
                }
            }
            return Optional.empty();
        } else {
            return Optional.empty();
        }
    }

    private static AttributeSignature attribute(String id, double amount, String operation) {
        return new AttributeSignature(id, amount, operation);
    }

    public static Optional<FunTime> findFunTime(ItemStack stack) {
        return find(stack, Server.FUNTIME).filter(FunTime.class::isInstance).map(FunTime.class::cast);
    }

    public static List<DonItem> all(Server server) {
        return Index.ITEMS_BY_SERVER.getOrDefault(server, List.of());
    }

    private DonorItemCatalog() {
    }

    private static String baseItemId(ItemStack stack) {
        Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "unregistered" : key.toString();
    }

    public static boolean requiresProof(DonItem donItem) {
        return donItem == null ? false : rule(donItem).requiresStrongMatch();
    }

    public static boolean isDonItem(ItemStack stack) {
        return find(stack).isPresent();
    }

    public static boolean matches(ItemStack stack, DonItem donItem) {
        if (stack != null && !stack.isEmpty() && donItem != null) {
            String var2 = baseItemId(stack);
            if (!donItem.baseItemId().equals(var2)) {
                boolean var3 = donItem.displayName()
                    .toLowerCase(Locale.ROOT)
                    .contains("изумрудн") && 
                    (var2.contains("diamond_") || 
                    var2.contains("netherite_"));
                if (!var3) {
                    return false;
                }
            }
            StackView stackView = new StackView(stack);
            MatchRule matchRule = rule(donItem);
            String var5 = normalizeName(donItem.displayName());
            if (matchRule.strongMatches(stackView)) {
                return true;
            } else if (donItem.category() == Category.POTION && 
                !matchRule.effects.isEmpty() && 
                effectsMatch(stack, matchRule.effects, true, false)) {
                return true;
            } else {
                if (donItem instanceof FunTime && matchRule.stableId != null) {
                    var optional = stackView.funTimeId();
                    if (optional.isPresent()) {
                        if (matchRule.stableId.equalsIgnoreCase((String) optional.get())) {
                            return true;
                        }
                        FunTime funTime = Index.FUNTIME_BY_ID.get(((String) optional.get()).toLowerCase(Locale.ROOT));
                        if (funTime != null && funTime != donItem) {
                            return false;
                        }
                    }
                }
                if (matchRule.model != null && modelMatches(stack, stackView.customData, matchRule.model)) {
                    return true;
                } else if (matchRule.requiresStrongMatch()) {
                    return donItem.category() == Category.POTION && stackView.normalizedName.equals(var5);
                } else {
                    return var5.isEmpty() || 
                        !stackView.normalizedName.equals(var5) && 
                        !stackView.normalizedName.contains(var5) && 
                        !var5.contains(stackView.normalizedName) ? matchRule.nameMatches(stackView.normalizedName) : true;
                }
            }
        } else {
            return false;
        }
    }

    private static boolean potionColorMatches(ItemStack stack, int var1) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        return potionContents != null && potionContents.customColor().filter(var1x -> var1x == var1).isPresent();
    }

    private static EffectSignature effect(String id, int level, int durationTicks) {
        return new EffectSignature(id, level, durationTicks);
    }

    public static Optional<HolyWorld> findHolyWorld(ItemStack stack) {
        return find(stack, Server.HOLYWORLD).filter(HolyWorld.class::isInstance).map(HolyWorld.class::cast);
    }

    private static boolean loreEffectsMatch(ItemStack stack, List<LoreEffectSignature> loreEffectSignatures, boolean var2, boolean var3) {
        ItemLore itemLore = stack.get(DataComponents.LORE);
        if (itemLore == null) {
            return false;
        } else {
            var list = itemLore.lines().stream().map(text -> normalizeName(text.getString())).toList();
            boolean[] values = new boolean[list.size()];
            for (LoreEffectSignature loreEffectSignature : loreEffectSignatures) {
                boolean var9 = false;
                for (int index = 0; index < list.size(); index++) {
                    if (!values[index] && loreEffectSignature.matches((String) list.get(index), var2, var3)) {
                        values[index] = true;
                        var9 = true;
                        break;
                    }
                }
                if (!var9) {
                    return false;
                }
            }
            return true;
        }
    }

    public static String normalizedName(ItemStack stack) {
        return stack != null && !stack.isEmpty() ? normalizeName(stack.getHoverName().getString()) : "";
    }

    private static MatchRule named() {
        return new MatchRule(null);
    }

    public static List<PotionEffectProfile> potionProfile(DonItem donItem) {
        return donItem == null ? List.of() : rule(donItem).effects.stream()
            .map(effectSignature -> new PotionEffectProfile(effectSignature.id, effectSignature.level, effectSignature.durationTicks))
            .toList();
    }

    public static Optional<FunTime> funTimeById(String var0) {
        return var0 != null && !var0.isBlank() ? Optional.ofNullable(Index.FUNTIME_BY_ID.get(var0)) : Optional.empty();
    }

    private static MatchRule prefix(String values) {
        return named().prefix(values);
    }

    private static boolean effectsMatch(ItemStack stack, List<EffectSignature> effectSignatures, boolean var2, boolean var3) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) {
            return false;
        } else {
            ArrayList list = new ArrayList();
            potionContents.getAllEffects().forEach(list::add);
            if (list.size() != effectSignatures.size()) {
                return false;
            } else {
                boolean[] values = new boolean[list.size()];
                for (EffectSignature effectSignature : effectSignatures) {
                    boolean var9 = false;
                    for (int index = 0; index < list.size(); index++) {
                        if (!values[index] && effectSignature.matches((MobEffectInstance) list.get(index), var2, var3)) {
                            values[index] = true;
                            var9 = true;
                            break;
                        }
                    }
                    if (!var9) {
                        return false;
                    }
                }
                return true;
            }
        }
    }

    public static Optional<String> funTimeId(ItemStack stack) {
        return stack != null && !stack.isEmpty() ? new StackView(stack).funTimeId() : Optional.empty();
    }

    public static Optional<DonItem> findAny(ItemStack stack) {
        for (Server server : Server.values()) {
            Optional<DonItem> optional = find(stack, server);
            if (optional.isPresent()) {
                return optional;
            }
        }
        return Optional.empty();
    }

    public static String normalizeName(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String var1 = Normalizer.normalize(var0, Form.NFKC);
            var1 = LEGACY_FORMATTING.matcher(var1).replaceAll("");
            var1 = var1.toLowerCase(Locale.ROOT).replace('ё', 'е');
            var1 = CUSTOM_GLYPHS.matcher(var1).replaceAll(" ");
            var1 = NON_NAME_CHARACTER.matcher(var1).replaceAll(" ");
            var1 = DECORATIVE_X.matcher(var1).replaceAll(" ");
            return WHITESPACE.matcher(var1).replaceAll(" ").trim();
        } else {
            return "";
        }
    }

    public static Optional<DonItem> find(ItemStack stack) {
        var optional = currentServer();
        return optional.isPresent() ? find(stack, (Server) optional.get()) : findAny(stack);
    }

    private static MatchRule ft(String stableId) {
        return new MatchRule(stableId);
    }

    private static String normalizeAttrId(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = var0.toLowerCase(Locale.ROOT);
            if (var1.startsWith("minecraft:")) {
                var1 = var1.substring("minecraft:".length());
            }
            if (var1.startsWith("generic.")) {
                var1 = var1.substring("generic.".length());
            }
            return var1;
        }
    }

    public static Optional<Server> currentServer() {
        ServerData currentServer = Minecraft.getInstance().getCurrentServer();
        return currentServer == null ? Optional.empty() : Server.fromAddress(currentServer.ip);
    }

    public static ItemStack displayStack(DonItem donItem) {
        if (donItem == null) {
            return ItemStack.EMPTY;
        } else {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(donItem.baseItemId()));
            ItemStack stack = new ItemStack(item);
            MatchRule matchRule = rule(donItem);
            Integer var4 = matchRule.potionColor;
            ArrayList<MobEffectInstance> mobEffectInstances = new ArrayList();
            if (!matchRule.effects.isEmpty()) {
                for (EffectSignature effectSignature : matchRule.effects) {
                    MobEffect mobEffect = BuiltInRegistries.MOB_EFFECT.getValue(Identifier.parse(effectSignature.id));
                    if (mobEffect != null) {
                        mobEffectInstances.add(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(mobEffect), Math.max(1, effectSignature.durationTicks), Math.max(0, effectSignature.level - 1)));
                    }
                }
                if (var4 == null) {
                    OptionalInt colorOptional = PotionContents.getColorOptional(mobEffectInstances);
                    if (colorOptional.isPresent()) {
                        var4 = colorOptional.getAsInt();
                    }
                }
            }
            if (var4 != null) {
                stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(var4), List.copyOf(mobEffectInstances), Optional.empty()));
            }
            return stack;
        }
    }

    public static Optional<Boolean> matchesPotionProfile(ItemStack stack, DonItem donItem, boolean var2, boolean var3) {
        if (stack != null && !stack.isEmpty() && donItem != null) {
            MatchRule matchRule = rule(donItem);
            if (!matchRule.effects.isEmpty()) {
                return Optional.of(effectsMatch(stack, matchRule.effects, var2, var3));
            } else {
                return !matchRule.loreEffects.isEmpty() ? Optional.of(loreEffectsMatch(stack, matchRule.loreEffects, var2, var3)) : Optional.empty();
            }
        } else {
            return Optional.empty();
        }
    }

    public static boolean hasPotionProfile(DonItem donItem) {
        if (donItem == null) {
            return false;
        } else {
            MatchRule matchRule = rule(donItem);
            return !matchRule.effects.isEmpty() || !matchRule.loreEffects.isEmpty();
        }
    }

    private static MatchRule rule(DonItem donItem) {
        if (donItem instanceof FunTime funTime) {
            return funTime.rule;
        } else if (donItem instanceof HolyWorld holyWorld) {
            return holyWorld.rule;
        } else {
            throw new IllegalArgumentException("Unsupported DonItem implementation: " + donItem.getClass().getName());
        }
    }

    private static LoreEffectSignature loreEffect(String var0, String var1, String... values) {
        return new LoreEffectSignature(normalizeName(var0), var1 == null ? null : normalizeName(var1), Arrays.stream(values)
            .map(DonorItemCatalog::normalizeName)
            .toList());
    }

    private static boolean modelMatches(ItemStack stack, CompoundTag compoundTag, float var2) {
        CustomModelData customModelData = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (customModelData != null && !customModelData.floats().isEmpty() && Math.abs(customModelData.getFloat(0) - var2) <= 1.0E-6) {
            return true;
        } else if (compoundTag.getFloat("CustomModelData").map(var1x -> Math.abs(var1x - var2) <= 1.0E-6).orElse(false)) {
            return true;
        } else {
            return compoundTag.getInt("CustomModelData")
                .map(var1x -> Math.abs(var1x.intValue() - var2) <= 1.0E-6)
                .orElse(false) ? true : compoundTag.getDouble("CustomModelData")
                .map(var1x -> Math.abs(var1x - var2) <= 1.0E-6)
                .orElse(false);
        }
    }

    public static boolean isDonItem(ItemStack stack, Server server) {
        return find(stack, server).isPresent();
    }

    public static Optional<DonItem> find(ItemStack stack, String var1) {
        return Server.fromAddress(var1).flatMap(server -> find(stack, server));
    }

    private static boolean effectsMatch(ItemStack stack, List<EffectSignature> effectSignatures) {
        return effectsMatch(stack, effectSignatures, true, true);
    }

    private static boolean loreAttributesMatch(String var0, List<AttributeSignature> attributeSignatures) {
        if (var0 != null && !var0.isBlank() && attributeSignatures != null && !attributeSignatures.isEmpty()) {
            int var2 = 0;
            for (AttributeSignature attributeSignature : attributeSignatures) {
                String var5 = normalizeAttrId(attributeSignature.id);
                int var6 = (int) Math.round(attributeSignature.amount);
                String var7 = var6 > 0 ? "+" + var6 : String.valueOf(var6);
                String var8 = String.valueOf(Math.abs(var6));
                boolean var9 = var0.contains(var7) || var0.contains(var8);
                if (var9 && switch(var5) {
                    case "max_health" ->
                        var0.contains("health") || var0.contains("здоров") || var0.contains("сердец") || var0.contains("хп");
                    case "attack_damage" ->
                        var0.contains("attack") || var0.contains("damage") || var0.contains("урон");
                    case "armor" ->
                        var0.contains("armor") || var0.contains("брон");
                    case "armor_toughness" ->
                        var0.contains("toughness") || var0.contains("стойкост") || var0.contains("твердост");
                    case "movement_speed" ->
                        var0.contains("speed") || var0.contains("скорост") || var0.contains("10%");
                    default ->
                        var0.contains(var5);
                }) {
                    var2++;
                }
            }
            return var2 >= Math.min(2, attributeSignatures.size());
        } else {
            return false;
        }
    }

    private static boolean attributesMatch(ItemStack stack, List<AttributeSignature> attributeSignatures) {
        ItemAttributeModifiers itemAttributeModifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (itemAttributeModifiers != null && 
            !itemAttributeModifiers.modifiers()
            .isEmpty() && 
            attributeSignatures != null && 
            !attributeSignatures.isEmpty()) {
            var entries = itemAttributeModifiers.modifiers();
            int var4 = 0;
            boolean[] values = new boolean[entries.size()];
            for (AttributeSignature attributeSignature : attributeSignatures) {
                for (int index = 0; index < entries.size(); index++) {
                    if (!values[index] && 
                        attributeSignature.matches((net.minecraft.world.item.component.ItemAttributeModifiers.Entry) entries.get(index))) {
                        values[index] = true;
                        var4++;
                        break;
                    }
                }
            }
            return var4 >= Math.min(2, attributeSignatures.size());
        } else {
            return false;
        }
    }

    public static Optional<DonItem> find(ItemStack stack, Server server) {
        if (stack != null && !stack.isEmpty() && server != null) {
            StackView stackView = new StackView(stack);
            if (server == Server.FUNTIME) {
                var optional = stackView.funTimeId();
                if (optional.isPresent()) {
                    FunTime funTime = Index.FUNTIME_BY_ID.get(optional.get());
                    if (funTime != null && funTime.baseItemId().equals(stackView.baseItemId)) {
                        return Optional.of(funTime);
                    }
                }
            }
            List<DonItem> orDefault = Index.ITEMS_BY_BASE_ITEM.getOrDefault(server, Map.of()).getOrDefault(stackView.baseItemId, List.of());
            for (DonItem donItem : orDefault) {
                if (rule(donItem).strongMatches(stackView)) {
                    return Optional.of(donItem);
                }
            }
            for (DonItem donItem2 : orDefault) {
                if (!rule(donItem2).requiresStrongMatch() && rule(donItem2).nameMatches(stackView.normalizedName)) {
                    return Optional.of(donItem2);
                }
            }
            return Optional.empty();
        } else {
            return Optional.empty();
        }
    }

    record AttributeSignature(String id, double amount, String operation) {

        private boolean matches(net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry) {
            String var2 = DonorItemCatalog.normalizeAttrId(this.id);
            String var3 = DonorItemCatalog.normalizeAttrId(DonorItemCatalog.holderId(entry.attribute()));
            boolean var4 = var2.equals(var3) || var3.endsWith(var2) || var2.endsWith(var3);
            boolean var5 = Math.abs(this.amount - entry.modifier().amount()) <= 1.0E-6;
            if (!var4 || !var5) {
                return false;
            } else if (this.operation != null && !this.operation.isEmpty()) {
                String serializedName = entry.modifier().operation().getSerializedName();
                return this.operation.equalsIgnoreCase(serializedName) || 
                    this.operation.contains("add") && 
                    serializedName.contains("add") || 
                    this.operation.contains("multiply") && 
                    serializedName.contains("multiply");
            } else {
                return true;
            }
        }
    }

    public static enum Category {

        WEAPON,
        ARMOR,
        COMBAT_ITEM,
        POTION,
        ARROW,
        TALISMAN,
        SPHERE,
        EXPLOSIVE,
        CUSTOM_ENCHANTMENT,
        RUNE,
        BACKPACK,
        TOOL,
        MISC
    }

    public interface DonItem {

        String displayName();

        default Optional<String> stableId() {
            return Optional.empty();
        }

        default boolean matches(ItemStack stack) {
            return DonorItemCatalog.matches(stack, this);
        }

        Server server();

        Category category();

        default Optional<Float> model() {
            return Optional.empty();
        }

        default List<String> loreKeywords() {
            return List.of();
        }

        String baseItemId();
    }

    record EffectSignature(String id, int level, int durationTicks) {

        private boolean matches(MobEffectInstance mobEffectInstance, boolean var2, boolean var3) {
            return this.id.equals(DonorItemCatalog.holderId(mobEffectInstance.getEffect())) && 
                (!var2 || 
                this.level == mobEffectInstance.getAmplifier() + 1) && 
                (!var3 || 
                this.durationTicks == mobEffectInstance.getDuration());
        }

        private boolean matches(MobEffectInstance mobEffectInstance) {
            return this.matches(mobEffectInstance, true, true);
        }
    }

    public static enum FunTime implements DonItem {

        CRUSHER_TRIDENT(Category.WEAPON, "Трезубец Крушителя", "minecraft:trident", DonorItemCatalog.ft("krush-trident")
            .loreKeyword("оригинальный предмет")),
        CRUSHER_MACE(Category.WEAPON, "Булава Крушителя", "minecraft:mace", DonorItemCatalog.ft("krush-mace")
            .loreKeyword("оригинальный предмет")),
        DISORIENTATION(Category.COMBAT_ITEM, "Дезориентация", "minecraft:ender_eye", DonorItemCatalog.ft("desorientation")),
        SHEER_DUST(Category.COMBAT_ITEM, "Явная пыль", "minecraft:sugar", DonorItemCatalog.ft("sheerdust")),
        GODS_AURA(Category.COMBAT_ITEM, "Божья аура", "minecraft:phantom_membrane", DonorItemCatalog.ft("godsaura")),
        CRUSHER_SWORD(Category.WEAPON, "Меч Крушителя", "minecraft:netherite_sword", DonorItemCatalog.ft("krush-sword")
            .loreKeyword("оригинальный предмет")),
        SATAN_SWORD(Category.WEAPON, "Меч Сатаны", "minecraft:netherite_sword", DonorItemCatalog.ft("satan-sword")),
        KATANA(Category.WEAPON, "Катана", "minecraft:netherite_sword", DonorItemCatalog.ft("katana")),
        FREEZE_SNOWBALL(Category.COMBAT_ITEM, "Снежок заморозка", "minecraft:snowball", DonorItemCatalog.ft("freezeball")),
        TRAP(Category.COMBAT_ITEM, "Трапка", "minecraft:netherite_scrap", DonorItemCatalog.ft("trap")),
        CRUSHER_CROSSBOW(Category.WEAPON, "Арбалет Крушителя", "minecraft:crossbow", DonorItemCatalog.ft("krush-crossbow")
            .loreKeyword("оригинальный предмет")),
        CRUSHER_BOW(Category.WEAPON, "Лук Крушителя", "minecraft:bow", DonorItemCatalog.ft("krush-bow")
            .loreKeyword("оригинальный предмет")),
        SATAN_BOW(Category.WEAPON, "Лук Сатаны", "minecraft:bow", DonorItemCatalog.ft("satan-bow")),
        PHANTOM_BOW(Category.WEAPON, "Лук Фантома", "minecraft:bow", DonorItemCatalog.ft("phantom-bow")),
        STRATUM(Category.COMBAT_ITEM, "Пласт", "minecraft:dried_kelp", DonorItemCatalog.ft("stratum")),
        FIERY_TORNADO(Category.COMBAT_ITEM, "Огненный смерч", "minecraft:fire_charge", DonorItemCatalog.ft("fierytornado")),
        EMERALD_HELMET(Category.ARMOR, "Изумрудный шлем", "minecraft:diamond_helmet", DonorItemCatalog.ft("emerald-helmet")),
        EMERALD_CHESTPLATE(Category.ARMOR, "Изумрудный нагрудник", "minecraft:diamond_chestplate", DonorItemCatalog.ft("emerald-chestplate")),
        EMERALD_LEGGINGS(Category.ARMOR, "Изумрудные поножи", "minecraft:diamond_leggings", DonorItemCatalog.ft("emerald-leggings")),
        EMERALD_BOOTS(Category.ARMOR, "Изумрудные ботинки", "minecraft:diamond_boots", DonorItemCatalog.ft("emerald-boots")),
        SATAN_HELMET(Category.ARMOR, "Шлем Сатаны", "minecraft:netherite_helmet", DonorItemCatalog.ft("satan-helmet")),
        SATAN_CHESTPLATE(Category.ARMOR, "Нагрудник Сатаны", "minecraft:netherite_chestplate", DonorItemCatalog.ft("satan-chestplate")),
        SATAN_LEGGINGS(Category.ARMOR, "Поножи Сатаны", "minecraft:netherite_leggings", DonorItemCatalog.ft("satan-leggings")),
        SATAN_BOOTS(Category.ARMOR, "Ботинки Сатаны", "minecraft:netherite_boots", DonorItemCatalog.ft("satan-boots")),
        CRUSHER_HELMET(Category.ARMOR, "Шлем Крушителя", "minecraft:netherite_helmet", DonorItemCatalog.ft("krush-helmet")
            .loreKeyword("оригинальный предмет")),
        CRUSHER_CHESTPLATE(Category.ARMOR, "Нагрудник Крушителя", "minecraft:netherite_chestplate", DonorItemCatalog.ft("krush-chestplate")
            .loreKeyword("оригинальный предмет")),
        CRUSHER_LEGGINGS(Category.ARMOR, "Поножи Крушителя", "minecraft:netherite_leggings", DonorItemCatalog.ft("krush-leggings")
            .loreKeyword("оригинальный предмет")),
        CRUSHER_BOOTS(Category.ARMOR, "Ботинки Крушителя", "minecraft:netherite_boots", DonorItemCatalog.ft("krush-boots")
            .loreKeyword("оригинальный предмет")),
        ENHANCED_STRENGTH_POTION(Category.POTION, "Зелье силы", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:strength", 3, 6000))),
        ENHANCED_INVISIBILITY_POTION(Category.POTION, "Зелье невидимости", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:invisibility", 1, 18000))),
        ENHANCED_SPEED_POTION(Category.POTION, "Зелье скорости", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:speed", 3, 7200))),
        ENHANCED_LEAPING_POTION(Category.POTION, "Зелье прыгучести", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:jump_boost", 1, 7200))),
        ENHANCED_REGENERATION_POTION(Category.POTION, "Зелье регенерации", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:regeneration", 1, 600))),
        ENHANCED_NIGHT_VISION_POTION(Category.POTION, "Зелье ночного зрения", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:night_vision", 1, 18000))),
        ENHANCED_FIRE_RESISTANCE_POTION(Category.POTION, "Зелье огнестойкости", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:fire_resistance", 1, 18000))),
        ENHANCED_WATER_BREATHING_POTION(Category.POTION, "Зелье водного дыхания", "minecraft:potion", DonorItemCatalog.named()
            .effects(DonorItemCatalog.effect("minecraft:water_breathing", 1, 18000))),
        POPPER(Category.POTION, "Хлопушка", "minecraft:splash_potion", DonorItemCatalog.ft("potion-popper")
            .effects(DonorItemCatalog.effect("minecraft:slowness", 10, 200), DonorItemCatalog.effect("minecraft:speed", 5, 400), DonorItemCatalog.effect("minecraft:blindness", 10, 100), DonorItemCatalog.effect("minecraft:glowing", 1, 3600))),
        HOLY_WATER(Category.POTION, "Святая вода", "minecraft:splash_potion", DonorItemCatalog.ft("potion-holy-water")
            .effects(DonorItemCatalog.effect("minecraft:regeneration", 2, 900), DonorItemCatalog.effect("minecraft:invisibility", 2, 12000), DonorItemCatalog.effect("minecraft:instant_health", 2, 0))),
        RAGE_POTION(Category.POTION, "Зелье Гнева", "minecraft:splash_potion", DonorItemCatalog.ft("potion-rage")
            .effects(DonorItemCatalog.effect("minecraft:strength", 5, 600), DonorItemCatalog.effect("minecraft:slowness", 4, 600))),
        PALADIN_POTION(Category.POTION, "Зелье Палладина", "minecraft:splash_potion", DonorItemCatalog.ft("potion-paladin")
            .effects(DonorItemCatalog.effect("minecraft:resistance", 1, 12000), DonorItemCatalog.effect("minecraft:fire_resistance", 1, 12000), DonorItemCatalog.effect("minecraft:health_boost", 3, 1200), DonorItemCatalog.effect("minecraft:invisibility", 1, 18000))),
        ASSASSIN_POTION(Category.POTION, "Зелье Ассасина", "minecraft:splash_potion", DonorItemCatalog.ft("potion-assassin")
            .effects(DonorItemCatalog.effect("minecraft:strength", 4, 1200), DonorItemCatalog.effect("minecraft:speed", 3, 6000), DonorItemCatalog.effect("minecraft:haste", 1, 1200), DonorItemCatalog.effect("minecraft:instant_damage", 2, 0))),
        RADIATION_POTION(Category.POTION, "Зелье Радиации", "minecraft:splash_potion", DonorItemCatalog.ft("potion-radiation")
            .effects(
            DonorItemCatalog.effect("minecraft:poison", 2, 1200), 
            DonorItemCatalog.effect("minecraft:wither", 2, 1200), 
            DonorItemCatalog.effect("minecraft:slowness", 3, 1800), 
            DonorItemCatalog.effect("minecraft:hunger", 5, 1200), 
            DonorItemCatalog.effect("minecraft:glowing", 1, 2400))),
        DROWSINESS_POTION(Category.POTION, "Снотворное", "minecraft:splash_potion", DonorItemCatalog.ft("potion-drowsiness")
            .effects(DonorItemCatalog.effect("minecraft:weakness", 2, 1800), DonorItemCatalog.effect("minecraft:mining_fatigue", 2, 200), DonorItemCatalog.effect("minecraft:wither", 3, 1800), DonorItemCatalog.effect("minecraft:blindness", 1, 200))),
        AGONY_ARROW(Category.ARROW, "Мучительная стрела", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-agony")
            .effects(DonorItemCatalog.effect("minecraft:slowness", 3, 800), DonorItemCatalog.effect("minecraft:wither", 3, 800), DonorItemCatalog.effect("minecraft:poison", 3, 800))),
        ZEUS_ARROW(Category.ARROW, "Стрела Зевса", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-zeus")
            .effects(DonorItemCatalog.effect("minecraft:instant_damage", 2, 0), DonorItemCatalog.effect("minecraft:slowness", 3, 480))),
        BLOOD_ARROW(Category.ARROW, "Кровавая стрела", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-blood")
            .effects(DonorItemCatalog.effect("minecraft:weakness", 3, 480), DonorItemCatalog.effect("minecraft:blindness", 1, 320), DonorItemCatalog.effect("minecraft:mining_fatigue", 1, 320), DonorItemCatalog.effect("minecraft:nausea", 1, 800))),
        FREEZE_ARROW(Category.ARROW, "Стрела обледенения", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-freeze")
            .effects(DonorItemCatalog.effect("minecraft:slowness", 10, 800), DonorItemCatalog.effect("minecraft:mining_fatigue", 3, 320))),
        LIGHT_ARROW(Category.ARROW, "Световая стрела", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-light")
            .effects(DonorItemCatalog.effect("minecraft:speed", 5, 800), DonorItemCatalog.effect("minecraft:haste", 3, 800), DonorItemCatalog.effect("minecraft:blindness", 1, 480))),
        REJUVENATION_ARROW(Category.ARROW, "Стрела терапии", "minecraft:tipped_arrow", DonorItemCatalog.ft("arrow-rejuvenation")
            .effects(DonorItemCatalog.effect("minecraft:slowness", 5, 1120), DonorItemCatalog.effect("minecraft:weakness", 1, 1120), DonorItemCatalog.effect("minecraft:instant_health", 1, 0))),
        DARKNESS_TALISMAN(Category.TALISMAN, "Талисман Мрака", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-mraka")
            .model(1.0F)
            .alias("Талисман Мрака", "Мрак", "Мрака")),
        WHIRLWIND_TALISMAN(Category.TALISMAN, "Талисман Вихря", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-vihrya")
            .model(2.0F)
            .alias("Талисман Вихря", "Вихрь", "Вихря")),
        DEMON_TALISMAN(Category.TALISMAN, "Талисман Демона", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-demona")
            .model(3.0F)
            .alias("Талисман Демона", "Демон", "Демона")),
        DISCORD_TALISMAN(Category.TALISMAN, "Талисман Раздора", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-razdora")
            .model(4.0F)
            .alias("Талисман Раздора", "Раздор", "Раздора")),
        FURY_TALISMAN(Category.TALISMAN, "Талисман Ярости", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-yarosti")
            .model(5.0F)
            .alias("Талисман Ярости", "Ярость", "Ярости")),
        CRUSHER_TALISMAN(Category.TALISMAN, "Талисман Крушителя", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-krush")
            .model(6.0F)
            .attributes(DonorItemCatalog.attribute("minecraft:max_health", 4.0, "add_value"), DonorItemCatalog.attribute("minecraft:attack_damage", 3.0, "add_value"), DonorItemCatalog.attribute("minecraft:armor_toughness", 2.0, "add_value"), DonorItemCatalog.attribute("minecraft:armor", 2.0, "add_value"))
            .loreKeyword(
            "ломающая преграды", 
            "несокрушимая мощь", 
            "легендарный символ", 
            "ломающая", 
            "преграды", 
            "несокрушимая", 
            "символ", 
            "мощь")
            .alias(
            "Талисман Крушителя", 
            "Крушитель", 
            "Крушителя", 
            "Крушител", 
            "кру ителя", 
            "кру итель", 
            "кру")),
        PUNISHER_TALISMAN(Category.TALISMAN, "Талисман Карателя", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-karat")
            .model(7.0F)
            .attributes(DonorItemCatalog.attribute("minecraft:attack_damage", 7.0, "add_value"), DonorItemCatalog.attribute("minecraft:max_health", -4.0, "add_value"), DonorItemCatalog.attribute("minecraft:movement_speed", 0.1, "add_multiplied_base"))
            .loreKeyword(
            "строгий приговор", 
            "несет строгий приговор", 
            "карая всех врагов", 
            "ослабляя тело", 
            "приговор", 
            "карая", 
            "ослабляя")
            .alias(
            "Талисман Карателя", 
            "Каратель", 
            "Карателя", 
            "Карател", 
            "карат", 
            "карая")),
        TYRANT_TALISMAN(Category.TALISMAN, "Талисман Тирана", "minecraft:totem_of_undying", DonorItemCatalog.ft("tal-tirana")
            .model(8.0F)
            .alias("Талисман Тирана", "Тиран", "Тирана")),
        CHAOS_SPHERE(Category.SPHERE, "Сфера Хаоса", "minecraft:player_head", DonorItemCatalog.ft("sphere-haosa")
            .attributes(
            DonorItemCatalog.attribute("minecraft:max_health", -4.0, "add_value"), 
            DonorItemCatalog.attribute("minecraft:armor", 1.5, "add_value"), 
            DonorItemCatalog.attribute("minecraft:attack_damage", 2.5, "add_value"), 
            DonorItemCatalog.attribute("minecraft:movement_speed", 0.07, "add_multiplied_base"), 
            DonorItemCatalog.attribute("minecraft:attack_speed", 0.13, "add_multiplied_base"), 
            DonorItemCatalog.attribute("minecraft:gravity", 0.09, "add_multiplied_base"))
            .alias("Сфера Хаоса", "Хаос", "Хаоса")),
        SATYR_SPHERE(Category.SPHERE, "Сфера Сатира", "minecraft:player_head", DonorItemCatalog.ft("sphere-satira")
            .attributes(DonorItemCatalog.attribute("minecraft:attack_damage", 2.0, "add_value"), DonorItemCatalog.attribute("minecraft:jump_strength", -0.1, "add_multiplied_base"), DonorItemCatalog.attribute("minecraft:attack_speed", 0.15, "add_multiplied_base"))
            .alias("Сфера Сатира", "Сатир", "Сатира")),
        BEAST_SPHERE(Category.SPHERE, "Сфера Бестии", "minecraft:player_head", DonorItemCatalog.ft("sphere-bestia")
            .attributes(DonorItemCatalog.attribute("minecraft:armor", 1.0, "add_value"), DonorItemCatalog.attribute("minecraft:max_health", 4.0, "add_value"), DonorItemCatalog.attribute("minecraft:movement_speed", 0.1, "add_multiplied_base"), DonorItemCatalog.attribute("minecraft:attack_speed", 0.1, "add_multiplied_base"))
            .alias("Сфера Бестии", "Бестия", "Бестии")),
        ARES_SPHERE(Category.SPHERE, "Сфера Ареса", "minecraft:player_head", DonorItemCatalog.ft("sphere-aresa")
            .attributes(DonorItemCatalog.attribute("minecraft:attack_damage", 6.0, "add_value"), DonorItemCatalog.attribute("minecraft:armor", -2.0, "add_value"), DonorItemCatalog.attribute("minecraft:max_health", -2.0, "add_value"))
            .alias("Сфера Ареса", "Арес", "Ареса")),
        HYDRA_SPHERE(Category.SPHERE, "Сфера Гидры", "minecraft:player_head", DonorItemCatalog.ft("sphere-gidra")
            .attributes(DonorItemCatalog.attribute("minecraft:max_health", 4.0, "add_value"), DonorItemCatalog.attribute("minecraft:armor", 2.0, "add_value"), DonorItemCatalog.attribute("minecraft:submerged_mining_speed", 0.5, "add_multiplied_base"), DonorItemCatalog.attribute("minecraft:oxygen_bonus", 0.5, "add_multiplied_base"))
            .alias("Сфера Гидры", "Гидра", "Гидры")),
        ICARUS_SPHERE(Category.SPHERE, "Сфера Икара", "minecraft:player_head", DonorItemCatalog.ft("sphere-ikara")
            .attributes(DonorItemCatalog.attribute("minecraft:attack_damage", 2.0, "add_value"), DonorItemCatalog.attribute("minecraft:max_health", 2.0, "add_value"))
            .alias("Сфера Икара", "Икар", "Икара")),
        ATHENA_SPHERE(Category.SPHERE, "Сфера Афины", "minecraft:player_head", DonorItemCatalog.ft("sphere-afiny")
            .alias("Сфера Афины", "Афина", "Афины", "Афину")),
        TITAN_SPHERE(Category.SPHERE, "Сфера Титана", "minecraft:player_head", DonorItemCatalog.ft("sphere-titana")
            .alias("Сфера Титана", "Титан", "Титана", "Титану")),
        ERIS_SPHERE(Category.SPHERE, "Сфера Эрида", "minecraft:player_head", DonorItemCatalog.ft("sphere-erida")
            .attributes(DonorItemCatalog.attribute("minecraft:luck", 1.0, "add_value"), DonorItemCatalog.attribute("minecraft:max_health", 2.0, "add_value"), DonorItemCatalog.attribute("minecraft:block_interaction_range", 1.0, "add_value"))
            .alias("Сфера Эрида", "Сфера Эриды", "Эрида", "Эриды"));

        // $VF: synthetic field
        private final Category category;

        private final String displayName;

        private final String baseItemId;

        private final MatchRule rule;

        @Override
        public Optional<String> stableId() {
            return Optional.ofNullable(this.rule.stableId);
        }

        @Override
        public String displayName() {
            return this.displayName;
        }

        @Override
        public Category category() {
            return this.category;
        }

        @Override
        public List<String> loreKeywords() {
            return this.rule.loreKeywords();
        }

        @Override
        public String baseItemId() {
            return this.baseItemId;
        }

        private FunTime(Category category, String displayName, String baseItemId, MatchRule matchRule) {
            this.category = category;
            this.displayName = displayName;
            this.baseItemId = baseItemId;
            this.rule = matchRule.alias(displayName);
        }

        @Override
        public Optional<Float> model() {
            return Optional.ofNullable(this.rule.model);
        }

        @Override
        public Server server() {
            return Server.FUNTIME;
        }
    }

    public static enum HolyWorld implements DonItem {

        WINNER_POTION(Category.POTION, "Зелье победителя", "minecraft:potion", DonorItemCatalog.named()
            .potionColor(1834794)
            .loreEffects(
            DonorItemCatalog.loreEffect("скорость", "III", "8:00"), 
            DonorItemCatalog.loreEffect("сила", "III", "8:00"), 
            DonorItemCatalog.loreEffect("спешка", "II", "1:30"), 
            DonorItemCatalog.loreEffect("невидимость", "II", "8:00"), 
            DonorItemCatalog.loreEffect("сопротивление", "II"), 
            DonorItemCatalog.loreEffect("регенерация", "II"))),
        ENHANCED_STRENGTH_POTION(Category.POTION, "Улучшенное зелье силы", "minecraft:potion", DonorItemCatalog.named()
            .potionColor(16718619)
            .loreEffects(DonorItemCatalog.loreEffect("сила", null, "6:00"))),
        ENHANCED_SPEED_POTION(Category.POTION, "Улучшенное зелье скорости", "minecraft:potion", DonorItemCatalog.named()
            .potionColor(1434111)
            .loreEffects(DonorItemCatalog.loreEffect("скорость", null, "3:00", "6:00"))),
        EXPLOSIVE_MATERIAL(Category.EXPLOSIVE, "Взрывчатое вещество", "minecraft:clay", DonorItemCatalog.named()
            .loreKeyword("для крафта взрывных", "перекрафтить в 9 пороха")),
        EXPLOSIVE_TRAP(Category.EXPLOSIVE, "Взрывная трапка", "minecraft:prismarine_shard", DonorItemCatalog.named()),
        TRAP(Category.EXPLOSIVE, "Трапка", "minecraft:popped_chorus_fruit", DonorItemCatalog.named()
            .loreKeyword("радиусе 3 блоков", "коробку в месте активации")),
        TNT_CANNON(Category.EXPLOSIVE, "Тнт-Пушка", "minecraft:dispenser", DonorItemCatalog.named()
            .alias(
            "ТНТ-Пушка", 
            "ТНТ Пушка", 
            "Тнт Пушка", 
            "Тнт-пушка", 
            "ТНТ пушка", 
            "тнт пушка", 
            "тнт-пушка")
            .loreKeyword("летящий динамит", "особых динамитов", "чужом привате")
            .numberMarker("PublicBukkitValues/litetntcannon:tnt-cannon", 1.0)),
        DYNAMITE(Category.EXPLOSIVE, "Динамит", "minecraft:tnt", DonorItemCatalog.named()),
        DYNAMITE_A(Category.EXPLOSIVE, "Динамит A", "minecraft:tnt", DonorItemCatalog.named()),
        DYNAMITE_B(Category.EXPLOSIVE, "Динамит B", "minecraft:tnt", DonorItemCatalog.named()),
        C4(Category.EXPLOSIVE, "С4 Взрывчатка", "minecraft:tnt", DonorItemCatalog.named()
            .loreKeyword("незеритового привата", "блоки обсидиана")),
        BLAST_WAVE(Category.EXPLOSIVE, "Разрывная волна", "minecraft:tnt", DonorItemCatalog.named()),
        DYNAMITE_B2(Category.EXPLOSIVE, "Динамит Б2", "minecraft:tnt", DonorItemCatalog.named()),
        STEALER(Category.EXPLOSIVE, "Стиллер", "minecraft:tnt", DonorItemCatalog.named()
            .loreKeyword("выпадает спавнер", "привязанным мобом")),
        RELIABLE_STEALER(Category.EXPLOSIVE, "Надёжный стиллер", "minecraft:tnt", DonorItemCatalog.named().alias("Надежный стиллер")),
        ICE_WAVE(Category.EXPLOSIVE, "Ледяная волна", "minecraft:tnt", DonorItemCatalog.named()),
        FILTER_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Фильтр", "minecraft:enchanted_book", DonorItemCatalog.prefix("Фильтр")),
        STUN_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Оглушение", "minecraft:enchanted_book", DonorItemCatalog.prefix("Оглушение")),
        SOWING_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Посев", "minecraft:enchanted_book", DonorItemCatalog.prefix("Посев")),
        IMPENETRABLE_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Непробиваемый", "minecraft:enchanted_book", DonorItemCatalog.prefix("Непробиваемый")),
        INDESTRUCTIBILITY_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Неразрушимость", "minecraft:enchanted_book", DonorItemCatalog.prefix("Неразрушимость")),
        EXPERIENCED_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Опытный", "minecraft:enchanted_book", DonorItemCatalog.prefix("Опытный")),
        CRITICAL_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Критический", "minecraft:enchanted_book", DonorItemCatalog.prefix("Критический")),
        ENCHANTMENT_COMBINER(Category.CUSTOM_ENCHANTMENT, "Объединение зачарований", "minecraft:enchanted_book", DonorItemCatalog.named()),
        DRILL_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Бур", "minecraft:enchanted_book", DonorItemCatalog.prefix("Бур")),
        RICH_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Богач", "minecraft:enchanted_book", DonorItemCatalog.prefix("Богач")),
        AUTO_SMELT_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Автоплавка", "minecraft:enchanted_book", DonorItemCatalog.prefix("Автоплавка")),
        LAVA_WALKER_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Лаваход", "minecraft:enchanted_book", DonorItemCatalog.prefix("Лаваход")),
        DEKLAIFMVPER_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Разрушитель", "minecraft:enchanted_book", DonorItemCatalog.prefix("Разрушитель")),
        FARMER_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Фермер", "minecraft:enchanted_book", DonorItemCatalog.prefix("Фермер")),
        MAGNETISM_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Магнетизм", "minecraft:enchanted_book", DonorItemCatalog.named()),
        LUMBERJACK_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Дровосек", "minecraft:enchanted_book", DonorItemCatalog.prefix("Дровосек")),
        MEGA_DRILL_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Мега-Бур", "minecraft:enchanted_book", DonorItemCatalog.prefix("Мега-Бур")),
        HOMING_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Самонаводка", "minecraft:enchanted_book", DonorItemCatalog.prefix("Самонаводка")),
        CRUSHER_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Крушитель", "minecraft:enchanted_book", DonorItemCatalog.prefix("Крушитель")),
        DELICATE_ENCHANT(Category.CUSTOM_ENCHANTMENT, "Деликатный", "minecraft:enchanted_book", DonorItemCatalog.prefix("Деликатный")),
        COMMON_SPHERE(Category.SPHERE, "Обычная сфера", "minecraft:player_head", DonorItemCatalog.named()),
        EPIC_SPHERE(Category.SPHERE, "Эпическая сфера", "minecraft:player_head", DonorItemCatalog.named()),
        LEGENDARY_SPHERE(Category.SPHERE, "Легендарная сфера", "minecraft:player_head", DonorItemCatalog.named()),
        MYTHIC_SPHERE(Category.SPHERE, "Мифическая сфера", "minecraft:player_head", DonorItemCatalog.named()),
        COMMON_TALISMAN(Category.TALISMAN, "Обычный талисман", "minecraft:totem_of_undying", DonorItemCatalog.named()),
        EPIC_TALISMAN(Category.TALISMAN, "Эпический талисман", "minecraft:totem_of_undying", DonorItemCatalog.named()),
        LEGENDARY_TALISMAN(Category.TALISMAN, "Легендарный талисман", "minecraft:totem_of_undying", DonorItemCatalog.named()),
        ETERNITY_TALISMAN(Category.TALISMAN, "Талисман Eternity", "minecraft:totem_of_undying", DonorItemCatalog.named()
            .stringMarker("itemServiceId/name", "сфера_eternity")
            .stringMarker("sphereEffect/name", "Eternity")),
        IMMORTALITY_RUNE(Category.RUNE, "Бессмертие", "minecraft:orange_dye", DonorItemCatalog.named()),
        RESTORATION_RUNE(Category.RUNE, "Восстановление", "minecraft:red_dye", DonorItemCatalog.named()),
        BACKPACK_I(Category.BACKPACK, "Рюкзак I уровень", "minecraft:pink_shulker_box", DonorItemCatalog.named()
            .alias("Рюкзак (I уровень)")
            .stringMarker("PublicBukkitValues/litebackpacks:backpack", "mini")
            .loreKeyword("нельзя поставить на землю", "вместимость")),
        BACKPACK_II(Category.BACKPACK, "Рюкзак II уровень", "minecraft:light_blue_shulker_box", DonorItemCatalog.named()
            .alias("Рюкзак (II уровень)")
            .stringMarker("PublicBukkitValues/litebackpacks:backpack", "normal")
            .loreKeyword("нельзя поставить на землю", "вместимость")),
        BACKPACK_III(Category.BACKPACK, "Рюкзак III уровень", "minecraft:red_shulker_box", DonorItemCatalog.named()
            .alias("Рюкзак (III уровень)")
            .stringMarker("PublicBukkitValues/litebackpacks:backpack", "big")
            .loreKeyword("нельзя поставить на землю", "вместимость")),
        BACKPACK_IV(Category.BACKPACK, "Рюкзак IV уровень", "minecraft:magenta_shulker_box", DonorItemCatalog.named()
            .alias("Рюкзак (IV уровень)")
            .stringMarker("PublicBukkitValues/litebackpacks:backpack", "huge")
            .loreKeyword("нельзя поставить на землю", "вместимость")),
        INFINITY_BACKPACK(Category.BACKPACK, "Рюкзак Infinity", "minecraft:lime_shulker_box", DonorItemCatalog.named()
            .alias("Рюкзак Iɴғɪɴɪᴛʏ")
            .stringMarker("PublicBukkitValues/litebackpacks:backpack", "infinity")
            .loreKeyword("нельзя поставить на землю", "вместимость", "открыть через")),
        SPECIAL_COMPASS(Category.MISC, "Особый компас", "minecraft:compass", DonorItemCatalog.named()
            .stringMarker("kringeItems/type", "RegionRadar")),
        ENCHANTED_APPLE(Category.MISC, "Зачарованное яблоко", "minecraft:enchanted_golden_apple", DonorItemCatalog.named()),
        STAN(Category.COMBAT_ITEM, "Стан", "minecraft:nether_star", DonorItemCatalog.named()
            .loreKeyword("создает куб", "кроме активатора")),
        JAKES_GOLDEN_PICKAXE(Category.TOOL, "Золотая кирка Джейка", "minecraft:golden_pickaxe", DonorItemCatalog.named()
            .loreKeyword("сломав спавнер этой киркой", "сохранив моба внутри")),
        GOLDEN_SPAWNER(Category.MISC, "Золотой Спавнер", "minecraft:spawner", DonorItemCatalog.named()),
        UNIQUE_CLAIM(Category.MISC, "Уникальный приват", "minecraft:ancient_debris", DonorItemCatalog.named()
            .loreKeyword("незеритового региона", "максимальный 4 уровень")),
        ANCIENT_DEBRIS(Category.MISC, "Древние обломки", "minecraft:ancient_debris", DonorItemCatalog.named()),
        SUN_HELMET(Category.ARMOR, "Шлем солнца", "minecraft:golden_helmet", DonorItemCatalog.named()
            .stringMarker("kringeItems/type", "SunHelmet")),
        UNIVERSAL_KEY(Category.MISC, "Универсальный ключ", "minecraft:tripwire_hook", DonorItemCatalog.named()
            .model(123433.0F)
            .loreKeyword("секретным хранилищем", "данжа")),
        VEX_SPAWN_EGG(Category.MISC, "Vex Spawn Egg", "minecraft:vex_spawn_egg", DonorItemCatalog.named()),
        ETERNITY_SHOVEL(Category.TOOL, "Лопата Eternity", "minecraft:netherite_shovel", DonorItemCatalog.named().alias("Лопата ᴇᴛᴇʀɴɪᴛʏ")),
        UNBREAKABLE_ELYTRA(Category.ARMOR, "Нерушимые элитры", "minecraft:elytra", DonorItemCatalog.named().loreKeyword("неразрушаемый"));

        private final String displayName;

        private final MatchRule rule;

        private final String baseItemId;

        private final Category category;

        // $VF: synthetic field
        @Override
        public String baseItemId() {
            return this.baseItemId;
        }

        @Override
        public List<String> loreKeywords() {
            return this.rule.loreKeywords();
        }

        @Override
        public String displayName() {
            return this.displayName;
        }

        private HolyWorld(Category category, String displayName, String baseItemId, MatchRule matchRule) {
            this.category = category;
            this.displayName = displayName;
            this.baseItemId = baseItemId;
            this.rule = matchRule.alias(displayName);
        }

        @Override
        public Category category() {
            return this.category;
        }

        @Override
        public Optional<Float> model() {
            return Optional.ofNullable(this.rule.model);
        }

        @Override
        public Server server() {
            return Server.HOLYWORLD;
        }
    }

    static final class Index {

        private static final Map<Server, Map<String, List<DonItem>>> ITEMS_BY_BASE_ITEM;

        private static final Map<String, FunTime> FUNTIME_BY_ID;

        private static final Map<Server, List<DonItem>> ITEMS_BY_SERVER;

        static {
            EnumMap<Server, List<DonItem>> var0 = new EnumMap<>(Server.class);
            var0.put(Server.FUNTIME, List.copyOf(Arrays.asList(FunTime.values())));
            var0.put(Server.HOLYWORLD, List.copyOf(Arrays.asList(HolyWorld.values())));
            ITEMS_BY_SERVER = Collections.unmodifiableMap(var0);
            EnumMap<Server, Map<String, List<DonItem>>> var1 = new EnumMap<>(Server.class);
            for (java.util.Map.Entry<Server, List<DonItem>> var3 : var0.entrySet()) {
                LinkedHashMap<String, List<DonItem>> var4 = new LinkedHashMap();
                for (DonItem var6 : var3.getValue()) {
                    var4.computeIfAbsent(var6.baseItemId(), var0x -> new ArrayList<>()).add(var6);
                }
                var4.replaceAll((var0x, var1x) -> List.copyOf(var1x));
                var1.put((Server) var3.getKey(), Collections.unmodifiableMap(var4));
            }
            ITEMS_BY_BASE_ITEM = Collections.unmodifiableMap(var1);
            HashMap<String, FunTime> var8 = new HashMap();
            for (FunTime var12 : FunTime.values()) {
                if (var12.rule.stableId != null) {
                    FunTime var7 = var8.put(var12.rule.stableId, var12);
                    if (var7 != null) {
                        throw new IllegalStateException("Duplicate FunTime item id: " + var12.rule.stableId);
                    }
                }
            }
            FUNTIME_BY_ID = Collections.unmodifiableMap(var8);
        }

        private Index() {
        }
    }

    record LoreEffectSignature(String name, String level, List<String> durations) {

        LoreEffectSignature(String name, String level, List<String> durations) {
            durations = List.copyOf(durations);
            this.name = name;
            this.level = level;
            this.durations = durations;
        }

        private boolean matches(String var1, boolean var2, boolean var3) {
            if (!var1.contains(this.name)) {
                return false;
            } else {
                return var2 && 
                    this.level != null && 
                    !var1.contains(this.level) ? false : !var3 || 
                    this.durations.isEmpty() || 
                    !this.durations.stream()
                    .noneMatch(var1::contains);
            }
        }
    }

    static final class MatchRule {

        private final List<NbtMarker> markers;

        private List<LoreEffectSignature> loreEffects;

        private Float model;

        private List<EffectSignature> effects;

        private final String stableId;

        private Integer potionColor;

        private final Set<String> prefixes;

        private final Set<String> aliases = new LinkedHashSet<>();

        private final List<String> loreKeywords;

        private List<AttributeSignature> attributes;

        private MatchRule effects(EffectSignature... effectSignatures) {
            this.effects = List.of(effectSignatures);
            return this;
        }

        private boolean nameMatches(String var1) {
            if (this.aliases.contains(var1)) {
                return true;
            } else {
                for (String var3 : this.prefixes) {
                    if (var1.equals(var3) || var1.startsWith(var3 + " ")) {
                        return true;
                    }
                }
                for (String var5 : this.aliases) {
                    if (!var5.isEmpty() && (var1.contains(var5) || var5.contains(var1))) {
                        return true;
                    }
                }
                return this.aliases.stream()
                    .anyMatch(var0 -> var0.contains("крушител")) && 
                    (var1.contains("крушител") || 
                    var1.contains("кру") && 
                    var1.contains("ител") || 
                    var1.contains("круш")) ? true : this.aliases.stream()
                    .anyMatch(var0 -> var0.contains("карател")) && 
                    (var1.contains("карател") || 
                    var1.contains("карат") || 
                    var1.contains("карая"));
            }
        }

        private MatchRule potionColor(int potionColor) {
            this.potionColor = potionColor;
            return this;
        }

        private MatchRule loreKeyword(String... values) {
            for (String var5 : values) {
                String var6 = DonorItemCatalog.normalizeName(var5);
                if (!var6.isEmpty()) {
                    this.loreKeywords.add(var6);
                }
            }
            return this;
        }

        private MatchRule alias(String... values) {
            for (String var5 : values) {
                String var6 = DonorItemCatalog.normalizeName(var5);
                if (!var6.isEmpty()) {
                    this.aliases.add(var6);
                }
            }
            return this;
        }

        private MatchRule model(float model) {
            this.model = model;
            return this;
        }

        private MatchRule numberMarker(String var1, double numberValue) {
            this.markers.add(NbtMarker.number(var1, numberValue));
            return this;
        }

        private MatchRule loreEffects(LoreEffectSignature... loreEffectSignatures) {
            this.loreEffects = List.of(loreEffectSignatures);
            return this;
        }

        private MatchRule stringMarker(String var1, String stringValue) {
            this.markers.add(NbtMarker.string(var1, stringValue));
            return this;
        }

        private boolean requiresStrongMatch() {
            return !this.markers.isEmpty() || 
                this.model != null || 
                this.potionColor != null || 
                !this.effects.isEmpty() || 
                !this.loreEffects.isEmpty() || 
                !this.attributes.isEmpty() || 
                !this.loreKeywords.isEmpty();
        }

        private List<String> loreKeywords() {
            return Collections.unmodifiableList(this.loreKeywords);
        }

        private boolean strongMatches(StackView stackView) {
            if (this.stableId != null && stackView.funTimeId().filter(this.stableId::equalsIgnoreCase).isPresent()) {
                return true;
            } else if (this.model != null && DonorItemCatalog.modelMatches(stackView.stack, stackView.customData, this.model)) {
                return true;
            } else {
                if (!this.loreKeywords.isEmpty()) {
                    for (String var3 : this.loreKeywords) {
                        if (stackView.normalizedLore.contains(var3)) {
                            return true;
                        }
                    }
                }
                if (this.potionColor != null && DonorItemCatalog.potionColorMatches(stackView.stack, this.potionColor)) {
                    return true;
                } else if (!this.effects.isEmpty() && DonorItemCatalog.effectsMatch(stackView.stack, this.effects)) {
                    return true;
                } else if (!this.attributes.isEmpty() && DonorItemCatalog.attributesMatch(stackView.stack, this.attributes)) {
                    return true;
                } else if (!this.attributes.isEmpty() && DonorItemCatalog.loreAttributesMatch(stackView.normalizedLore, this.attributes)) {
                    return true;
                } else {
                    for (NbtMarker nbtMarker : this.markers) {
                        if (nbtMarker.matches(stackView.customData)) {
                            return true;
                        }
                    }
                    return false;
                }
            }
        }

        private MatchRule prefix(String... values) {
            for (String var5 : values) {
                String var6 = DonorItemCatalog.normalizeName(var5);
                if (!var6.isEmpty()) {
                    this.prefixes.add(var6);
                }
            }
            return this;
        }

        private MatchRule attributes(AttributeSignature... attributeSignatures) {
            this.attributes = List.of(attributeSignatures);
            return this;
        }

        private MatchRule(String stableId) {
            this.prefixes = new LinkedHashSet<>();
            this.markers = new ArrayList<>();
            this.loreKeywords = new ArrayList<>();
            this.effects = List.of();
            this.loreEffects = List.of();
            this.attributes = List.of();
            this.stableId = stableId;
        }
    }

    record NbtMarker(List<String> path, String stringValue, Double numberValue) {

        private static List<String> splitPath(String var0) {
            return var0 != null && !var0.isBlank() ? Arrays.stream(var0.split("/")).filter(var0x -> !var0x.isBlank()).toList() : List.of();
        }

        private static NbtMarker number(String var0, double numberValue) {
            return new NbtMarker(splitPath(var0), null, numberValue);
        }

        private static NbtMarker string(String var0, String stringValue) {
            return new NbtMarker(splitPath(var0), stringValue, null);
        }

        private boolean matches(CompoundTag compoundTag) {
            if (this.path.isEmpty()) {
                return false;
            } else {
                CompoundTag compoundTag2 = compoundTag;
                for (int index = 0; index < this.path.size() - 1; index++) {
                    var compound = compoundTag2.getCompound(this.path.get(index));
                    if (compound.isEmpty()) {
                        return false;
                    }
                    compoundTag2 = (CompoundTag) compound.get();
                }
                String last = this.path.getLast();
                if (this.stringValue != null) {
                    return compoundTag2.getString(last).map(this.stringValue::equals).orElse(false);
                } else {
                    return this.numberValue != null ? compoundTag2.getDouble(last)
                        .map(var1x -> Math.abs(var1x - this.numberValue) <= 1.0E-6)
                        .orElse(false) : false;
                }
            }
        }
    }

    public record PotionEffectProfile(String effectId, int level, int durationTicks) {
    }

    public static enum Server {

        FUNTIME("funtime", "spookytime"), HOLYWORLD("holyworld");

        private final Set<String> addressMarkers;

        public boolean matchesAddress(String var1) {
            if (var1 != null && !var1.isBlank()) {
                String var2 = var1.toLowerCase(Locale.ROOT);
                return this.addressMarkers.stream().anyMatch(var2::contains);
            } else {
                return false;
            }
        }

        private Server(String... values) {
            this.addressMarkers = Set.of(values);
        }

        public static Optional<Server> fromAddress(String var0) {
            return Arrays.stream(values()).filter(server -> server.matchesAddress(var0)).findFirst();
        }
    }

    static final class StackView {

        private final String normalizedName;

        private final CompoundTag customData;

        private final ItemStack stack;

        private final String baseItemId;

        private final String normalizedLore;

        private Optional<String> funTimeId() {
            var compound = this.customData.getCompound("PublicBukkitValues");
            if (compound.isPresent()) {
                CompoundTag compoundTag = (CompoundTag) compound.get();
                Optional<String> optional = compoundTag.getString("minecraft:ftid").or(() -> compoundTag.getString("ftid"));
                if (optional.isPresent() && !((String) optional.get()).isBlank()) {
                    return optional;
                }
            }
            return this.customData.getString("minecraft:ftid").or(() -> this.customData.getString("ftid")).filter(var0 -> !var0.isBlank());
        }

        private StackView(ItemStack stack) {
            this.stack = stack;
            this.baseItemId = DonorItemCatalog.baseItemId(stack);
            this.normalizedName = DonorItemCatalog.normalizeName(stack.getHoverName().getString());
            StringBuilder textBuilder = new StringBuilder();
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    textBuilder.append(DonorItemCatalog.normalizeName(text.getString())).append(" ");
                }
            }
            if (textBuilder.isEmpty()) {
                try {
                    Minecraft client = Minecraft.getInstance();
                    TooltipContext tooltipContext = client.level != null ? TooltipContext.of(client.level) : TooltipContext.EMPTY;
                    for (Component text2 : stack.getTooltipLines(tooltipContext, client.player, TooltipFlag.NORMAL)) {
                        textBuilder.append(DonorItemCatalog.normalizeName(text2.getString())).append(" ");
                    }
                } catch (Throwable failure) {
                }
            }
            this.normalizedLore = textBuilder.toString();
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            this.customData = customData == null ? new CompoundTag() : customData.copyTag();
        }
    }
}
