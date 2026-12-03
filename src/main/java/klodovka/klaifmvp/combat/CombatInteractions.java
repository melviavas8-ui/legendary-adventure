package klodovka.klaifmvp.combat;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class CombatInteractions {

    static boolean rayHitsBox(LocalPlayer player, AABB bounds, float var2, float var3, double var4) {
        Vec3 eyePosition = player.getEyePosition();
        AABB bounds2 = bounds.inflate(0.12);
        if (eyeToBoxEdge(eyePosition, bounds2) > var4) {
            return false;
        } else {
            Vec3 vector = Vec3.directionFromRotation(var3, var2);
            Vec3 vector2 = eyePosition.add(vector.scale(var4 + 0.5));
            var optional = bounds2.clip(eyePosition, vector2);
            return optional.isPresent() && ((Vec3) optional.get()).distanceTo(eyePosition) <= var4 + 0.5;
        }
    }

    static void beginAim(Minecraft client, LocalPlayer player, Vec3 vector) {
        beginAim(client, player, vector, false);
    }

    static boolean useOnTop(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3) {
        return useOnTop(client, player, pos, var3, false);
    }

    static void aimSilent(LocalPlayer player, Vec3 vector) {
        float[] values = aimAngles(player, vector);
        RotationManager.setRotation(values[0], values[1]);
    }

    private static boolean rayClear(Minecraft client, Vec3 vector, Vec3 vector2) {
        return rayClear(client, vector, vector2, null);
    }

    public static boolean isJumpBlockedByCeiling(Minecraft client, LocalPlayer player) {
        if (player == null || client.level == null) {
            return false;
        } else if (player.onGround() && 
            !player.isInWater() && 
            !player.isInLava() && 
            !player.onClimbable() && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.isPassenger()) {
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            double var8 = y + player.getBbHeight();
            AABB bounds = new AABB(x - 0.3, var8, z - 0.3, x + 0.3, y + 2.5, z + 0.3);
            boolean hasNext = client.level.getBlockCollisions(player, bounds).iterator().hasNext();
            AABB bounds2 = player.getBoundingBox().move(0.0, 0.05, 0.0);
            boolean hasNext2 = client.level.getBlockCollisions(player, bounds2).iterator().hasNext();
            return hasNext && hasNext2;
        } else {
            return false;
        }
    }

    static boolean facingWithin(LocalPlayer player, Vec3 vector, float var2) {
        float[] values = aimAngles(player, vector);
        float var4 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float var5 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        return Math.abs(Mth.wrapDegrees(values[0] - var4)) <= var2 && Math.abs(values[1] - var5) <= var2;
    }

    static boolean rayHitsFace(LocalPlayer player, BlockPos pos, Direction direction, float var3, float var4, double var5) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector = Vec3.directionFromRotation(var4, var3);
        BlockHitResult blockHitResult = player.level()
            .clip(new ClipContext(
            eyePosition, 
            eyePosition.add(vector.scale(var5 + 1.0)), 
            Block.OUTLINE, 
            Fluid.NONE, 
            player));
        return blockHitResult.getType() == Type.BLOCK && 
            blockHitResult.getBlockPos()
            .equals(pos) && 
            blockHitResult.getDirection() == direction && 
            blockHitResult.getLocation()
            .distanceTo(eyePosition) <= var5 + 0.75;
    }

    static double estimateDamage(LivingEntity entity, Vec3 vector, boolean var2, BlockPos pos) {
        double var4 = Math.sqrt(entity.distanceToSqr(vector));
        if (!(var4 > 12.0) && !(entity instanceof Player player && player.getAbilities().invulnerable)) {
            double var21 = Math.max(0.0, 1.0 - var4 / 12.0) * (var2 ? 1.0 : blockDensity(entity, vector, pos));
            double var8 = (var21 * var21 + var21) * 42.0 + 1.0;
            double damageAfterAbsorb = CombatRules.getDamageAfterAbsorb(
                entity, 
                (float) var8, 
                entity.damageSources()
                .explosion(null), 
                entity.getArmorValue(), 
                (float) entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            MobEffectInstance effect = entity.getEffect(MobEffects.RESISTANCE);
            if (effect != null) {
                damageAfterAbsorb *= Math.max(0.0, 1.0 - (effect.getAmplifier() + 1) * 0.2);
            }
            int var13 = 0;
            for (EquipmentSlot equipmentSlot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                ItemStack itemBySlot = entity.getItemBySlot(equipmentSlot);
                for (var entry : itemBySlot.getEnchantments().entrySet()) {
                    if (entry.getKey().is(Enchantments.PROTECTION)) {
                        var13 += entry.getIntValue();
                    } else if (entry.getKey().is(Enchantments.BLAST_PROTECTION)) {
                        var13 += entry.getIntValue() * 2;
                    }
                }
            }
            damageAfterAbsorb = CombatRules.getDamageAfterMagicAbsorb((float) damageAfterAbsorb, Math.min(20, var13));
            return Math.max(0.0, damageAfterAbsorb);
        } else {
            return 0.0;
        }
    }

    static boolean rayHitsBlock(LocalPlayer player, BlockPos pos, float var2, float var3, double var4) {
        Vec3 eyePosition = player.getEyePosition();
        if (eyePosition.distanceTo(Vec3.atCenterOf(pos)) > var4 + 0.75) {
            return false;
        } else {
            Vec3 vector = Vec3.directionFromRotation(var3, var2);
            BlockHitResult blockHitResult = player.level()
                .clip(new ClipContext(
                eyePosition, 
                eyePosition.add(vector.scale(var4 + 1.0)), 
                Block.OUTLINE, 
                Fluid.NONE, 
                player));
            return blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos);
        }
    }

    static Optional<ClickTarget> placeClick(Minecraft client, BlockPos pos) {
        if (client.level == null) {
            return Optional.empty();
        } else {
            Direction direction = placeSide(client, pos);
            if (direction == null) {
                return Optional.empty();
            } else {
                BlockPos pos2 = pos.relative(direction);
                Direction opposite = direction.getOpposite();
                return Optional.of(new ClickTarget(pos2, opposite, Vec3.atCenterOf(pos2)
                    .add(opposite.getStepX() * 0.5, opposite.getStepY() * 0.5, opposite.getStepZ() * 0.5)));
            }
        }
    }

    static boolean placeBlock(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3, boolean var4) {
        return placeBlock(client, player, pos, var3, false, var4);
    }

    static boolean withItemSticky(Minecraft client, LocalPlayer player, Item item, boolean var3, BooleanSupplier booleanSupplier) {
        int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(item));
        if (playerMenuSlot < 0) {
            return false;
        } else {
            int selectedSlot = player.getInventory().getSelectedSlot();
            boolean var7 = playerMenuSlot < 36;
            int var8 = var7 ? selectedSlot : playerMenuSlot - 36;
            if (var7 && !var3) {
                return false;
            } else {
                if (var7) {
                    InventoryClickCoordinator.click(
                        client.gameMode, 
                        player.inventoryMenu.containerId, 
                        playerMenuSlot, 
                        selectedSlot, 
                        ContainerInput.SWAP, 
                        player);
                } else if (var8 != selectedSlot) {
                    player.getInventory().setSelectedSlot(var8);
                    player.connection.send(new ServerboundSetCarriedItemPacket(var8));
                }
                return booleanSupplier.getAsBoolean();
            }
        }
    }

    static boolean withItem(Minecraft client, LocalPlayer player, Item item, boolean var3, BooleanSupplier booleanSupplier) {
        int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(item));
        if (playerMenuSlot < 0) {
            return false;
        } else {
            int selectedSlot = player.getInventory().getSelectedSlot();
            boolean var7 = playerMenuSlot < 36;
            int var8 = var7 ? selectedSlot : playerMenuSlot - 36;
            if (var7 && !var3) {
                return false;
            } else {
                if (var7) {
                    InventoryClickCoordinator.click(
                        client.gameMode, 
                        player.inventoryMenu.containerId, 
                        playerMenuSlot, 
                        selectedSlot, 
                        ContainerInput.SWAP, 
                        player);
                } else {
                    player.getInventory().setSelectedSlot(var8);
                    if (var8 != selectedSlot) {
                        player.connection.send(new ServerboundSetCarriedItemPacket(var8));
                    }
                }
                boolean var9;
                try {
                    var9 = booleanSupplier.getAsBoolean();
                } finally {
                    if (var7) {
                        InventoryClickCoordinator.click(
                            client.gameMode, 
                            player.inventoryMenu.containerId, 
                            playerMenuSlot, 
                            selectedSlot, 
                            ContainerInput.SWAP, 
                            player);
                    } else {
                        player.getInventory().setSelectedSlot(selectedSlot);
                        if (var8 != selectedSlot) {
                            player.connection.send(new ServerboundSetCarriedItemPacket(selectedSlot));
                        }
                    }
                }
                return var9;
            }
        }
    }

    static double eyeToBoxEdge(Vec3 vector, AABB bounds) {
        Vec3 vector2 = new Vec3(Math.clamp(vector.x, bounds.minX, bounds.maxX), Math.clamp(vector.y, bounds.minY, bounds.maxY), Math.clamp(vector.z, bounds.minZ, bounds.maxZ));
        return vector.distanceTo(vector2);
    }

    private static double blockDensity(LivingEntity entity, Vec3 vector, BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return 0.0;
        } else {
            AABB boundingBox = entity.getBoundingBox();
            int var5 = 0;
            int var6 = 0;
            for (double var7 = 0.0; var7 <= 1.0; var7 += 0.5) {
                for (double var9 = 0.0; var9 <= 1.0; var9 += 0.5) {
                    for (double var11 = 0.0; var11 <= 1.0; var11 += 0.5) {
                        Vec3 vector2 = new Vec3(Mth.lerp(var7, boundingBox.minX, boundingBox.maxX), Mth.lerp(var9, boundingBox.minY, boundingBox.maxY), Mth.lerp(var11, boundingBox.minZ, boundingBox.maxZ));
                        if (rayClear(client, vector2, vector, pos)) {
                            var5++;
                        }
                        var6++;
                    }
                }
            }
            return var6 == 0 ? 0.0 : (double) var5 / var6;
        }
    }

    static double estimateDamage(LivingEntity entity, Vec3 vector) {
        return estimateDamage(entity, vector, false, null);
    }

    static double estimateDamage(LivingEntity entity, Vec3 vector, boolean var2) {
        return estimateDamage(entity, vector, var2, null);
    }

    static Optional<Vec3> placeHitPoint(Minecraft client, BlockPos pos) {
        return placeClick(client, pos).map(ClickTarget::point);
    }

    private static boolean rayClear(Minecraft client, Vec3 vector, Vec3 vector2, BlockPos pos) {
        Vec3 vector3 = vector2.subtract(vector);
        int var5 = Math.max(1, (int) Math.ceil(vector3.length() / 0.25));
        BlockPos pos2 = null;
        for (int index = 0; index <= var5; index++) {
            BlockPos pos3 = BlockPos.containing(vector.add(vector3.scale((double) index / var5)));
            if (!pos3.equals(pos2)) {
                pos2 = pos3;
                if (pos != null && pos3.equals(pos)) {
                    return false;
                }
                BlockState blockState = client.level.getBlockState(pos3);
                if (!blockState.isAir() && 
                    !blockState.is(Blocks.COBWEB) && 
                    !blockState.canBeReplaced() && 
                    !blockState.getCollisionShape(client.level, pos3)
                    .isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean placeBlock(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3, boolean var4, boolean var5) {
        return placeBlock(client, player, pos, var3, var4, var5, true);
    }

    static boolean isCrystalBase(BlockState blockState) {
        return blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK);
    }

    static float[] aimAngles(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.getEyePosition());
        double var3 = Math.hypot(vector2.x, vector2.z);
        float var5 = (float) Math.toDegrees(Math.atan2(-vector2.x, vector2.z));
        float var6 = (float) Mth.clamp(-Math.toDegrees(Math.atan2(vector2.y, var3)), -90.0, 90.0);
        return new float[] { var5, var6 };
    }

    private static double blockDensity(LivingEntity entity, Vec3 vector) {
        return blockDensity(entity, vector, null);
    }

    private CombatInteractions() {
    }

    static Direction digFace(Minecraft client, LocalPlayer player, BlockPos pos) {
        if (client.level == null) {
            return Direction.UP;
        } else {
            Vec3 eyePosition = player.getEyePosition();
            Vec3 vector = Vec3.atCenterOf(pos);
            Vec3 vector2 = vector.subtract(eyePosition);
            double var6 = vector2.length();
            if (var6 < 1.0E-4) {
                return Direction.UP;
            } else {
                BlockHitResult blockHitResult = client.level.clip(new ClipContext(
                    eyePosition, 
                    vector.add(vector2.scale(0.6 / var6)), 
                    Block.OUTLINE, 
                    Fluid.NONE, 
                    player));
                return blockHitResult.getType() == Type.BLOCK && 
                    blockHitResult.getBlockPos()
                    .equals(pos) ? blockHitResult.getDirection() : Direction.UP;
            }
        }
    }

    static void beginAim(Minecraft client, LocalPlayer player, Vec3 vector, boolean var3) {
        float[] values = aimAngles(player, vector);
        RotationManager.setRotation(values[0], values[1]);
        if (player.connection != null) {
            player.connection.send(new Rot(RotationManager.getServerYaw(), RotationManager.getServerPitch(), player.onGround(), player.horizontalCollision));
        }
    }

    static void rotate(LocalPlayer player, Vec3 vector) {
        float[] values = aimAngles(player, vector);
        RotationManager.setRotation(values[0], values[1]);
    }

    public static boolean isReplaceable(Minecraft client, BlockPos pos) {
        BlockState blockState = client.level.getBlockState(pos);
        return blockState.canBeReplaced() && blockState.getFluidState().isEmpty();
    }

    static boolean pathBlocked(LocalPlayer player, Vec3 vector) {
        if (player.level() == null) {
            return true;
        } else {
            Vec3 eyePosition = player.getEyePosition();
            double var3 = eyePosition.distanceTo(vector);
            if (var3 < 1.0E-4) {
                return false;
            } else {
                BlockHitResult blockHitResult = player.level()
                    .clip(new ClipContext(
                    eyePosition, 
                    vector, 
                    Block.OUTLINE, 
                    Fluid.NONE, 
                    player));
                return blockHitResult.getType() == Type.BLOCK && blockHitResult.getLocation().distanceTo(eyePosition) < var3 - 0.6;
            }
        }
    }

    static boolean placeBlock(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3) {
        return placeBlock(client, player, pos, var3, false, true);
    }

    static boolean useOnTop(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3, boolean var4, boolean var5) {
        Vec3 vector = Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0);
        float yRot = player.getYRot();
        float xRot = player.getXRot();
        if (var3) {
            beginAim(client, player, vector, var4);
        }
        client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(vector, Direction.UP, pos, false));
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        if (var3 && !var4 && var5) {
            endAim(player, yRot, xRot);
        }
        return true;
    }

    static Direction placeSide(Minecraft client, BlockPos pos) {
        for (Direction direction : new Direction[] { Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP }) {
            BlockPos pos2 = pos.relative(direction);
            BlockState blockState = client.level.getBlockState(pos2);
            if (!blockState.canBeReplaced() && 
                blockState.getFluidState()
                .isEmpty() && 
                blockState.isFaceSturdy(client.level, pos2, direction.getOpposite())) {
                return direction;
            }
        }
        return null;
    }

    public static boolean placeBlock(
        Minecraft client, 
        LocalPlayer player, 
        BlockPos pos, 
        boolean var3, 
        boolean var4, 
        boolean var5, 
        boolean var6) {
        Direction direction = placeSide(client, pos);
        if (direction != null && (!var5 || !hasBlockingEntity(client, pos))) {
            BlockPos pos2 = pos.relative(direction);
            Direction opposite = direction.getOpposite();
            Vec3 vector = Vec3.atCenterOf(pos2).add(opposite.getStepX() * 0.5, opposite.getStepY() * 0.5, opposite.getStepZ() * 0.5);
            float yRot = player.getYRot();
            float xRot = player.getXRot();
            if (var3) {
                beginAim(client, player, vector, var4);
            }
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(vector, opposite, pos2, false));
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            if (var3 && !var4 && var6) {
                endAim(player, yRot, xRot);
            }
            return true;
        } else {
            return false;
        }
    }

    static void endAim(LocalPlayer player, float var1, float var2) {
        RotationManager.setRotation(var1, var2);
    }

    public static boolean isLowCeiling(Minecraft client, LocalPlayer player) {
        return player != null && 
            client.level != null && 
            client.level.getBlockCollisions(player, player.getBoundingBox()
            .move(0.0, 0.25, 0.0))
            .iterator()
            .hasNext();
    }

    public static boolean isWaterJumpCriticalAttempt(Minecraft client, LocalPlayer player) {
        return player != null && 
            player.isInWater() ? player.input != null && 
            player.input.keyPresses.jump() || 
            client.options.keyJump.isDown() : false;
    }

    public static boolean hasBlockingEntity(Minecraft client, BlockPos pos) {
        for (Entity entity : client.level.getEntities((Entity) null, new AABB(pos))) {
            if (entity.isAlive() && !(entity instanceof EndCrystal) && !(entity instanceof ItemEntity)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isInWeb(Minecraft client, LocalPlayer player) {
        if (player != null && client.level != null) {
            AABB bounds = player.getBoundingBox().deflate(0.001);
            BlockPos pos = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
            BlockPos pos2 = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
            for (BlockPos pos3 : BlockPos.betweenClosed(pos, pos2)) {
                if (client.level.getBlockState(pos3).is(Blocks.COBWEB)) {
                    return true;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    static boolean useOnTop(Minecraft client, LocalPlayer player, BlockPos pos, boolean var3, boolean var4) {
        return useOnTop(client, player, pos, var3, var4, true);
    }

    record ClickTarget(BlockPos clickBlock, Direction face, Vec3 point) {
    }
}
