package klodovka.klaifmvp.fakeplayer;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

public final class FakePlayers {

    private static FakePlayer fakePlayer;

    public static final int FAKE_PLAYER_ID = -99999;

    public static void createElytra() {
        create(true);
    }

    public static boolean isTargetingFake() {
        if (isSpawned() && fakePlayer != null) {
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            return enabled != null && isFakePlayer(enabled.getTarget());
        } else {
            return false;
        }
    }

    public static void clear() {
        Minecraft client = Minecraft.getInstance();
        if (fakePlayer != null || client.level != null && client.level.getEntity(-99999) != null) {
            removeSilent();
            ChatMessages.addText(ChatMessages.gray("Фейк-плеер удалён."));
        } else {
            ChatMessages.error("Фейк-плеер не найден.");
        }
    }

    public static void handleAttack(Player player, FakePlayer fakePlayer) {
        if (player != null && fakePlayer != null && fakePlayer.isAlive()) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            float attackStrengthScale = player.getAttackStrengthScale(0.5F);
            ItemStack mainHandItem = player.getMainHandItem();
            float var4 = 1.0F;
            if (!mainHandItem.isEmpty()) {
                if (mainHandItem.is(Items.NETHERITE_SWORD)) {
                    var4 = 8.0F;
                } else if (mainHandItem.is(Items.DIAMOND_SWORD)) {
                    var4 = 7.0F;
                } else if (mainHandItem.is(Items.IRON_SWORD)) {
                    var4 = 6.0F;
                } else if (mainHandItem.is(Items.STONE_SWORD)) {
                    var4 = 5.0F;
                } else if (mainHandItem.is(Items.WOODEN_SWORD) || mainHandItem.is(Items.GOLDEN_SWORD)) {
                    var4 = 4.0F;
                } else if (mainHandItem.is(Items.NETHERITE_AXE)) {
                    var4 = 10.0F;
                } else if (mainHandItem.is(Items.DIAMOND_AXE)) {
                    var4 = 9.0F;
                } else if (mainHandItem.is(Items.IRON_AXE) || mainHandItem.is(Items.STONE_AXE) || mainHandItem.is(Items.WOODEN_AXE)) {
                    var4 = 9.0F;
                } else if (mainHandItem.is(Items.MACE)) {
                    var4 = 7.0F;
                } else if (mainHandItem.is(ItemTags.SWORDS)) {
                    var4 = 6.0F;
                } else if (mainHandItem.is(ItemTags.AXES)) {
                    var4 = 9.0F;
                } else {
                    try {
                        var4 = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    } catch (Throwable failure) {
                    }
                }
            }
            float var7 = var4 * (0.2F + attackStrengthScale * attackStrengthScale * 0.8F);
            boolean var5 = attackStrengthScale > 0.9F && 
                player.fallDistance > 0.0 && 
                !player.onGround() && 
                !player.onClimbable() && 
                !player.isInWater() && 
                !player.isMobilityRestricted() && 
                !player.isPassenger() && 
                !player.isSprinting();
            if (var5) {
                var7 *= 1.5F;
                fakePlayer.level().playPlayerSound(SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.crit(fakePlayer);
            } else if (attackStrengthScale > 0.9F) {
                fakePlayer.level().playPlayerSound(SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 1.0F);
            } else {
                fakePlayer.level().playPlayerSound(SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            fakePlayer.applyDamage(var7);
            player.resetAttackStrengthTicker();
        }
    }

    public static boolean isFakePlayer(Entity entity) {
        return entity != null && fakePlayer != null && (entity == fakePlayer || entity.getId() == -99999);
    }

    public static void create() {
        create(false);
    }

    private FakePlayers() {
    }

    public static FakePlayer getFakePlayer() {
        return fakePlayer;
    }

    public static boolean isSpawned() {
        Minecraft client = Minecraft.getInstance();
        return fakePlayer != null && fakePlayer.isAlive() && client.level != null && client.level.getEntity(fakePlayer.getId()) != null;
    }

    private static void create(boolean var0) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null) {
            if (fakePlayer != null || level.getEntity(-99999) != null) {
                removeSilent();
            }
            GameProfile gameProfile = player.getGameProfile();
            GameProfile gameProfile2 = new GameProfile(UUID.randomUUID(), gameProfile.name());
            try {
                gameProfile2.properties().putAll(gameProfile.properties());
            } catch (Exception failure) {
            }
            Object fakePlayer2 = var0 ? new ElytraFakePlayer(
                level, 
                gameProfile2, 
                player.getX(), 
                player.getZ(), 
                player.getYRot(), 
                player.getY()) : new FakePlayer(level, gameProfile2);
            ((FakePlayer) fakePlayer2).setId(-99999);
            if (!var0) {
                ((FakePlayer) fakePlayer2).setPos(player.getX(), player.getY(), player.getZ());
                ((FakePlayer) fakePlayer2).setYRot(player.getYRot());
                ((FakePlayer) fakePlayer2).setXRot(player.getXRot());
                ((FakePlayer) fakePlayer2).yHeadRot = player.getYHeadRot();
                ((FakePlayer) fakePlayer2).yBodyRot = player.yBodyRot;
                ((FakePlayer) fakePlayer2).yRotO = player.getYRot();
                ((FakePlayer) fakePlayer2).xRotO = player.getXRot();
            }
            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                ItemStack itemBySlot = player.getItemBySlot(equipmentSlot);
                if (!itemBySlot.isEmpty()) {
                    ((FakePlayer) fakePlayer2).setItemSlot(equipmentSlot, itemBySlot.copy());
                }
            }
            ((FakePlayer) fakePlayer2).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            ((FakePlayer) fakePlayer2).setHealth(20.0F);
            if (fakePlayer2 instanceof ElytraFakePlayer elytraFakePlayer) {
                elytraFakePlayer.prepareFlight();
            }
            level.addEntity((Entity) fakePlayer2);
            fakePlayer = (FakePlayer) fakePlayer2;
            ChatMessages.addText(ChatMessages.gray("Фейк-плеер создан на ")
                .append(ChatMessages.white(String.format("%.1f, %.1f, %.1f", ((FakePlayer) fakePlayer2).getX(), ((FakePlayer) fakePlayer2).getY(), ((FakePlayer) fakePlayer2).getZ())))
                .append(ChatMessages.gray(" | HP: 20 | Тотемы: ∞")));
            if (var0) {
                ChatMessages.addText(ChatMessages.gray("Полёт: 30–40 блоков над землёй, подъёмы и развороты | Фейерверк: каждые 10 секунд"));
            }
        } else {
            ChatMessages.error("Мир не загружен!");
        }
    }

    private static void removeSilent() {
        Minecraft client = Minecraft.getInstance();
        if (fakePlayer != null) {
            if (client.level != null) {
                try {
                    client.level.removeEntity(fakePlayer.getId(), RemovalReason.DISCARDED);
                } catch (Exception failure) {
                }
            }
            fakePlayer.discard();
            fakePlayer = null;
        }
        if (client.level != null) {
            Entity entity = client.level.getEntity(-99999);
            if (entity != null) {
                entity.discard();
                try {
                    client.level.removeEntity(-99999, RemovalReason.DISCARDED);
                } catch (Exception failure2) {
                }
            }
        }
    }
}
