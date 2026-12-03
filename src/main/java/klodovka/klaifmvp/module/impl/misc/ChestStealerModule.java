package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class ChestStealerModule extends Module {

    public final NumberSetting delay = this.register(new NumberSetting("Delay", 80.0, 0.0, 1000.0, 10.0, "ms"));

    private long lastMoveAt;

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (!AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY) && InventoryClicks.isContainerScreenOpen()) {
            AbstractContainerMenu openMenu = InventoryClicks.getOpenMenu();
            if (openMenu != null && openMenu != event.getClient().player.inventoryMenu) {
                long lastMoveAt = System.currentTimeMillis();
                if (lastMoveAt - this.lastMoveAt >= this.delay.getValue().longValue()) {
                    if (ContainerInventory.quickMoveFirst(openMenu, stack -> !stack.isEmpty())) {
                        this.lastMoveAt = lastMoveAt;
                    }
                }
            }
        }
    }

    public ChestStealerModule() {
        super("ChestStealer", "Automatically takes items from containers", ModuleCategory.MISC, -1);
    }
}
