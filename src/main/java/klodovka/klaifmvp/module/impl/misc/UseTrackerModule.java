package klodovka.klaifmvp.module.impl.misc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

public final class UseTrackerModule extends Module {

    private static final int TOTEM_STATUS = 35;

    private static final Pattern WEATHER_SUFFIX = Pattern.compile("(?i)(?:\\s|§[0-9a-fk-or])*\ud83c\udf27(?:\ud83c\udf27|\\x{FE0F}|\\s|§[0-9a-fk-or])*$");

    private final Set<UUID> using;

    private static net.minecraft.locale.Language cachedGameLanguage;

    public final BooleanSetting trackChorus;

    public final BooleanSetting trackFood;

    private static ResourceManager cachedLanguageResources;

    public final BooleanSetting trackPotions;

    public final BooleanSetting trackPearls;

    public final BooleanSetting trackTotems = this.register(new BooleanSetting("Track Totems", true));

    private static net.minecraft.locale.Language cachedRussianLanguage;

    private final Map<UUID, ActiveUse> activeUses;

    private static net.minecraft.locale.Language cachedEnglishLanguage = net.minecraft.locale.Language.DEFAULT_INSTANCE;

    public final BooleanSetting showInChat;

    private final Set<Integer> knownProjectiles;

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (this.trackTotems.getValue() && 
            event.getPhase() == Phase.PRE && 
            event.getPacket() instanceof ClientboundEntityEventPacket clientboundEntityEventPacket && 
            clientboundEntityEventPacket.getEventId() == 35) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                if (clientboundEntityEventPacket.getEntity(client.level) instanceof Player player && player != client.player) {
                    this.announce(player, Component.empty()
                        .append(displayPlayerName(player))
                        .append(ChatMessages.gray(Translations.totemLost(""))));
                }
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clear();
    }

    @Override
    public void onEnable() {
        this.clear();
    }

    private void trackConsumables(Minecraft client) {
        boolean var2 = this.trackFood.getValue() || this.trackPotions.getValue() || this.trackChorus.getValue();
        if (!var2) {
            this.activeUses.clear();
            this.using.clear();
        } else {
            HashSet<UUID> uUIDs = new HashSet();
            for (Player player : client.level.players()) {
                if (player != client.player) {
                    UUID uUID = player.getUUID();
                    uUIDs.add(uUID);
                    boolean usingItem = player.isUsingItem();
                    if (usingItem) {
                        ItemStack useItem = player.getUseItem();
                        ActiveUse activeUse = this.activeUses.get(uUID);
                        if (activeUse != null) {
                            if (ItemStack.isSameItemSameComponents(useItem, activeUse.stack)) {
                                activeUse.ticks++;
                            } else {
                                this.activeUses.remove(uUID);
                                this.using.remove(uUID);
                                if (this.isTrackedUsable(useItem)) {
                                    this.using.add(uUID);
                                    this.activeUses.put(uUID, new ActiveUse(useItem.copy(), player.getUsedItemHand()));
                                }
                            }
                        } else if (this.isTrackedUsable(useItem)) {
                            this.using.add(uUID);
                            this.activeUses.put(uUID, new ActiveUse(useItem.copy(), player.getUsedItemHand()));
                        }
                    } else if (this.using.remove(uUID)) {
                        ActiveUse activeUse2 = this.activeUses.remove(uUID);
                        if (activeUse2 != null && wasConsumed(player, activeUse2)) {
                            this.announceUse(player, displayItemName(activeUse2.stack));
                        }
                    }
                }
            }
            this.using.retainAll(uUIDs);
            this.activeUses.keySet().retainAll(uUIDs);
        }
    }

    private void trackProjectiles(Minecraft client) {
        if (!this.trackPearls.getValue() && !this.trackPotions.getValue()) {
            this.knownProjectiles.clear();
        } else {
            HashSet<Integer> set = new HashSet();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (!entity.isRemoved()) {
                    boolean var5 = entity instanceof ThrownEnderpearl;
                    boolean var6 = entity instanceof AbstractThrownPotion;
                    if (var5 || var6) {
                        int id = entity.getId();
                        set.add(id);
                        if (this.knownProjectiles.add(id) && 
                            (!var5 || 
                            this.trackPearls.getValue()) && 
                            (!var6 || 
                            this.trackPotions.getValue())) {
                            Player player = this.resolveThrower(client, entity);
                            if (player != null && player != client.player) {
                                String var9;
                                if (var5) {
                                    ItemStack item = ((ThrownEnderpearl) entity).getItem();
                                    var9 = displayItemName(item.isEmpty() ? new ItemStack(Items.ENDER_PEARL) : item);
                                } else {
                                    ItemStack item2 = ((AbstractThrownPotion) entity).getItem();
                                    var9 = displayItemName(item2.isEmpty() ? new ItemStack(Items.SPLASH_POTION) : item2);
                                }
                                this.announceUse(player, var9);
                            }
                        }
                    }
                }
            }
            this.knownProjectiles.retainAll(set);
        }
    }

    private static void updateLanguages() {
        ResourceManager cachedLanguageResources2 = Minecraft.getInstance().getResourceManager();
        net.minecraft.locale.Language cachedGameLanguage2 = net.minecraft.locale.Language.getInstance();
        if (cachedLanguageResources2 != cachedLanguageResources || cachedGameLanguage2 != cachedGameLanguage) {
            cachedLanguageResources = cachedLanguageResources2;
            cachedGameLanguage = cachedGameLanguage2;
            cachedEnglishLanguage = net.minecraft.locale.Language.DEFAULT_INSTANCE;
            try {
                cachedEnglishLanguage = ClientLanguage.loadFrom(cachedLanguageResources2, List.of("en_us"), false);
                cachedRussianLanguage = ClientLanguage.loadFrom(cachedLanguageResources2, List.of("en_us", "ru_ru"), false);
            } catch (RuntimeException failure) {
                cachedRussianLanguage = null;
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.level != null && client.player != null) {
            this.trackConsumables(client);
            this.trackProjectiles(client);
        } else {
            this.clear();
        }
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    private void clear() {
        this.activeUses.clear();
        this.using.clear();
        this.knownProjectiles.clear();
    }

    private Player resolveThrower(Minecraft client, Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() instanceof Player player) {
            return player;
        } else if (entity.tickCount > 5) {
            return null;
        } else {
            Player player2 = null;
            double var11 = 16.0;
            for (Player player3 : client.level.players()) {
                double var8 = player3.distanceToSqr(entity);
                if (var8 < var11) {
                    var11 = var8;
                    player2 = player3;
                }
            }
            return player2;
        }
    }

    public UseTrackerModule() {
        super("UseTracker", "Shows other players' used items and broken totems", ModuleCategory.MISC, -1);
        this.trackFood = this.register(new BooleanSetting("Track Food", true));
        this.trackPotions = this.register(new BooleanSetting("Track Potions", true));
        this.trackPearls = this.register(new BooleanSetting("Track Ender Pearls", true));
        this.trackChorus = this.register(new BooleanSetting("Track Chorus Fruit", true));
        this.showInChat = this.register(new BooleanSetting("Show In Chat", true));
        this.activeUses = new HashMap<>();
        this.using = new HashSet<>();
        this.knownProjectiles = new HashSet<>();
    }

    private static boolean wasConsumed(Player player, ActiveUse activeUse) {
        int var2 = activeUse.stack.is(Items.DRIED_KELP) ? 12 : 20;
        if (activeUse.ticks < var2) {
            return false;
        } else {
            ItemStack stack = activeUse.hand == InteractionHand.OFF_HAND ? player.getOffhandItem() : player.getMainHandItem();
            ItemStack stack2 = activeUse.stack;
            if (stack2.is(Items.POTION) && stack.is(Items.GLASS_BOTTLE)) {
                return true;
            } else if (stack2.is(Items.MILK_BUCKET) && stack.is(Items.BUCKET)) {
                return true;
            } else if (isBowlFood(stack2) && stack.is(Items.BOWL)) {
                return true;
            } else {
                return ItemStack.isSameItemSameComponents(stack, stack2) ? stack.getCount() < stack2.getCount() : stack2.getCount() == 1;
            }
        }
    }

    private static String displayItemName(ItemStack stack, klodovka.klaifmvp.i18n.Language language, net.minecraft.locale.Language language2, net.minecraft.locale.Language language3) {
        Component hoverName = stack.getHoverName();
        String var5 = WEATHER_SUFFIX.matcher(hoverName.getString()).replaceFirst("");
        String var6 = vanillaNameKey(stack, hoverName);
        if (var6 == null) {
            var6 = vanillaNameKey(stack, stack.getItemName());
            if (var6 == null) {
                var6 = vanillaNameKey(stack, stack.getItem().getDefaultInstance().getItemName());
            }
            if (var6 == null || 
                !var5.equalsIgnoreCase(language2.getOrDefault(var6, var6)) && 
                (language3 == null || 
                !var5.equalsIgnoreCase(language3.getOrDefault(var6, var6)))) {
                return var5;
            }
        }
        net.minecraft.locale.Language language4 = language == klodovka.klaifmvp.i18n.Language.RUSSIAN && language3 != null ? language3 : language2;
        return WEATHER_SUFFIX.matcher(language4.getOrDefault(var6, var5)).replaceFirst("");
    }

    private static String displayItemName(ItemStack stack) {
        updateLanguages();
        return displayItemName(stack, klodovka.klaifmvp.i18n.Language.current(), cachedEnglishLanguage, cachedRussianLanguage);
    }

    private boolean isTrackedUsable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        } else if (stack.is(Items.CHORUS_FRUIT)) {
            return this.trackChorus.getValue();
        } else {
            ItemUseAnimation useAnimation = stack.getUseAnimation();
            if (useAnimation == ItemUseAnimation.EAT || stack.has(DataComponents.FOOD)) {
                return this.trackFood.getValue();
            } else {
                return useAnimation != ItemUseAnimation.DRINK && 
                    !stack.is(Items.POTION) && 
                    !stack.is(Items.MILK_BUCKET) && 
                    !stack.has(DataComponents.POTION_CONTENTS) ? false : this.trackPotions.getValue();
            }
        }
    }

    private void announce(Player player, Component text) {
        if (this.showInChat.getValue()) {
            ChatMessages.addText(text);
        }
        NotificationsHud.useTracker(text, player.getGameProfile().name());
    }

    private static Component displayPlayerName(Player player) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo playerInfo = connection == null ? null : connection.getPlayerInfo(player.getUUID());
        Component text = playerInfo == null ? null : playerInfo.getTabListDisplayName();
        return text != null && 
            !text.getString()
            .isBlank() && 
            !text.getString()
            .strip()
            .equalsIgnoreCase(player.getGameProfile()
            .name()) ? text.copy() : player.getDisplayName()
            .copy();
    }

    private static boolean isBowlFood(ItemStack stack) {
        return stack.is(Items.MUSHROOM_STEW) || 
            stack.is(Items.RABBIT_STEW) || 
            stack.is(Items.BEETROOT_SOUP) || 
            stack.is(Items.SUSPICIOUS_STEW);
    }

    private static String vanillaNameKey(ItemStack stack, Component text) {
        if (text.getContents() instanceof TranslatableContents translatableContents && 
            translatableContents.getArgs().length == 0 && 
            text.getSiblings()
            .isEmpty()) {
            String key = translatableContents.getKey();
            String descriptionId = stack.getItem().getDescriptionId();
            return !key.equals(descriptionId) && !key.startsWith(descriptionId + ".") ? null : key;
        } else {
            return null;
        }
    }

    private void announceUse(Player player, String var2) {
        this.announce(player, Component.empty()
            .append(displayPlayerName(player))
            .append(ChatMessages.gray(Translations.usedItem("", var2))));
    }

    static final class ActiveUse {

        int ticks;

        final ItemStack stack;

        final InteractionHand hand;

        ActiveUse(ItemStack stack, InteractionHand hand) {
            this.stack = stack;
            this.hand = hand;
            this.ticks = 0;
        }
    }
}
