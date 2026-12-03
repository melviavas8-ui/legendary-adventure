package klodovka.klaifmvp.combat;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.impl.combat.AntiBotModule;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class TargetScoring {

    public static LivingEntity getBestTarget(
        LocalPlayer player, 
        ClientLevel level, 
        double var2, 
        TargetSelectionOptions targetSelectionOptions, 
        Predicate<LivingEntity> predicate) {
        var targets = getTargets(player, level, var2, targetSelectionOptions);
        targets.removeIf(predicate.negate());
        if (targets.isEmpty()) {
            return null;
        } else {
            targets.sort(Comparator.comparingDouble(entity -> calculateTargetScore(player, entity, var2, targetSelectionOptions)));
            return (LivingEntity) targets.get(0);
        }
    }

    private static boolean isNaked(Player player) {
        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            if (equipmentSlot.getType() == Type.HUMANOID_ARMOR) {
                ItemStack itemBySlot = player.getItemBySlot(equipmentSlot);
                if (!itemBySlot.isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    public static List<LivingEntity> getTargets(LocalPlayer player, ClientLevel level, double var2, TargetSelectionOptions targetSelectionOptions) {
        double var5 = var2 * var2;
        return StreamSupport.stream(level.entitiesForRendering()
            .spliterator(), false)
            .filter(entity -> entity instanceof LivingEntity)
            .map(entity2 -> (LivingEntity) entity2)
            .filter(entity3 -> isValidTarget(player, entity3, var5, targetSelectionOptions))
            .collect(Collectors.toList());
    }

    private TargetScoring() {
    }

    public static LivingEntity getBestTarget(LocalPlayer player, ClientLevel level, double var2, TargetSelectionOptions targetSelectionOptions) {
        return getBestTarget(player, level, var2, targetSelectionOptions, entity -> true);
    }

    public static boolean isValidTarget(LocalPlayer player, LivingEntity entity, double var2, TargetSelectionOptions targetSelectionOptions) {
        if (entity == player) {
            return false;
        } else if (FakePlayers.isFakePlayer(entity)) {
            return entity.isAlive() && player.distanceToSqr(entity) <= var2;
        } else if (entity.isAlive() && entity.isAttackable()) {
            if (player.distanceToSqr(entity) > var2) {
                return false;
            } else if (entity.isInvisible() && !targetSelectionOptions.isTargetsInvisibles()) {
                return false;
            } else {
                if (entity instanceof Player player2) {
                    if (player2.isSpectator() || player2.isCreative()) {
                        return false;
                    }
                    if (AntiBotModule.isBot(player2)) {
                        return false;
                    }
                    if (FriendManager.INSTANCE.isFriend(player2.getGameProfile().name()) && !targetSelectionOptions.isTargetsFriends()) {
                        return false;
                    }
                    if (isNaked(player2) && !targetSelectionOptions.isTargetsNakedPlayers()) {
                        return false;
                    }
                    if (!targetSelectionOptions.isTargetsPlayers()) {
                        return false;
                    }
                } else if (entity instanceof Monster) {
                    if (!targetSelectionOptions.isTargetsMonsters()) {
                        return false;
                    }
                } else if (!(entity instanceof Animal) && !(entity instanceof AmbientCreature)) {
                    if (!(entity instanceof Villager)) {
                        return false;
                    }
                    if (!targetSelectionOptions.isTargetsVillagers()) {
                        return false;
                    }
                } else if (!targetSelectionOptions.isTargetsAnimals()) {
                    return false;
                }
                return true;
            }
        } else {
            return false;
        }
    }

    private static double calculateTargetScore(LocalPlayer player, LivingEntity entity, double var2, TargetSelectionOptions targetSelectionOptions) {
        double var5 = player.distanceTo(entity);
        double var7 = var5 / var2;
        double var9 = entity.getHealth() / entity.getMaxHealth();
        double var11 = entity.getArmorValue() / 20.0;
        double fovToEntity = RotationManager.getFovToEntity(player, entity);
        double var15 = fovToEntity / 180.0;
        return var7 * targetSelectionOptions.getDistanceWeight() + var9 * targetSelectionOptions.getHealthWeight() + var11 * targetSelectionOptions.getArmorWeight() + var15 * targetSelectionOptions.getFovWeight();
    }
}
