package klodovka.klaifmvp.module.impl.combat;

import com.google.gson.JsonElement;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationOwner;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class AutoTotemModule extends Module implements MinecraftAccess, AutomationOwner {

    private int pendingSlot;

    public final NumberSetting health;

    private int headReturnSlot;

    public final BooleanSetting goldenApples;

    private int emergencyRetryTicks;

    public final BooleanSetting returnHead;

    private static final double SAFE_FALL_DISTANCE = 3.0;

    private boolean emergencyPending;

    private boolean releasePending;

    private static final int ANCHOR_RADIUS_XZ = 4;

    private static final double FALL_CLIP_DEPTH = 128.0;

    private static final float REVERT_SAFETY_BUFFER = 1.0F;

    public final BooleanSetting skipTalismans;

    private static final int ANCHOR_RADIUS_Y = 2;

    private int freezeTicks;

    private ItemStack rememberedHeadStack;

    private static final int BYPASS_STILL_TICKS = 2;

    private Object activeLevel;

    public final MultiSelectSetting dangers;

    private static final double DANGER_RADIUS = 6.0;

    public final ModeSetting swapMode = this.register(new ModeSetting("Режим свапа", "Быстрый", "Быстрый", "Обход", "DonutSMP") {

        @Override
        public String readValue(JsonElement element) {
            String asString = element.getAsString();
            if ("Обычный".equalsIgnoreCase(asString) || "Быстрый".equalsIgnoreCase(asString)) {
                return "Быстрый";
            } else {
                return !"Обход".equalsIgnoreCase(asString) && !"Обход".equalsIgnoreCase(asString) ? super.readValue(element) : "Обход";
            }
        }

        {
            Objects.requireNonNull(AutoTotemModule.this);
        }
    });

    private int settleTicks;

    private LocalPlayer activePlayer;

    public final NumberSetting elytraHealth;

    private void rememberHeadReturnSlot(LocalPlayer player, int headReturnSlot) {
        ItemStack offhandItem = player.getOffhandItem();
        if (this.rememberedHeadStack.isEmpty()) {
            if (this.isReturnableItem(offhandItem)) {
                this.headReturnSlot = headReturnSlot;
                this.rememberedHeadStack = offhandItem.copy();
            }
        } else if (!this.isRememberedHead(offhandItem) && !this.isReturnableItem(offhandItem)) {
            if (this.headReturnSlot != -1 && !this.isRememberedHeadSlot(player, this.headReturnSlot)) {
                this.headReturnSlot = this.findRememberedHeadSlot(player);
            }
        } else {
            this.headReturnSlot = headReturnSlot;
        }
    }

    private boolean anchorNearby(LocalPlayer player) {
        BlockPos pos = player.blockPosition();
        for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-4, -2, -4), pos.offset(4, 2, 4))) {
            if (mc.level.getBlockState(pos2).is(Blocks.RESPAWN_ANCHOR)) {
                return true;
            }
        }
        return false;
    }

    private float getEffectiveHealth(LocalPlayer player) {
        float health = player.getHealth();
        if (this.goldenApples.getValue() && (player.hasEffect(MobEffects.ABSORPTION) || player.getAbsorptionAmount() > 0.0F)) {
            health += Math.max(0.0F, player.getAbsorptionAmount());
        }
        return health;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetSession();
    }

    private boolean isRememberedHeadSlot(LocalPlayer player, int var2) {
        return var2 >= 9 && var2 < player.inventoryMenu.slots.size() && this.isRememberedHead(player.inventoryMenu.getSlot(var2).getItem());
    }

    private static boolean isThreatItem(ItemStack stack, boolean var1, boolean var2) {
        return var1 && (stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN)) || var2 && stack.is(Items.MACE);
    }

    private void resetSession() {
        this.releasePending = false;
        this.emergencyPending = false;
        this.activePlayer = null;
        this.activeLevel = null;
        this.pendingSlot = -1;
        this.freezeTicks = 0;
        this.emergencyRetryTicks = 0;
        this.settleTicks = 0;
        this.clearHeadMemory();
        AutomationCoordinator.INSTANCE.release(this);
    }

    private boolean elytraTotemNeeded(LocalPlayer player) {
        if (!this.dangers.isSelected("Elytra")) {
            return false;
        } else {
            return !player.getItemBySlot(EquipmentSlot.CHEST)
                .is(Items.ELYTRA) ? false : this.getEffectiveHealth(player) <= this.elytraHealth.getValue();
        }
    }

    private boolean explosionNearby(AABB bounds) {
        return !mc.level.getEntitiesOfClass(PrimedTnt.class, bounds)
            .isEmpty() ? true : !mc.level.getEntitiesOfClass(Creeper.class, bounds, creeper -> creeper.isIgnited() || 
            creeper.getSwellDir() > 0)
            .isEmpty();
    }

    private void takeTotem(LocalPlayer player) {
        int totemSlot = this.findTotemSlot(player);
        if (totemSlot == -1) {
            this.pendingSlot = -1;
            this.freezeTicks = 0;
        } else {
            if (this.returnHead.getValue()) {
                this.rememberHeadReturnSlot(player, totemSlot);
            }
            this.performSwap(totemSlot);
        }
    }

    private boolean isReturnableItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else {
            return stack.is(Items.PLAYER_HEAD) ? true : !stack.is(Items.TOTEM_OF_UNDYING) || stack.isEnchanted();
        }
    }

    private boolean performSwap(int pendingSlot) {
        LocalPlayer player = this.player();
        if (!this.swapMode.is("Обход") && !this.swapMode.is("DonutSMP")) {
            this.pendingSlot = -1;
            this.freezeTicks = 0;
            if (!AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.EMERGENCY, EnumSet.of(AutomationResource.INVENTORY))) {
                return false;
            } else if (!InventoryActionManager.equipOffhandNow(pendingSlot)) {
                AutomationCoordinator.INSTANCE.release(this);
                return false;
            } else {
                this.emergencyPending = false;
                this.releasePending = true;
                this.emergencyRetryTicks = serverLatencyTicks(player);
                return true;
            }
        } else {
            if (this.pendingSlot != pendingSlot) {
                this.pendingSlot = pendingSlot;
                this.freezeTicks = 2;
            }
            if (this.freezeTicks > 0) {
                this.freezeTicks--;
                LocalPlayer player2 = this.player();
                if (player2 != null) {
                    stopPlayerMovement(player2);
                }
            }
            if (this.freezeTicks > 0) {
                return false;
            } else if (AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.EMERGENCY, EnumSet.of(AutomationResource.INVENTORY))) {
                if (!InventoryActionManager.equipOffhandNow(pendingSlot)) {
                    AutomationCoordinator.INSTANCE.release(this);
                    return false;
                } else {
                    this.pendingSlot = -1;
                    this.emergencyPending = false;
                    this.releasePending = true;
                    this.emergencyRetryTicks = serverLatencyTicks(player);
                    if (this.swapMode.is("DonutSMP")) {
                        this.settleTicks = 1;
                    }
                    return true;
                }
            } else {
                return false;
            }
        }
    }

    private static int serverLatencyTicks(LocalPlayer player) {
        if (player != null && player.connection != null) {
            PlayerInfo playerInfo = player.connection.getPlayerInfo(player.getUUID());
            int var2 = playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
            return Math.clamp((long) ((var2 + 49) / 50), 1, 4);
        } else {
            return 1;
        }
    }

    private boolean spearThreatPresent(LocalPlayer player) {
        for (Player player2 : mc.level.players()) {
            if (player2 != player && 
                player2.isAlive() && 
                !player2.isSpectator() && 
                player2.isUsingItem() && 
                player2.getUseItem()
                .is(ItemTags.SPEARS)) {
                return true;
            }
        }
        return false;
    }

    private boolean armedPlayerNearby(LocalPlayer player, AABB bounds) {
        boolean selected = this.dangers.isSelected("Obsidian");
        boolean selected2 = this.dangers.isSelected("Mace");
        if (!selected && !selected2) {
            return false;
        } else {
            for (Player player2 : mc.level.getEntitiesOfClass(Player.class, bounds, player3 -> player3 != player)) {
                if (player2.isAlive() && 
                    !player2.isSpectator() && 
                    (isThreatItem(player2.getMainHandItem(), selected, selected2) || 
                    isThreatItem(player2.getOffhandItem(), selected, selected2))) {
                    return true;
                }
            }
            return false;
        }
    }

    private boolean isUsableTotem(ItemStack stack) {
        return stack.is(Items.TOTEM_OF_UNDYING) && (!this.skipTalismans.getValue() || !stack.isEnchanted());
    }

    public boolean hasPendingTotemSwap() {
        return this.isEnabled() && 
            (this.emergencyPending || 
            this.pendingSlot != -1 || 
            this.freezeTicks > 0 || 
            this.swapMode.is("DonutSMP") && 
            this.releasePending);
    }

    private static void stopPlayerMovement(LocalPlayer player) {
        player.setSprinting(false);
    }

    private boolean dangerNearby(LocalPlayer player) {
        AABB bounds = player.getBoundingBox().inflate(6.0);
        return this.dangers.isSelected("Fall") && 
            this.lethalFall(player) || 
            this.dangers.isSelected("Crystal") && 
            !mc.level.getEntitiesOfClass(EndCrystal.class, bounds)
            .isEmpty() || 
            this.dangers.isSelected("Explosion") && 
            this.explosionNearby(bounds) || 
            this.dangers.isSelected("Anchor") && 
            this.anchorNearby(player) || 
            this.dangers.isSelected("Spear") && 
            this.spearThreatPresent(player) || 
            this.armedPlayerNearby(player, bounds);
    }

    private void returnHead(LocalPlayer player) {
        if (!this.canReturnHead(player)) {
            if (this.pendingSlot != -1) {
                this.pendingSlot = -1;
                this.freezeTicks = 0;
            }
        } else {
            int rememberedHeadSlot = this.findRememberedHeadSlot(player);
            if (rememberedHeadSlot == -1) {
                this.pendingSlot = -1;
                this.freezeTicks = 0;
                this.clearHeadMemory();
            } else {
                if (this.performSwap(rememberedHeadSlot)) {
                    this.clearHeadMemory();
                }
            }
        }
    }

    private boolean canReturnHead(LocalPlayer player) {
        if (this.returnHead.getValue() && !this.rememberedHeadStack.isEmpty()) {
            ItemStack offhandItem = player.getOffhandItem();
            if (this.isRememberedHead(offhandItem)) {
                this.clearHeadMemory();
                return false;
            } else {
                boolean var3 = offhandItem.isEmpty() || offhandItem.is(Items.TOTEM_OF_UNDYING);
                if (!var3) {
                    return false;
                } else if (this.dangerNearby(player)) {
                    return false;
                } else {
                    float effectiveHealth = this.getEffectiveHealth(player);
                    float var5 = this.health.getValue().floatValue();
                    if (this.dangers.isSelected("Elytra") && player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                        var5 = Math.max(var5, this.elytraHealth.getValue().floatValue());
                    }
                    return !(effectiveHealth <= var5 + 1.0F) || !(effectiveHealth < player.getMaxHealth());
                }
            }
        } else {
            return false;
        }
    }

    @Subscribe(priority = 900)
    public void onTick(GameTickEvent event) {
        if (this.activePlayer != this.player() || this.activeLevel != mc.level) {
            this.resetSession();
            this.activePlayer = this.player();
            this.activeLevel = mc.level;
        }
        if (this.releasePending && !InventoryActionManager.isBusy()) {
            if (this.swapMode.is("DonutSMP") && this.settleTicks > 0 && this.player() != null) {
                this.settleTicks--;
                stopPlayerMovement(this.player());
                return;
            }
            this.releasePending = false;
            this.settleTicks = 0;
            AutomationCoordinator.INSTANCE.release(this);
        }
        LocalPlayer player = this.player();
        if (player != null && mc.level != null) {
            if (player.isDeadOrDying()) {
                this.pendingSlot = -1;
                this.freezeTicks = 0;
                this.emergencyPending = false;
                this.clearHeadMemory();
            } else {
                if (this.emergencyRetryTicks > 0) {
                    this.emergencyRetryTicks--;
                }
                boolean shouldTakeTotem = this.shouldTakeTotem(player);
                this.emergencyPending = shouldTakeTotem && !player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
                if (this.emergencyPending) {
                    int totemSlot = this.findTotemSlot(player);
                    if (totemSlot < 0) {
                        this.pendingSlot = -1;
                        this.freezeTicks = 0;
                        return;
                    }
                    if (this.emergencyRetryTicks > 0) {
                        return;
                    }
                    if (!InventoryActionManager.prepareEmergencyOffhandSwap(totemSlot)) {
                        return;
                    }
                } else if (InventoryActionManager.isBusy()) {
                    return;
                }
                if (shouldTakeTotem) {
                    if (!player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                        this.takeTotem(player);
                    } else {
                        this.pendingSlot = -1;
                        this.freezeTicks = 0;
                    }
                } else {
                    if (this.returnHead.getValue()) {
                        this.returnHead(player);
                    } else {
                        this.pendingSlot = -1;
                        this.freezeTicks = 0;
                    }
                }
            }
        }
    }

    @Subscribe(priority = -100)
    public void onInput(KeyboardMovementEvent event) {
        if (this.isEnabled()) {
            if ((this.swapMode.is("Обход") || 
                this.swapMode.is("DonutSMP")) && 
                (this.freezeTicks > 0 || 
                this.pendingSlot != -1 || 
                this.swapMode.is("DonutSMP") && 
                this.releasePending)) {
                event.clearMovement(false, false);
            }
        }
    }

    private int findTotemSlot(LocalPlayer player) {
        return InventoryClicks.findPlayerMenuSlot(player, this::isUsableTotem);
    }

    public AutoTotemModule() {
        super("AutoTotem", "Keeps a totem of undying in your offhand", ModuleCategory.COMBAT, -1);
        this.health = this.register(new NumberSetting("Health", 16.0, 1.0, 20.0, 0.5, ""));
        this.goldenApples = this.register(new BooleanSetting("Golden Apples", true));
        this.skipTalismans = this.register(new BooleanSetting("Skip Talismans", true));
        this.returnHead = this.register(new BooleanSetting("Возвращать шар", false));
        this.dangers = this.register(new MultiSelectSetting(
            "Dangers", 
            Set.of(
            "Fall", 
            "Crystal", 
            "Explosion", 
            "Obsidian", 
            "Anchor", 
            "Mace", 
            "Spear"), 
            "Fall", 
            "Crystal", 
            "Explosion", 
            "Obsidian", 
            "Anchor", 
            "Mace", 
            "Spear", 
            "Elytra"));
        this.elytraHealth = this.register(new NumberSetting(
            "Elytra Health", 
            10.0, 
            1.0, 
            20.0, 
            0.5, 
            "").visibleWhen(() -> this.dangers.isSelected("Elytra")));
        this.pendingSlot = -1;
        this.freezeTicks = 0;
        this.headReturnSlot = -1;
        this.rememberedHeadStack = ItemStack.EMPTY;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.resetSession();
    }

    private boolean shouldTakeTotem(LocalPlayer player) {
        return this.getEffectiveHealth(player) <= this.health.getValue() || this.elytraTotemNeeded(player) || this.dangerNearby(player);
    }

    @Override
    public void onDisable() {
        this.resetSession();
    }

    private void clearHeadMemory() {
        this.headReturnSlot = -1;
        this.rememberedHeadStack = ItemStack.EMPTY;
    }

    private int findRememberedHeadSlot(LocalPlayer player) {
        if (this.isRememberedHeadSlot(player, this.headReturnSlot)) {
            return this.headReturnSlot;
        } else {
            if (this.headReturnSlot >= 9 && this.headReturnSlot <= 44) {
                ItemStack item = player.inventoryMenu.getSlot(this.headReturnSlot).getItem();
                if (item != null && !item.isEmpty() && ItemStack.isSameItem(item, this.rememberedHeadStack)) {
                    return this.headReturnSlot;
                }
            }
            for (int index = 9; index <= 44; index++) {
                ItemStack item2 = player.inventoryMenu.getSlot(index).getItem();
                if (item2 != null && 
                    !item2.isEmpty() && 
                    !this.rememberedHeadStack.isEmpty() && 
                    ItemStack.isSameItemSameComponents(item2, this.rememberedHeadStack)) {
                    return index;
                }
            }
            for (int index2 = 9; index2 <= 44; index2++) {
                ItemStack item3 = player.inventoryMenu.getSlot(index2).getItem();
                if (this.isRememberedHead(item3)) {
                    return index2;
                }
            }
            return -1;
        }
    }

    private boolean lethalFall(LocalPlayer player) {
        if (!player.onGround() && 
            !player.isInWater() && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.hasEffect(MobEffects.SLOW_FALLING) && 
            !(player.getDeltaMovement().y >= 0.0)) {
            Vec3 vector = player.position();
            BlockHitResult blockHitResult = mc.level.clip(new ClipContext(
                vector, 
                vector.add(0.0, -128.0, 0.0), 
                Block.COLLIDER, 
                Fluid.ANY, 
                player));
            if (blockHitResult.getType() != Type.MISS && !mc.level.getFluidState(blockHitResult.getBlockPos()).isEmpty()) {
                return false;
            } else {
                double var4 = blockHitResult.getType() == Type.MISS ? vector.y - 128.0 : blockHitResult.getLocation().y;
                double var6 = player.fallDistance + (vector.y - var4) - 3.0;
                return var6 >= this.getEffectiveHealth(player);
            }
        } else {
            return false;
        }
    }

    private boolean isRememberedHead(ItemStack stack) {
        if (stack == null || stack.isEmpty() || this.rememberedHeadStack.isEmpty()) {
            return false;
        } else {
            return !ItemStack.isSameItem(stack, this.rememberedHeadStack) ? false : ItemStack.isSameItemSameComponents(stack, this.rememberedHeadStack) || 
                stack.is(Items.PLAYER_HEAD);
        }
    }
}
