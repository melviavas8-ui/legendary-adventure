package klodovka.klaifmvp.module.impl.combat;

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
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoGappleModule extends AutomationModule {

    public final BooleanSetting goldenApples;

    private int retryAfterTick;

    public final NumberSetting health = this.register(new NumberSetting("Health", 15.0, 4.0, 20.0, 0.05, " HP"));

    private final ItemUseTransaction useController;

    private static final int RETRY_GUARD_TICKS = 10;

    public final BooleanSetting enchantedGoldenApples;

    @Override
    protected void onPveDisable() {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
        this.retryAfterTick = 0;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (this.useController.isActive()) {
            if (!isWorldUsable(client, player)) {
                this.cancelActive(client, player);
            } else if (!this.useController.tick(client, player)) {
                this.finishTransaction();
                this.retryAfterTick = player.tickCount + 10;
            }
        } else if (isWorldUsable(client, player) && 
            player.tickCount >= this.retryAfterTick && 
            client.gui.screen() == null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !player.isUsingItem() && 
            !client.options.keyUse.isDown() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !InventoryActionManager.isBusy() && 
            !(effectiveHealth(player) > this.health.getValue())) {
            var candidates = FoodProfiles.collect(player, AutoGappleModule::appleProfile)
                .stream()
                .filter(candidate -> !player.getCooldowns()
                .isOnCooldown(candidate.value()))
                .toList();
            var optional = FoodSelection.selectApple(candidates, this.goldenApples.getValue(), this.enchantedGoldenApples.getValue());
            optional.ifPresent(candidate2 -> this.startUse(client, player, (Candidate<ItemStack>) candidate2));
        }
    }

    private void finishTransaction() {
        AutomationCoordinator.INSTANCE.release(this);
    }

    private void startUse(Minecraft client, LocalPlayer player, Candidate<ItemStack> candidate) {
        boolean var4 = candidate.location() == Location.OFF_HAND ? this.claim(AutomationResource.INVENTORY) : this.claim(AutomationResource.INVENTORY, AutomationResource.MOVEMENT, AutomationResource.SCREEN);
        if (var4) {
            if (!this.useController.start(client, player, candidate, true, 0)) {
                this.finishTransaction();
            }
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
    }

    private void cancelActive(Minecraft client, LocalPlayer player) {
        this.useController.cancel(client, player);
        this.finishTransaction();
    }

    private static Profile appleProfile(ItemStack stack) {
        if (stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return new Profile(Kind.ENCHANTED_GOLDEN_APPLE, 0, 0.0F, true);
        } else {
            return stack.is(Items.GOLDEN_APPLE) ? new Profile(Kind.GOLDEN_APPLE, 0, 0.0F, true) : null;
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancelActive(Minecraft.getInstance(), Minecraft.getInstance().player);
        this.retryAfterTick = 0;
    }

    public AutoGappleModule() {
        super("AutoGapple", "Eats the strongest allowed golden apple at low health", ModuleCategory.COMBAT, -1, AutomationPriority.EMERGENCY);
        this.goldenApples = this.register(new BooleanSetting("Golden Apples", true));
        this.enchantedGoldenApples = this.register(new BooleanSetting("Enchanted Golden Apples", true));
        this.useController = new ItemUseTransaction();
    }

    private static double effectiveHealth(LocalPlayer player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    private static boolean isWorldUsable(Minecraft client, LocalPlayer player) {
        return player != null && client.level != null && client.gameMode != null && player.isAlive() && !player.isSpectator();
    }
}
