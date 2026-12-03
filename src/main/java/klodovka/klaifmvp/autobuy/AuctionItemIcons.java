package klodovka.klaifmvp.autobuy;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.serialization.Codec;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentPatch.Builder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class AuctionItemIcons {

    private static final DataComponentType<?>[] VISUAL = new DataComponentType[] { DataComponents.PROFILE, DataComponents.ITEM_MODEL, DataComponents.CUSTOM_MODEL_DATA, DataComponents.DYED_COLOR, DataComponents.POTION_CONTENTS, DataComponents.TRIM, DataComponents.EQUIPPABLE };

    private static final String SKIN_CERBER = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjA5NWE3ZmQ5MGRhYTFiYmU3MDY5MDg5NzQwZTA1ZDBiZmM2NjI5NmVlM2M0MGVlNzFhNGUwYTY2MTZiMmJiYyJ9fX0=";

    private static long lastSave = 0L;

    private static final String SKIN_IMMORTALITY = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODNlZDRjZTIzOTMzZTY2ZTA0ZGYxNjA3MDY0NGY3NTk5ZWViNTUzMDdmN2VhZmU4ZDkyZjQwZmIzNTIwODYzYyJ9fX0=";

    private static final String SKIN_ARMORTALITY = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWE2MmI5ZGU2YTI2Yjg2ODY5Y2EyMmVhNDBmMWJkZTgwYTA0MzBhNTQ1NDdiZWNjZThmZGE4NzA3Nzc3MjU4ZiJ9fX0=";

    private static void decorate(AuctionItemRule auctionItemRule, ItemStack stack) {
        if (auctionItemRule != null && stack != null && !stack.isEmpty()) {
            String var2 = auctionItemRule.displayName != null ? auctionItemRule.displayName.toLowerCase(Locale.ROOT) : "";
            String var3 = auctionItemRule.itemId != null ? auctionItemRule.itemId.toLowerCase(Locale.ROOT) : "";
            String var4 = auctionItemRule.searchQuery != null ? auctionItemRule.searchQuery.toLowerCase(Locale.ROOT) : "";
            if (stack.getItem() == Items.PLAYER_HEAD) {
                StringBuilder textBuilder = new StringBuilder();
                if (auctionItemRule.markers != null) {
                    for (AuctionItemMarker auctionItemMarker : auctionItemRule.markers) {
                        if (auctionItemMarker != null && auctionItemMarker.value != null) {
                            textBuilder.append(" ").append(auctionItemMarker.value.toLowerCase(Locale.ROOT));
                        }
                    }
                }
                String var9 = (var2 + " " + var4 + " " + textBuilder + " " + (auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword.toLowerCase(Locale.ROOT) : "")).toLowerCase(Locale.ROOT);
                if (var9.contains("armortality") || 
                    var9.contains("арморталити") || 
                    var9.contains("armortlity") || 
                    var9.contains("ᴀʀᴍᴏʀᴛᴀʟɪᴛʏ")) {
                    stack.set(DataComponents.PROFILE, profile("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWE2MmI5ZGU2YTI2Yjg2ODY5Y2EyMmVhNDBmMWJkZTgwYTA0MzBhNTQ1NDdiZWNjZThmZGE4NzA3Nzc3MjU4ZiJ9fX0="));
                } else if (var9.contains("immortality") || 
                    var9.contains("имморталити") || 
                    var9.contains("immortal") || 
                    var9.contains("ɪᴍᴍᴏʀᴛᴀʟɪᴛʏ")) {
                    stack.set(DataComponents.PROFILE, profile("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODNlZDRjZTIzOTMzZTY2ZTA0ZGYxNjA3MDY0NGY3NTk5ZWViNTUzMDdmN2VhZmU4ZDkyZjQwZmIzNTIwODYzYyJ9fX0="));
                } else if (var9.contains("цербер") || var9.contains("cerber")) {
                    stack.set(DataComponents.PROFILE, profile("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjA5NWE3ZmQ5MGRhYTFiYmU3MDY5MDg5NzQwZTA1ZDBiZmM2NjI5NmVlM2M0MGVlNzFhNGUwYTY2MTZiMmJiYyJ9fX0="));
                }
            } else if (stack.getItem() == Items.POTION || stack.getItem() == Items.SPLASH_POTION) {
                int var8 = 16766720;
                if (var2.contains("исцелен")) {
                    var8 = 16262179;
                } else if (var2.contains("черепаш")) {
                    var8 = 2970744;
                } else if (var2.contains("невидим")) {
                    var8 = 8553876;
                } else if (var2.contains("сил")) {
                    var8 = 9643043;
                } else if (var2.contains("скорост")) {
                    var8 = 8171462;
                }
                stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(var8), List.of(), Optional.empty()));
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
            } else if (auctionItemRule.requireCustom || 
                auctionItemRule.loreKeyword != null || 
                var2.contains("infinity") || 
                var2.contains("eternity") || 
                var2.contains("stinger") || 
                var2.contains("джейка") || 
                var2.contains("золотой") || 
                var2.contains("уникальн") || 
                var2.contains("секретн") || 
                var2.contains("компас") || 
                var2.contains("стан") || 
                var2.contains("талисман") || 
                var2.contains("меч") || 
                var2.contains("кирка") || 
                var2.contains("шлем") || 
                var2.contains("нагрудник") || 
                var2.contains("поножи") || 
                var2.contains("штаны") || 
                var2.contains("ботинки") || 
                var3.contains("sword") || 
                var3.contains("pickaxe")) {
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
            }
            if (auctionItemRule.displayName != null && !auctionItemRule.displayName.isBlank()) {
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(auctionItemRule.displayName));
            }
        }
    }

    private static <T> boolean copy(Builder builder, ItemStack stack, DataComponentType<T> dataComponentType) {
        T var3 = stack.get(dataComponentType);
        if (var3 == null) {
            return false;
        } else {
            builder.set(dataComponentType, var3);
            return true;
        }
    }

    private AuctionItemIcons() {
    }

    // $VF: Removed empty exception range
    public static ItemStack build(AuctionItemRule auctionItemRule, Item item) {
        if (item == null) {
            return ItemStack.EMPTY;
        } else {
            String var2 = auctionItemRule == null ? null : auctionItemRule.iconData;
            if (var2 != null && !var2.isEmpty()) {
                try {
                    RegistryOps registryOps = ops();
                    if (registryOps == null) {
                        ItemStack stack = new ItemStack(item);
                        ensureModel(stack, item);
                        decorate(auctionItemRule, stack);
                        return stack;
                    } else {
                        CompoundTag compoundTag = NbtUtils.snbtToStructure(var2);
                        DataComponentPatch dataComponentPatch = (DataComponentPatch) DataComponentPatch.CODEC.parse(registryOps, compoundTag)
                            .result()
                            .orElse(null);
                        if (dataComponentPatch != null && !dataComponentPatch.isEmpty()) {
                            ItemStack stack2 = new ItemStack(item.builtInRegistryHolder(), 1, dataComponentPatch);
                            ensureModel(stack2, item);
                            decorate(auctionItemRule, stack2);
                            return stack2;
                        } else {
                            ItemStack stack3 = new ItemStack(item);
                            ensureModel(stack3, item);
                            decorate(auctionItemRule, stack3);
                            return stack3;
                        }
                    }
                } catch (Throwable failure) {
                    ItemStack stack4 = new ItemStack(item);
                    ensureModel(stack4, item);
                    decorate(auctionItemRule, stack4);
                    return stack4;
                }
            } else {
                ItemStack stack5 = new ItemStack(item);
                ensureModel(stack5, item);
                decorate(auctionItemRule, stack5);
                return stack5;
            }
        }
    }

    public static void capture(AuctionItemRule auctionItemRule, ItemStack stack) {
        if (auctionItemRule != null && stack != null && !stack.isEmpty()) {
            try {
                RegistryOps registryOps = ops();
                if (registryOps == null) {
                    return;
                }
                Builder builder = DataComponentPatch.builder();
                boolean var4 = false;
                for (DataComponentType dataComponentType : VISUAL) {
                    var4 |= copy(builder, stack, dataComponentType);
                }
                ItemEnchantments itemEnchantments = stack.get(DataComponents.ENCHANTMENTS);
                Boolean var15 = stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
                if (Boolean.TRUE.equals(var15) || itemEnchantments != null && !itemEnchantments.isEmpty()) {
                    builder.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
                    var4 = true;
                }
                if (!var4) {
                    if (auctionItemRule.iconData == null) {
                        auctionItemRule.iconData = "";
                    }
                    return;
                }
                Codec codec = DataComponentPatch.CODEC;
                Tag tag = (Tag) codec.encodeStart(registryOps, builder.build()).result().orElse(null);
                if (!(tag instanceof CompoundTag compoundTag)) {
                    return;
                }
                String iconData = NbtUtils.structureToSnbt(compoundTag);
                if (iconData.equals(auctionItemRule.iconData)) {
                    return;
                }
                auctionItemRule.iconData = iconData;
                auctionItemRule.cachedStack = null;
                long lastSave2 = System.currentTimeMillis();
                if (lastSave2 - lastSave > 2000L) {
                    lastSave = lastSave2;
                    AutoBuyConfig.save();
                }
            } catch (Throwable failure) {
            }
        }
    }

    private static void ensureModel(ItemStack stack, Item item) {
        if (stack != null && !stack.isEmpty() && stack.get(DataComponents.ITEM_MODEL) == null) {
            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (key != null) {
                stack.set(DataComponents.ITEM_MODEL, key);
            }
        }
    }

    private static ResolvableProfile profile(String var0) {
        ImmutableMultimap immutableMultimap = ImmutableMultimap.of("textures", new Property("textures", var0));
        PropertyMap map = new PropertyMap(immutableMultimap);
        GameProfile gameProfile = new GameProfile(UUID.nameUUIDFromBytes(var0.getBytes(StandardCharsets.UTF_8)), "Sphere", map);
        return ResolvableProfile.createResolved(gameProfile);
    }

    // $VF: Removed empty exception range
    private static RegistryOps<Tag> ops() {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() != null) {
            return client.getConnection().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        } else {
            try {
                return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(NbtOps.INSTANCE);
            } catch (Throwable failure) {
                return null;
            }
        }
    }
}
