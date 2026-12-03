package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class AttackKnockback implements MinecraftAccess {

    private static final EquipmentSlot[] EQUIPMENT_SLOT = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    public static Vec3 applyAttack(LivingEntity entity, Vec3 vector, boolean var2, Vec3 vector2, float var4, float var5) {
        double var6 = resistance(entity);
        Vec3 vector3 = applyImpulse(vector, 0.4F, vector2.x - entity.getX(), vector2.z - entity.getZ(), var2, var6);
        if (var5 > 0.0F) {
            double var9 = Mth.sin(var4 * (float) (Math.PI / 180.0));
            double var11 = -Mth.cos(var4 * (float) (Math.PI / 180.0));
            vector3 = applyImpulse(vector3, var5, var9, var11, var2, var6);
        }
        return vector3;
    }

    public static float strength(boolean var0) {
        float attributeValue = (float) mc.player.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        attributeValue += enchantmentLevel(mc.player.getMainHandItem(), Enchantments.KNOCKBACK);
        return attributeValue / 2.0F + (var0 ? 0.5F : 0.0F);
    }

    private AttackKnockback() {
    }

    public static float currentStrength() {
        return strength(mc.player.isSprinting() && mc.player.getAttackStrengthScale(0.5F) > 0.9F);
    }

    private static double resistance(LivingEntity entity) {
        double[] values = new double[] { 0.0 };
        for (EquipmentSlot equipmentSlot : EQUIPMENT_SLOT) {
            entity.getItemBySlot(equipmentSlot).forEachModifier(equipmentSlot, (holder, attributeModifier) -> {
                if (holder.equals(Attributes.KNOCKBACK_RESISTANCE) && attributeModifier.operation() == Operation.ADD_VALUE) {
                    values[0] += attributeModifier.amount();
                }
            });
        }
        return Mth.clamp(Math.max(entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), values[0]), 0.0, 1.0);
    }

    private static int enchantmentLevel(ItemStack stack, ResourceKey<Enchantment> resourceKey) {
        for (Holder holder : stack.getEnchantments().keySet()) {
            if (holder.is(resourceKey)) {
                return stack.getEnchantments().getLevel(holder);
            }
        }
        return 0;
    }

    public static Vec3 applyImpulse(Vec3 vector, double var1, double var3, double var5, boolean var7, double var8) {
        double var10 = var1 * (1.0 - var8);
        if (!(var10 <= 0.0) && !(var3 * var3 + var5 * var5 < 1.0E-5F)) {
            Vec3 vector2 = new Vec3(var3, 0.0, var5).normalize().scale(var10);
            return new Vec3(vector.x / 2.0 - vector2.x, var7 ? Math.min(0.4, vector.y / 2.0 + var10) : vector.y, vector.z / 2.0 - vector2.z);
        } else {
            return vector;
        }
    }

    public static float yawToTarget(Vec3 vector, LivingEntity entity) {
        return (float) (Mth.atan2(entity.getZ() - vector.z, entity.getX() - vector.x) * 180.0F / (float) Math.PI) - 90.0F;
    }
}
