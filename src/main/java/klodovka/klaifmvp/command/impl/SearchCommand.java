package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.autobuy.AutoBuyConfig;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.server.item.DonorItemCatalog;
import klodovka.klaifmvp.server.item.DonorItemCatalog.DonItem;
import klodovka.klaifmvp.server.item.DonorItemCatalog.FunTime;
import klodovka.klaifmvp.server.item.DonorItemCatalog.HolyWorld;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Server;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

public final class SearchCommand extends Command implements MinecraftAccess {

    private static String resolveDonItemQuery(DonItem donItem) {
        if (donItem instanceof HolyWorld holyWorld) {
            return switch(holyWorld) {
                case TNT_CANNON ->
                    "тнт пушка";
                case BACKPACK_I ->
                    "рюкзак 1 уровень";
                case BACKPACK_II ->
                    "рюкзак 2 уровень";
                case BACKPACK_III ->
                    "рюкзак 3 уровень";
                case BACKPACK_IV ->
                    "рюкзак 4 уровень";
                case INFINITY_BACKPACK ->
                    "рюкзак infinity";
                case COMMON_SPHERE ->
                    "обычная сфера";
                case EPIC_SPHERE ->
                    "эпическая сфера";
                case LEGENDARY_SPHERE ->
                    "легендарная сфера";
                case MYTHIC_SPHERE ->
                    "мифическая сфера";
                case ETERNITY_TALISMAN ->
                    "талисман eternity";
                default ->
                    donItem.displayName();
            };
        } else if (donItem instanceof FunTime funTime) {
            return switch(funTime) {
                case CRUSHER_HELMET ->
                    "Шлем Крушителя";
                case CRUSHER_CHESTPLATE ->
                    "Нагрудник Крушителя";
                case CRUSHER_LEGGINGS ->
                    "Поножи Крушителя";
                case CRUSHER_BOOTS ->
                    "Ботинки Крушителя";
                case CRUSHER_SWORD ->
                    "Меч Крушителя";
                case CRUSHER_MACE ->
                    "Булава Крушителя";
                case CRUSHER_TRIDENT ->
                    "Трезубец Крушителя";
                case CRUSHER_CROSSBOW ->
                    "Арбалет Крушителя";
                case CRUSHER_BOW ->
                    "Лук Крушителя";
                case CRUSHER_TALISMAN ->
                    "Талисман Крушителя";
                case SATAN_HELMET ->
                    "Шлем Сатаны";
                case SATAN_CHESTPLATE ->
                    "Нагрудник Сатаны";
                case SATAN_LEGGINGS ->
                    "Поножи Сатаны";
                case SATAN_BOOTS ->
                    "Ботинки Сатаны";
                case SATAN_SWORD ->
                    "Меч Сатаны";
                case SATAN_BOW ->
                    "Лук Сатаны";
                case PUNISHER_TALISMAN ->
                    "Талисман Карателя";
                case DISCORD_TALISMAN ->
                    "Талисман Раздора";
                case TYRANT_TALISMAN ->
                    "Талисман Тирана";
                case FURY_TALISMAN ->
                    "Талисман Ярости";
                case WHIRLWIND_TALISMAN ->
                    "Талисман Вихря";
                case DARKNESS_TALISMAN ->
                    "Талисман Мрака";
                case DEMON_TALISMAN ->
                    "Талисман Демона";
                case CHAOS_SPHERE ->
                    "Сфера Хаоса";
                case SATYR_SPHERE ->
                    "Сфера Сатира";
                case BEAST_SPHERE ->
                    "Сфера Бестии";
                case ARES_SPHERE ->
                    "Сфера Ареса";
                case HYDRA_SPHERE ->
                    "Сфера Гидры";
                case ICARUS_SPHERE ->
                    "Сфера Икара";
                case ERIS_SPHERE ->
                    "Сфера Эрида";
                case TITAN_SPHERE ->
                    "Сфера Титана";
                case TRAP ->
                    "Трапка";
                case SHEER_DUST ->
                    "Явная пыль";
                case FREEZE_SNOWBALL ->
                    "Снежок заморозка";
                case GODS_AURA ->
                    "Божья аура";
                case DISORIENTATION ->
                    "Дезориентация";
                case STRATUM ->
                    "Пласт";
                case FIERY_TORNADO ->
                    "Огненный смерч";
                case POPPER ->
                    "Хлопушка";
                case HOLY_WATER ->
                    "Святая вода";
                case RAGE_POTION ->
                    "Зелье Гнева";
                case PALADIN_POTION ->
                    "Зелье Палладина";
                case ASSASSIN_POTION ->
                    "Зелье Ассасина";
                case RADIATION_POTION ->
                    "Зелье Радиации";
                case DROWSINESS_POTION ->
                    "Снотворное";
                case AGONY_ARROW ->
                    "Мучительная стрела";
                case ZEUS_ARROW ->
                    "Стрела Зевса";
                case BLOOD_ARROW ->
                    "Кровавая стрела";
                case FREEZE_ARROW ->
                    "Стрела обледенения";
                case LIGHT_ARROW ->
                    "Световая стрела";
                case REJUVENATION_ARROW ->
                    "Стрела терапии";
                default ->
                    donItem.displayName();
            };
        } else {
            return donItem != null ? donItem.displayName() : null;
        }
    }

    public SearchCommand() {
        super("search", "Поиск предмета в руке на аукционе (/ah search)", ":mag:");
    }

    private static String checkSpecialItemOverrides(ItemStack stack, boolean var1, boolean var2) {
        String var3 = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
        if (var3.equals("enchanted_golden_apple")) {
            return var2 ? "зачарованное яблоко" : "чарка";
        } else if (!var3.equals("experience_bottle")) {
            return var3.equals("netherite_upgrade_smithing_template") && !var2 ? "отделка незеритовая" : null;
        } else {
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    String var7 = AuctionText.stripFormatting(text.getString());
                    if (var7.contains("50 ур") || var7.contains("50 ур.")) {
                        return "50";
                    }
                    if (var7.contains("100 ур") || var7.contains("100 ур.")) {
                        return "100";
                    }
                }
            }
            try {
                CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                if (customData != null && !customData.isEmpty()) {
                    CompoundTag compoundTag = customData.copyTag();
                    if (compoundTag != null && compoundTag.contains("holy-exp-bottle-value")) {
                        String var11 = compoundTag.getString("holy-exp-bottle-value").orElse("");
                        if ("5345".equals(var11)) {
                            return "50";
                        }
                        if ("30971".equals(var11)) {
                            return "100";
                        }
                    }
                }
            } catch (Throwable failure) {
            }
            return "опыт";
        }
    }

    @Override
    public List<String> aliases() {
        return List.of("ah", "ahsearch");
    }

    public static int executeSearch(String var0) {
        if (var0 != null && !var0.isBlank()) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.player.connection != null) {
                String var2 = cleanSearchQuery(var0);
                ChatMessages.addText(ChatMessages.gray("Поиск на аукционе: ").append(ChatMessages.white(var2)));
                if (client.player != null) {
                    client.player.closeContainer();
                }
                client.setScreenAndShow(null);
                if (client.gui != null) {
                    client.gui.setScreen(null);
                }
                client.player.connection.sendCommand("ah search " + var2);
                return 1;
            } else {
                return 0;
            }
        } else {
            ChatMessages.addText(ChatMessages.red("Укажите название предмета для поиска!"));
            return 0;
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.searchHandItem());
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("query", StringArgumentType.greedyString())
            .executes(commandContext2 -> executeSearch(StringArgumentType.getString(commandContext2, "query"))));
    }

    public static String resolveSearchQuery(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            String var1 = detectServer();
            boolean var2 = var1 != null && (var1.equalsIgnoreCase("FunTime") || var1.equalsIgnoreCase("SpookyTime"));
            boolean var3 = var1 != null && var1.equalsIgnoreCase("HolyWorld");
            String var4 = checkSpecialItemOverrides(stack, var2, var3);
            if (var4 != null && !var4.isBlank()) {
                return cleanSearchQuery(var4);
            } else {
                var optional = var2 ? DonorItemCatalog.find(stack, Server.FUNTIME) : (var3 ? DonorItemCatalog.find(stack, Server.HOLYWORLD) : DonorItemCatalog.find(stack));
                if (optional.isPresent()) {
                    String var6 = resolveDonItemQuery((DonItem) optional.get());
                    if (var6 != null && !var6.isBlank()) {
                        return cleanSearchQuery(var6);
                    }
                }
                String var10 = extractLore(stack);
                String var7 = matchByLoreAndId(stack, var10, var2, var3);
                if (var7 != null && !var7.isBlank()) {
                    return cleanSearchQuery(var7);
                } else {
                    if (stack.get(DataComponents.CUSTOM_NAME) != null) {
                        String var8 = AuctionText.stripFormatting(stack.getHoverName().getString());
                        String var9 = cleanSearchQuery(var8);
                        if (!var9.isBlank()) {
                            return var9;
                        }
                    }
                    String var11 = AuctionText.stripFormatting(stack.getHoverName().getString());
                    return cleanSearchQuery(var11);
                }
            }
        } else {
            return null;
        }
    }

    private static String extractLore(ItemStack stack) {
        ItemLore itemLore = stack.get(DataComponents.LORE);
        if (itemLore != null && !itemLore.lines().isEmpty()) {
            StringBuilder textBuilder = new StringBuilder();
            for (Component text : itemLore.lines()) {
                textBuilder.append(text.getString()).append(' ');
            }
            return AuctionText.normalize(textBuilder.toString());
        } else {
            return "";
        }
    }

    public static String detectServer() {
        var optional = DonorItemCatalog.currentServer();
        if (optional.isPresent()) {
            return optional.get() == Server.FUNTIME ? "FunTime" : "HolyWorld";
        } else {
            Minecraft client = Minecraft.getInstance();
            if (client.getCurrentServer() != null && client.getCurrentServer().ip != null) {
                String var2 = client.getCurrentServer().ip.toLowerCase(Locale.ROOT);
                if (var2.contains("funtime") || var2.contains("spookytime")) {
                    return "FunTime";
                }
                if (var2.contains("holyworld")) {
                    return "HolyWorld";
                }
            }
            try {
                String var4 = AutoBuyConfig.cfg().server;
                if (var4 != null && !var4.isBlank()) {
                    if (var4.equalsIgnoreCase("FunTime") || var4.equalsIgnoreCase("SpookyTime")) {
                        return "FunTime";
                    }
                    if (var4.equalsIgnoreCase("HolyWorld")) {
                        return "HolyWorld";
                    }
                }
            } catch (Throwable failure) {
            }
            return null;
        }
    }

    private int searchHandItem() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return 0;
        } else {
            ItemStack mainHandItem = client.player.getMainHandItem();
            if (mainHandItem == null || mainHandItem.isEmpty()) {
                mainHandItem = client.player.getOffhandItem();
            }
            if (mainHandItem != null && !mainHandItem.isEmpty()) {
                String var3 = resolveSearchQuery(mainHandItem);
                if (var3 != null && !var3.isBlank()) {
                    return executeSearch(var3);
                } else {
                    ChatMessages.addText(ChatMessages.red("Не удалось определить название предмета для поиска на аукционе!"));
                    return 0;
                }
            } else {
                ChatMessages.addText(ChatMessages.red("Возьмите предмет в руку для поиска!"));
                return 0;
            }
        }
    }

    public static String cleanSearchQuery(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = AuctionText.foldFancyFont(AuctionText.stripFormatting(var0));
            var1 = var1.replaceAll("(?i)\\[\\d+x\\d+]", "");
            var1 = var1.replace("★", "")
                .replace("⚡", "")
                .replace("xxx", "")
                .replace("XXX", "")
                .replace("[", "")
                .replace("]", "")
                .replace("«", "")
                .replace("»", "")
                .replace("\"", "");
            var1 = var1.replaceAll("^[\\s.,!?:;\\-_|+=/\\\\]+", "");
            var1 = var1.replaceAll("[\\s.,!?:;\\-_|+=/\\\\]+$", "");
            return var1.replaceAll("\\s+", " ").trim();
        }
    }

    private static String matchByLoreAndId(ItemStack stack, String var1, boolean var2, boolean var3) {
        if (var1 != null && !var1.isBlank()) {
            String var4 = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
            if (!var3) {
                if (var1.contains("оригинальный предмет") || var1.contains("крушител") || var1.contains("krush")) {
                    return switch(var4) {
                        case "netherite_helmet" ->
                            "Шлем Крушителя";
                        case "netherite_chestplate" ->
                            "Нагрудник Крушителя";
                        case "netherite_leggings" ->
                            "Поножи Крушителя";
                        case "netherite_boots" ->
                            "Ботинки Крушителя";
                        case "netherite_sword" ->
                            "Меч Крушителя";
                        case "mace" ->
                            "Булава Крушителя";
                        case "trident" ->
                            "Трезубец Крушителя";
                        case "netherite_pickaxe" ->
                            "Кирка Крушителя";
                        case "crossbow" ->
                            "Арбалет Крушителя";
                        case "bow" ->
                            "Лук Крушителя";
                        case "totem_of_undying" ->
                            "Талисман Крушителя";
                        default ->
                            null;
                    };
                }
                if ((var1.contains("строгий приговор") || 
                    var1.contains("карател") || 
                    var1.contains("карая")) && 
                    var4.equals("totem_of_undying")) {
                    return "Талисман Карателя";
                }
                if (var1.contains("сатан") || var1.contains("satan")) {
                    return switch(var4) {
                        case "netherite_helmet" ->
                            "Шлем Сатаны";
                        case "netherite_chestplate" ->
                            "Нагрудник Сатаны";
                        case "netherite_leggings" ->
                            "Поножи Сатаны";
                        case "netherite_boots" ->
                            "Ботинки Сатаны";
                        case "netherite_sword" ->
                            "Меч Сатаны";
                        case "bow" ->
                            "Лук Сатаны";
                        default ->
                            null;
                    };
                }
            }
            if (!var2) {
                if (var1.contains("eternity")) {
                    return switch(var4) {
                        case "netherite_leggings" ->
                            "штаны eternity";
                        case "netherite_helmet" ->
                            "шлем eternity";
                        case "netherite_chestplate" ->
                            "нагрудник eternity";
                        case "netherite_boots" ->
                            "ботинки eternity";
                        case "netherite_pickaxe" ->
                            "кирка eternity";
                        case "netherite_sword" ->
                            "меч eternity";
                        case "netherite_shovel" ->
                            "лопата eternity";
                        case "totem_of_undying" ->
                            "талисман eternity";
                        default ->
                            null;
                    };
                }
                if (var1.contains("infinity")) {
                    return switch(var4) {
                        case "netherite_leggings" ->
                            "поножи infinity";
                        case "netherite_helmet" ->
                            "шлем infinity";
                        case "netherite_chestplate" ->
                            "нагрудник infinity";
                        case "netherite_boots" ->
                            "ботинки infinity";
                        case "netherite_pickaxe" ->
                            "кирка infinity";
                        case "netherite_sword" ->
                            "меч infinity";
                        case "totem_of_undying" ->
                            "талисман infinity";
                        case "lime_shulker_box" ->
                            "рюкзак infinity";
                        default ->
                            null;
                    };
                }
                if ((var1.contains("stinger") || var1.contains("стингер")) && var4.equals("netherite_pickaxe")) {
                    return "кирка стингер";
                }
                if (var1.contains("цербер")) {
                    if (var4.equals("netherite_sword")) {
                        return "меч цербера";
                    }
                    if (var4.equals("player_head")) {
                        return "сфера цербера";
                    }
                }
                if (var1.contains("фармер") && var4.equals("netherite_sword")) {
                    return "фармер";
                }
                if (var1.contains("джейк") && var4.equals("golden_pickaxe")) {
                    return "золотая кирка джейка";
                }
                if ((var1.contains("летящий динамит") || 
                    var1.contains("тнт-пушка") || 
                    var1.contains("чужом привате")) && 
                    var4.equals("dispenser")) {
                    return "тнт пушка";
                }
                if (var1.contains("armortality") && var4.equals("player_head")) {
                    return "armortality";
                }
                if (var1.contains("immortality") && var4.equals("player_head")) {
                    return "immortality";
                }
            }
            return null;
        } else {
            return null;
        }
    }
}
