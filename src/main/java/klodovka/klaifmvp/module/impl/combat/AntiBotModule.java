package klodovka.klaifmvp.module.impl.combat;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

public final class AntiBotModule extends Module implements MinecraftAccess {

    public final ModeSetting mode;

    private static final Set<UUID> botSet = new HashSet<>();

    private final Set<UUID> suspectSet = new HashSet<>();

    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private volatile long resetVersion;

    public final BooleanSetting removeFromWorld;

    public void reset() {
        this.resetVersion++;
        Minecraft.getInstance().execute(() -> {
            this.suspectSet.clear();
            botSet.clear();
        });
    }

    public static boolean isBot(UUID id) {
        if (id == null) {
            return false;
        } else if (FakePlayers.getFakePlayer() != null && id.equals(FakePlayers.getFakePlayer().getUUID())) {
            return false;
        } else {
            AntiBotModule module = ModuleManager.INSTANCE.getEnabled(AntiBotModule.class);
            return module == null ? false : botSet.contains(id);
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    public boolean isBotU(Entity entity) {
        return FakePlayers.isFakePlayer(entity) ? false : !entity.getUUID()
            .equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + entity.getName()
            .getString()).getBytes(StandardCharsets.UTF_8))) && 
            entity.isInvisible() && 
            !entity.getName()
            .getString()
            .contains("NPC") && 
            !entity.getName()
            .getString()
            .startsWith("[ZNPC]");
    }

    private void evaluateSuspectPlayer(Player player) {
        if (FakePlayers.isFakePlayer(player)) {
            this.suspectSet.remove(player.getUUID());
            botSet.remove(player.getUUID());
        } else {
            List previousArmor = null;
            if (!this.isFullyEquipped(player)) {
                previousArmor = this.getArmorItems(player);
            }
            if (this.isFullyEquipped(player) || this.hasArmorChanged(player, previousArmor)) {
                botSet.add(player.getUUID());
            }
            this.suspectSet.remove(player.getUUID());
        }
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private List<ItemStack> getArmorItems(Player player) {
        ArrayList<ItemStack> armor = new ArrayList();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            armor.add(player.getItemBySlot(slot));
        }
        return armor;
    }

    private boolean isArmorItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        } else {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable == null) {
                return false;
            } else {
                EquipmentSlot slot = equippable.slot();
                return slot == EquipmentSlot.HEAD || 
                    slot == EquipmentSlot.CHEST || 
                    slot == EquipmentSlot.LEGS || 
                    slot == EquipmentSlot.FEET;
            }
        }
    }

    public boolean isFullyEquipped(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!this.isArmorItem(stack) || stack.isEnchanted()) {
                return false;
            }
        }
        return true;
    }

    public boolean checkBot(Player player) {
        if (FakePlayers.isFakePlayer(player)) {
            return false;
        } else {
            String name = player.getName().getString();
            if (name.contains("NPC") || name.startsWith("[ZNPC]")) {
                return false;
            } else if (!player.isInvisible() && player.getCustomName() != null) {
                return false;
            } else {
                boolean suspectName = name.startsWith("CIT-") && !name.contains("NPC") && !name.startsWith("[ZNPC]");
                boolean detected = botSet.contains(player.getUUID());
                return suspectName || detected;
            }
        }
    }

    private void removePlayerBecauseLeftServer(ClientboundPlayerInfoRemovePacket packet) {
        packet.profileIds().forEach(id -> {
            this.suspectSet.remove(id);
            botSet.remove(id);
        });
    }

    public AntiBotModule() {
        super("AntiBot", "Prevents auras from attacking bots", ModuleCategory.COMBAT, -1);
        this.mode = this.register(new ModeSetting("Mode", "ReallyWorld", "Matrix", "ReallyWorld", "Divine"));
        this.removeFromWorld = this.register(new BooleanSetting("Remove from world", false));
    }

    private void reallyWorldMode(Minecraft client) {
        for (Player player : client.level.players()) {
            UUID id = player.getUUID();
            if (FakePlayers.isFakePlayer(player)) {
                botSet.remove(id);
                continue;
            }
            String name = player.getName().getString();
            if (!id.equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8))) && 
                !botSet.contains(id) && 
                !name.contains("NPC") && 
                !name.startsWith("[ZNPC]")) {
                botSet.add(id);
            }
        }
    }

    public boolean isDuplicateProfile(GameProfile profile) {
        Minecraft client = Minecraft.getInstance();
        return client.getConnection() == null ? false : client.getConnection()
            .getOnlinePlayers()
            .stream()
            .filter(onlinePlayer -> onlinePlayer.getProfile()
            .name()
            .equals(profile.name()) && 
            !onlinePlayer.getProfile()
            .id()
            .equals(profile.id()))
            .count() == 1L;
    }

    private boolean isRealPlayer(Entry entry, GameProfile profile) {
        return entry.latency() < 2 || profile.properties() != null && !profile.properties().isEmpty();
    }

    @Subscribe
    public void onGameTick(GameTickEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.getConnection() == null) {
            return;
        }
        if (!this.suspectSet.isEmpty()) {
            client.level.players()
                .stream()
                .filter(player -> this.suspectSet.contains(player.getUUID()))
                .toList()
                .forEach(this::evaluateSuspectPlayer);
        }
        if (this.mode.is("Matrix")) {
            this.matrixMode(client);
        } else if (this.mode.is("ReallyWorld")) {
            this.reallyWorldMode(client);
        } else if (this.mode.is("Divine")) {
            this.divineMode(client);
        }
        if (FakePlayers.getFakePlayer() != null) {
            UUID id = FakePlayers.getFakePlayer().getUUID();
            this.suspectSet.remove(id);
            botSet.remove(id);
        }
        this.removeDetectedBots(client);
    }

    private void matrixMode(Minecraft client) {
        var suspects = this.suspectSet.iterator();
        while (suspects.hasNext()) {
            UUID id = suspects.next();
            Player player = client.level.getPlayerByUUID(id);
            if (player != null) {
                if (FakePlayers.isFakePlayer(player)) {
                    botSet.remove(id);
                } else {
                    String name = player.getName().getString();
                    boolean suspectName = name.startsWith("CIT-") && !name.contains("NPC") && !name.contains("[ZNPC]");
                    int equipped = 0;
                    for (EquipmentSlot slot : ARMOR_SLOTS) {
                        if (!player.getItemBySlot(slot).isEmpty()) {
                            equipped++;
                        }
                    }
                    boolean onlineId = !player.getUUID()
                        .equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)));
                    if (equipped == 4 || suspectName || onlineId) {
                        botSet.add(id);
                    }
                }
            }
            suspects.remove();
        }
        if (client.player != null && client.player.tickCount % 100 == 0) {
            botSet.removeIf(id -> client.level.getPlayerByUUID(id) == null);
        }
    }

    private void divineMode(Minecraft client) {
        for (Player player : client.level.players()) {
            UUID id = player.getUUID();
            if (FakePlayers.isFakePlayer(player)) {
                botSet.remove(id);
                continue;
            }
            if (player == client.player) {
                continue;
            }
            var armor = this.getArmorItems(player);
            boolean pristineArmor = true;
            for (ItemStack stack : armor) {
                if (stack.isEmpty() || !stack.isEnchantable() || stack.getDamageValue() > 0) {
                    pristineArmor = false;
                    break;
                }
            }
            boolean basicArmor = false;
            for (ItemStack stack : armor) {
                Item item = stack.getItem();
                if (item == Items.LEATHER_BOOTS || 
                    item == Items.LEATHER_LEGGINGS || 
                    item == Items.LEATHER_CHESTPLATE || 
                    item == Items.LEATHER_HELMET || 
                    item == Items.IRON_BOOTS || 
                    item == Items.IRON_LEGGINGS || 
                    item == Items.IRON_CHESTPLATE || 
                    item == Items.IRON_HELMET) {
                    basicArmor = true;
                    break;
                }
            }
            String name = player.getName().getString();
            if (pristineArmor && 
                basicArmor && 
                player.getItemInHand(InteractionHand.OFF_HAND)
                .getItem() == Items.AIR && 
                player.getItemInHand(InteractionHand.MAIN_HAND)
                .getItem() != Items.AIR && 
                player.getFoodData()
                .getFoodLevel() == 20 && 
                !name.contains("NPC") && 
                !name.startsWith("[ZNPC]")) {
                botSet.add(id);
            } else {
                botSet.remove(id);
            }
        }
    }

    public boolean hasArmorChanged(Player player, List<ItemStack> previousArmor) {
        if (previousArmor == null) {
            return true;
        } else {
            var currentArmor = this.getArmorItems(player);
            if (currentArmor.size() != previousArmor.size()) {
                return true;
            } else {
                for (int index = 0; index < currentArmor.size(); index++) {
                    if (!ItemStack.matches((ItemStack) currentArmor.get(index), (ItemStack) previousArmor.get(index))) {
                        return true;
                    }
                }
                return false;
            }
        }
    }

    private void removeDetectedBots(Minecraft client) {
        if (this.removeFromWorld.getValue() && !botSet.isEmpty() && client.level != null) {
            for (Player player : List.copyOf(client.level.players())) {
                if (player != client.player) {
                    if (FakePlayers.isFakePlayer(player)) {
                        this.suspectSet.remove(player.getUUID());
                        botSet.remove(player.getUUID());
                    } else if (botSet.contains(player.getUUID())) {
                        String name = player.getName().getString();
                        if (!name.contains("NPC") && 
                            !name.startsWith("[ZNPC]") && 
                            (player.isInvisible() || 
                            player.getCustomName() == null) && 
                            (!player.getUUID()
                            .equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8))) || 
                            !(player.distanceToSqr(client.player) < 100.0) || 
                            name.length() >= 16 || 
                            player.isInvisible())) {
                            player.discard();
                        }
                    }
                }
            }
        }
    }

    public static boolean isBot(Player player) {
        if (player == null) {
            return false;
        } else if (FakePlayers.isFakePlayer(player)) {
            return false;
        } else {
            AntiBotModule module = ModuleManager.INSTANCE.getEnabled(AntiBotModule.class);
            return module == null ? false : module.checkBot(player);
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() != Phase.PRE) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (!(packet instanceof ClientboundPlayerInfoUpdatePacket || packet instanceof ClientboundPlayerInfoRemovePacket)) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        ClientPacketListener connection = client.getConnection();
        if (connection == null) {
            return;
        }
        long version = this.resetVersion;
        client.execute(() -> {
            if (!this.isEnabled() || this.resetVersion != version || client.getConnection() != connection) {
                return;
            }
            if (packet instanceof ClientboundPlayerInfoUpdatePacket update) {
                this.checkPlayerAfterSpawn(update);
            } else if (packet instanceof ClientboundPlayerInfoRemovePacket remove) {
                this.removePlayerBecauseLeftServer(remove);
            }
        });
    }

    private void checkPlayerAfterSpawn(ClientboundPlayerInfoUpdatePacket packet) {
        packet.entries().forEach(entry -> {
            GameProfile profile = entry.profile();
            if (profile != null && !this.isRealPlayer(entry, profile)) {
                if (this.isDuplicateProfile(profile)) {
                    botSet.add(profile.id());
                } else {
                    this.suspectSet.add(profile.id());
                }
            }
        });
    }
}
