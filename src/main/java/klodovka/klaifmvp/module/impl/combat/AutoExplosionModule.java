package klodovka.klaifmvp.module.impl.combat;

import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.PlayerAimPosition;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.UseItemEvent;
import klodovka.klaifmvp.event.player.BlockAttackEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.inventory.InventoryActions;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.rotation.Rotation;
import klodovka.klaifmvp.rotation.RotationController;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoExplosionModule extends Module implements MinecraftAccess {

    private BlockPos targetPos;

    private boolean needSync;

    private int crystalSearchTicks;

    private final MultiSelectSetting dontExplode;

    private final BooleanSetting placeOnRightClick;

    private boolean blocked;

    private AABB crystalArea;

    private final BooleanSetting test = this.register(new BooleanSetting("Test", true));

    private int oldSlot;

    public static AutoExplosionModule INSTANCE;

    private int targetSlot;

    private boolean canTriggerRightClickPlacement(BlockPos pos) {
        if (mc.player == null || mc.level == null) {
            return false;
        } else if (this.targetPos == null && !this.needSync) {
            if (this.crystalArea != null && this.crystalArea.intersects(new AABB(pos.above()))) {
                return false;
            } else if (mc.player.getCooldowns().isOnCooldown(Items.END_CRYSTAL.getDefaultInstance())) {
                return false;
            } else if (this.getCrystalHotbarSlot() == -1) {
                return false;
            } else {
                return !this.isAllowedTriggerItem(mc.player.getMainHandItem()) ? false : this.canPlaceCrystalOn(pos) && 
                    !this.shouldSkipExplosionAt(pos);
            }
        } else {
            return false;
        }
    }

    private void explodeInArea() {
        if (this.crystalArea != null && mc.player != null && mc.level != null && mc.gameMode != null) {
            var iterator = mc.level.getEntitiesOfClass(EndCrystal.class, this.crystalArea.inflate(0.25), endCrystal -> true).iterator();
            if (iterator.hasNext()) {
                EndCrystal endCrystal2 = (EndCrystal) iterator.next();
                if (this.shouldSkipExplosion(endCrystal2)) {
                    this.crystalArea = null;
                    this.crystalSearchTicks = 0;
                } else {
                    this.rotateToCrystal(endCrystal2);
                    mc.gameMode.attack(mc.player, endCrystal2);
                    mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    this.crystalArea = null;
                    this.crystalSearchTicks = 0;
                }
            }
        }
    }

    @Subscribe
    public void onItemUse(UseItemEvent event) {
        if (mc.player != null && mc.level != null) {
            if (mc.hitResult instanceof BlockHitResult blockHitResult) {
                BlockPos targetPos = blockHitResult.getBlockPos();
                if (this.placeOnRightClick.getValue() && this.canTriggerRightClickPlacement(targetPos)) {
                    int targetSlot = this.getCrystalHotbarSlot();
                    if (targetSlot != -1) {
                        this.targetPos = targetPos;
                        this.targetSlot = targetSlot;
                        this.blocked = false;
                        event.cancel();
                        return;
                    }
                }
                if (this.test.getValue()) {
                    int targetSlot2 = this.getCrystalHotbarSlot();
                    if (targetSlot2 != -1 && this.targetPos == null && !this.needSync) {
                        Item item = mc.player.getMainHandItem().getItem();
                        Item item2 = mc.player.getOffhandItem().getItem();
                        if ((!(item instanceof BlockItem) || 
                            item == Items.PLAYER_HEAD) && 
                            (!(item2 instanceof BlockItem) || 
                            item2 == Items.PLAYER_HEAD) && 
                            item != Items.END_CRYSTAL && 
                            item2 != Items.END_CRYSTAL && 
                            this.canPlaceCrystalOn(targetPos)) {
                            this.targetPos = targetPos;
                            this.targetSlot = targetSlot2;
                            this.blocked = false;
                            event.cancel();
                            return;
                        }
                    }
                    if (!mc.player.getCooldowns().isOnCooldown(Items.END_CRYSTAL.getDefaultInstance())) {
                        Block block = mc.level.getBlockState(targetPos).getBlock();
                        if (block == Blocks.OBSIDIAN || block == Blocks.BEDROCK) {
                            if (this.shouldSkipExplosionAt(targetPos)) {
                                return;
                            }
                            this.scheduleCrystalExplosion(targetPos);
                        }
                    }
                }
            }
        }
    }

    private boolean isProtectedResource(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            Item item = stack.getItem();
            return item == Items.TOTEM_OF_UNDYING || 
                item == Items.ENCHANTED_GOLDEN_APPLE || 
                item == Items.NETHERITE_CHESTPLATE || 
                item == Items.NETHERITE_HELMET || 
                item == Items.NETHERITE_LEGGINGS || 
                item == Items.NETHERITE_BOOTS || 
                item == Items.DIAMOND_HELMET || 
                item == Items.DIAMOND_CHESTPLATE || 
                item == Items.DIAMOND_LEGGINGS || 
                item == Items.DIAMOND_BOOTS || 
                item == Items.NETHER_STAR || 
                item == Items.ELYTRA || 
                item == Items.NETHERITE_INGOT || 
                item == Items.NETHERITE_SCRAP || 
                item == Items.ANCIENT_DEBRIS || 
                item == Items.PLAYER_HEAD || 
                item == Items.NETHERITE_SWORD || 
                item == Items.DIAMOND_SWORD || 
                item.getDescriptionId()
                .contains("shulker_box");
        } else {
            return false;
        }
    }

    public boolean shouldSkipExplosionAt(BlockPos pos) {
        return this.shouldSkipExplosionBox(new AABB(pos.above()).inflate(6.0));
    }

    @Subscribe
    public void onMotionPost(PlayerPositionSentEvent event) {
        if (this.needSync && mc.player != null && mc.player.getInventory().getSelectedSlot() == this.targetSlot) {
            mc.player.getInventory().setSelectedSlot(this.oldSlot);
        }
    }

    private void rotateToObsidian(Vec3 vector) {
        if (mc.player != null) {
            Vec3 eyePosition = mc.player.getEyePosition();
            Vec3 vector2 = vector.subtract(eyePosition);
            float yaw = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0);
            float pitch = (float) (-Math.toDegrees(Math.atan2(vector2.y, Math.hypot(vector2.x, vector2.z))));
            RotationController.update(new Rotation(yaw, pitch), 180.0F, 1, 6);
        }
    }

    public boolean shouldSkipExplosion(EndCrystal endCrystal) {
        return this.shouldSkipExplosionBox(endCrystal.getBoundingBox().inflate(6.0));
    }

    @Subscribe
    public void onBlockPlace(BlockAttackEvent event) {
        if (mc.player != null) {
            if (event.getBlock() == Blocks.OBSIDIAN) {
                if (this.shouldSkipExplosionAt(event.getPos())) {
                    return;
                }
                if (mc.player.getCooldowns().isOnCooldown(Items.END_CRYSTAL.getDefaultInstance())) {
                    return;
                }
                int targetSlot = this.getCrystalHotbarSlot();
                if (targetSlot != -1) {
                    this.targetPos = event.getPos();
                    this.targetSlot = targetSlot;
                    this.blocked = true;
                }
            }
        }
    }

    @Override
    public void onDisable() {
        if (this.needSync && mc.player != null) {
            if (mc.player.getInventory().getSelectedSlot() == this.targetSlot) {
                mc.player.getInventory().setSelectedSlot(this.oldSlot);
            }
            InventoryActions.syncCurrentPlayItem();
        }
        this.targetPos = null;
        this.crystalArea = null;
        this.crystalSearchTicks = 0;
        this.blocked = false;
        this.needSync = false;
        RotationController.getInstance().stopRotation();
        super.onDisable();
    }

    private boolean canPlaceCrystalOn(BlockPos pos) {
        if (mc.level == null) {
            return false;
        } else {
            Block block = mc.level.getBlockState(pos).getBlock();
            if (block != Blocks.OBSIDIAN && block != Blocks.BEDROCK) {
                return false;
            } else {
                BlockPos pos2 = pos.above();
                if (!mc.level.getBlockState(pos2).isAir()) {
                    return false;
                } else {
                    AABB bounds = new AABB(pos2.getX(), pos2.getY(), pos2.getZ(), pos2.getX() + 1.0, pos2.getY() + 2.0, pos2.getZ() + 1.0);
                    return mc.level.getEntities((Entity) null, bounds, entity -> true).isEmpty();
                }
            }
        }
    }

    private void rotateToCrystal(Entity entity) {
        if (entity != null && mc.player != null) {
            Vec3 vector = PlayerAimPosition.getVector(entity);
            float yaw = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0);
            float pitch = (float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z))));
            RotationController.update(new Rotation(yaw, pitch), 180.0F, 1, 6);
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (this.crystalArea != null && --this.crystalSearchTicks <= 0) {
                this.crystalArea = null;
            }
            if (this.needSync) {
                this.needSync = false;
                if (mc.player != null) {
                    if (mc.player.getInventory().getSelectedSlot() == this.targetSlot) {
                        mc.player.getInventory().setSelectedSlot(this.oldSlot);
                    }
                    InventoryActions.syncCurrentPlayItem();
                }
                this.explodeInArea();
            } else {
                if (this.targetPos != null && mc.player != null && mc.level != null && mc.gameMode != null) {
                    if (!this.canPlaceCrystalOn(this.targetPos)) {
                        this.targetPos = null;
                    } else {
                        if (!this.blocked) {
                            Vec3 vector = new Vec3(this.targetPos.getX() + 0.5, this.targetPos.getY() + 1.0, this.targetPos.getZ() + 0.5);
                            BlockHitResult blockHitResult = new BlockHitResult(vector, Direction.UP, this.targetPos, false);
                            if (!mc.player.getInventory().getItem(this.targetSlot).is(Items.END_CRYSTAL)) {
                                this.targetPos = null;
                                return;
                            }
                            this.rotateToObsidian(blockHitResult.getLocation());
                            this.oldSlot = mc.player.getInventory().getSelectedSlot();
                            if (this.oldSlot != this.targetSlot) {
                                mc.player.getInventory().setSelectedSlot(this.targetSlot);
                                InventoryActions.syncCurrentPlayItem();
                            }
                            this.needSync = this.oldSlot != this.targetSlot;
                            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockHitResult);
                            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            this.scheduleCrystalExplosion(this.targetPos);
                            this.targetPos = null;
                            return;
                        }
                        this.blocked = false;
                    }
                }
                this.explodeInArea();
            }
        }
    }

    public static boolean isProtectedCrystal(EndCrystal endCrystal) {
        AutoExplosionModule enabled = ModuleManager.INSTANCE.getEnabled(AutoExplosionModule.class);
        return enabled != null && enabled.shouldSkipExplosion(endCrystal);
    }

    private void scheduleCrystalExplosion(BlockPos pos) {
        this.crystalArea = new AABB(pos.above()).inflate(0.5);
        this.crystalSearchTicks = 7;
    }

    private boolean shouldSkipExplosionBox(AABB bounds) {
        if (mc.level == null) {
            return false;
        } else {
            if (this.dontExplode.isSelected("Друзей")) {
                for (Player player : mc.level.players()) {
                    if (player != mc.player && 
                        player.isAlive() && 
                        FriendManager.INSTANCE.isFriend(player.getGameProfile()
                        .name()) && 
                        bounds.intersects(player.getBoundingBox())) {
                        return true;
                    }
                }
            }
            if (this.dontExplode.isSelected("Ресурсы")) {
                for (ItemEntity itemEntity : mc.level.getEntitiesOfClass(ItemEntity.class, bounds, itemEntity2 -> true)) {
                    if (this.isProtectedResource(itemEntity.getItem())) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    public static boolean isProtectedCrystal(BlockPos pos) {
        AutoExplosionModule enabled = ModuleManager.INSTANCE.getEnabled(AutoExplosionModule.class);
        return enabled != null && enabled.shouldSkipExplosionAt(pos);
    }

    private int getCrystalHotbarSlot() {
        if (mc.player == null) {
            return -1;
        } else {
            for (int index = 0; index < 9; index++) {
                if (mc.player.getInventory().getItem(index).is(Items.END_CRYSTAL)) {
                    return index;
                }
            }
            return -1;
        }
    }

    public AutoExplosionModule() {
        super("AutoExplosion", "Автоматически взрывает кристаллы", ModuleCategory.COMBAT, -1);
        this.placeOnRightClick = this.register(new BooleanSetting("Ставить по ПКМ", true));
        this.dontExplode = this.register(new MultiSelectSetting("Не взрывать", List.of("Друзей"), "Ресурсы", "Друзей"));
        INSTANCE = this;
    }

    private boolean isAllowedTriggerItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        } else if (stack.has(DataComponents.FOOD)) {
            return false;
        } else {
            Item item = stack.getItem();
            if (item instanceof BlockItem && item != Items.PLAYER_HEAD) {
                return false;
            } else {
                return item == Items.END_CRYSTAL ? false : item != Items.POTION && 
                    item != Items.SPLASH_POTION && 
                    item != Items.LINGERING_POTION && 
                    item != Items.BOW && 
                    item != Items.CROSSBOW && 
                    item != Items.TRIDENT;
            }
        }
    }
}
