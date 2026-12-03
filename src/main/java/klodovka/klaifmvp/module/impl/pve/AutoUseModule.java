package klodovka.klaifmvp.module.impl.pve;

import java.util.Comparator;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.food.FoodProfiles;
import klodovka.klaifmvp.automation.food.FoodProfiles.Profile;
import klodovka.klaifmvp.automation.food.FoodSelection;
import klodovka.klaifmvp.automation.food.FoodSelection.Candidate;
import klodovka.klaifmvp.automation.food.FoodSelection.Kind;
import klodovka.klaifmvp.automation.food.FoodSelection.Location;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.ItemUseTransaction;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.server.item.DonorItemCatalog.FunTime;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;

public final class AutoUseModule extends AutomationModule {

    private final ItemUseTransaction useController;

    public final BooleanSetting ignoreGoldenApples;

    private long invisibilityRetryAt;

    public static final String AUTO_EAT = "Auto Eat";

    private Action activeAction;

    private boolean rotationApplied;

    public static final String AUTO_INVISIBILITY = "Auto Invisibility";

    private static final long INVISIBILITY_RETRY_NANOS = 4000000000L;

    public final BooleanSetting ignoreEnchantedGoldenApples;

    public final MultiSelectSetting features = this.register(new MultiSelectSetting("Features", Set.of("Auto Eat"), "Auto Eat", "Auto Invisibility"));

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (this.useController.isActive()) {
            if (isWorldUsable(client, player) && !this.combatActive()) {
                this.keepThrowableRotation(player);
                if (!this.useController.tick(client, player)) {
                    if (this.activeAction == Action.INVISIBILITY) {
                        this.invisibilityRetryAt = System.nanoTime() + 4000000000L;
                    }
                    this.finishTransaction();
                }
            } else {
                this.cancelActive(client, player);
            }
        } else if (isWorldUsable(client, player) && 
            !this.combatActive() && 
            client.gui.screen() == null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !player.isUsingItem() && 
            !client.options.keyUse.isDown() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !InventoryActionManager.isBusy()) {
            if (!this.features.isSelected("Auto Eat") || !player.getFoodData().needsFood() || !this.tryAutoEat(client, player)) {
                if (this.features.isSelected("Auto Invisibility")) {
                    this.tryAutoInvisibility(client, player);
                }
            }
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
    }

    private boolean combatActive() {
        AuraModule markerFeature = AuraModule.getMarkerFeature();
        return markerFeature != null && 
            markerFeature.getCurrentTarget() != null ? true : AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.COMBAT) || 
            AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.ROTATION);
    }

    private static boolean hasNoHarmfulFoodEffect(ItemStack stack) {
        Consumable consumable = stack.get(DataComponents.CONSUMABLE);
        if (consumable == null) {
            return true;
        } else {
            for (ConsumeEffect consumeEffect : consumable.onConsumeEffects()) {
                if (consumeEffect instanceof ApplyStatusEffectsConsumeEffect applyStatusEffectsConsumeEffect) {
                    for (MobEffectInstance mobEffectInstance : applyStatusEffectsConsumeEffect.effects()) {
                        if (!mobEffectInstance.getEffect().value().isBeneficial()) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }
    }

    private boolean tryAutoInvisibility(Minecraft client, LocalPlayer player) {
        long var3 = System.nanoTime();
        if (var3 >= this.invisibilityRetryAt && 
            player.onGround() && 
            player.tickCount > 100 && 
            !player.hasEffect(MobEffects.INVISIBILITY) && 
            !player.hasEffect(MobEffects.GLOWING)) {
            var optional = FoodProfiles.collect(player, AutoUseModule::invisibilityProfile)
                .stream()
                .filter(candidate -> !player.getCooldowns()
                .isOnCooldown(candidate.value()))
                .min(Comparator.<Candidate<ItemStack>>comparingInt(candidate2 -> locationRank(candidate2.location()))
                .thenComparingInt(Candidate::containerSlot));
            if (optional.isEmpty()) {
                return false;
            } else {
                boolean var6 = this.startUse(client, player, (Candidate<ItemStack>) optional.get(), Action.INVISIBILITY);
                if (var6) {
                    this.invisibilityRetryAt = var3 + 4000000000L;
                }
                return var6;
            }
        } else {
            return false;
        }
    }

    private static boolean isWorldUsable(Minecraft client, LocalPlayer player) {
        return player != null && client.level != null && client.gameMode != null && player.isAlive() && !player.isSpectator();
    }

    private static boolean isThrowablePotion(ItemStack stack) {
        return stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
    }

    private static Profile invisibilityProfile(ItemStack stack) {
        if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION)) {
            return null;
        } else {
            boolean var1 = FunTime.ENHANCED_INVISIBILITY_POTION.matches(stack);
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            int var3 = 0;
            boolean var4 = false;
            if (potionContents != null) {
                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    var3++;
                    var4 |= mobEffectInstance.is(MobEffects.INVISIBILITY);
                }
            }
            return var1 || var4 && var3 == 1 ? new Profile(Kind.INVISIBILITY_POTION, 0, 0.0F, true) : null;
        }
    }

    private static Profile foodProfile(ItemStack stack) {
        FoodProperties foodProperties = stack.get(DataComponents.FOOD);
        if (foodProperties != null && !stack.is(Items.DRIED_KELP)) {
            Kind kind;
            if (stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                kind = Kind.ENCHANTED_GOLDEN_APPLE;
            } else if (stack.is(Items.GOLDEN_APPLE)) {
                kind = Kind.GOLDEN_APPLE;
            } else {
                kind = Kind.FOOD;
            }
            return new Profile(kind, foodProperties.nutrition(), foodProperties.saturation(), hasNoHarmfulFoodEffect(stack));
        } else {
            return null;
        }
    }

    private void finishTransaction() {
        if (this.rotationApplied) {
            if (this.owns(AutomationResource.ROTATION) || !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.ROTATION)) {
                RotationManager.clear();
            }
            this.rotationApplied = false;
        }
        this.activeAction = null;
        AutomationCoordinator.INSTANCE.release(this);
    }

    private static int locationRank(Location location) {
        return switch(location) {
            case OFF_HAND ->
                0;
            case MAIN_HAND ->
                1;
            case HOTBAR ->
                2;
            case INVENTORY ->
                3;
        };
    }

    public boolean isEating() {
        return this.activeAction == Action.EATING && this.useController.isActive();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
        this.invisibilityRetryAt = 0L;
    }

    private boolean startUse(Minecraft client, LocalPlayer player, Candidate<ItemStack> candidate, Action activeAction) {
        boolean var5 = activeAction == Action.INVISIBILITY && isThrowablePotion((ItemStack) candidate.value());
        boolean var6 = var5 && PveManagerModule.INSTANCE.rotate.getValue();
        if (var6 && RotationManager.isActive()) {
            return false;
        } else {
            boolean var7 = candidate.location() != Location.OFF_HAND;
            boolean var8;
            if (var6 && var7) {
                var8 = this.claim(AutomationResource.INVENTORY, AutomationResource.ROTATION, AutomationResource.MOVEMENT, AutomationResource.SCREEN);
            } else if (var6) {
                var8 = this.claim(AutomationResource.INVENTORY, AutomationResource.ROTATION);
            } else if (var7) {
                var8 = this.claim(AutomationResource.INVENTORY, AutomationResource.MOVEMENT, AutomationResource.SCREEN);
            } else {
                var8 = this.claim(AutomationResource.INVENTORY);
            }
            if (!var8) {
                return false;
            } else {
                if (var6) {
                    RotationManager.setRotation(player.getYRot(), 90.0F);
                    this.rotationApplied = true;
                }
                boolean waitForCompletion = activeAction == Action.EATING || ((ItemStack) candidate.value()).is(Items.POTION);
                int var10 = var5 && candidate.location() == Location.OFF_HAND ? 1 : 0;
                if (!this.useController.start(client, player, candidate, waitForCompletion, var10)) {
                    this.finishTransaction();
                    return false;
                } else {
                    this.activeAction = activeAction;
                    return true;
                }
            }
        }
    }

    private void cancelActive(Minecraft client, LocalPlayer player) {
        this.useController.cancel(client, player);
        this.finishTransaction();
    }

    private void keepThrowableRotation(LocalPlayer player) {
        if (this.rotationApplied && player != null) {
            RotationManager.setRotation(player.getYRot(), 90.0F);
        }
    }

    private boolean tryAutoEat(Minecraft client, LocalPlayer player) {
        var candidates = FoodProfiles.collect(player, AutoUseModule::foodProfile)
            .stream()
            .filter(candidate -> !player.getCooldowns()
            .isOnCooldown(candidate.value()))
            .toList();
        var optional = FoodSelection.selectFood(candidates, this.ignoreGoldenApples.getValue(), this.ignoreEnchantedGoldenApples.getValue());
        return optional.isPresent() && this.startUse(client, player, (Candidate<ItemStack>) optional.get(), Action.EATING);
    }

    public AutoUseModule() {
        super("AutoUse", "Automatically eats food and maintains invisibility", -1, AutomationPriority.BACKGROUND);
        this.ignoreGoldenApples = this.register(new BooleanSetting("Ignore Golden Apples", false).visibleWhen(() -> this.features.isSelected("Auto Eat")));
        this.ignoreEnchantedGoldenApples = this.register(new BooleanSetting("Ignore Enchanted Golden Apples", false).visibleWhen(() -> this.features.isSelected("Auto Eat")));
        this.useController = new ItemUseTransaction();
    }

    @Override
    protected void onPveDisable() {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
        this.invisibilityRetryAt = 0L;
    }

    static enum Action {

        EATING, INVISIBILITY
    }
}
