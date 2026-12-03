package klodovka.klaifmvp.autobuy;

import java.util.Locale;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public class AuctionListingCollector {

    private static final String LISTINGS_KEYWORD = "товары на продаже";

    private static final Minecraft mc = Minecraft.getInstance();

    private static final int COLLECT_DELAY = 10;

    private int collected;

    private static final String LISTINGS_TITLE = "продаж";

    private State state = State.IDLE;

    private volatile boolean requested;

    private int timeout;

    private int emptyScans;

    private int delay = 0;

    private static final int MAX_COLLECTED = 300;

    private void message(String var1) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(var1));
        }
    }

    public void start() {
        this.requested = true;
    }

    private int findOwnLot(ChestMenu chestMenu) {
        int rowCount = chestMenu.getRowCount();
        int var3 = (rowCount - 1) * 9;
        for (int index = 0; index < var3; index++) {
            ItemStack item = chestMenu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                AuctionListing forMatch = AuctionListingParser.parseForMatch(item);
                if (forMatch != null) {
                    for (AuctionItemRule auctionItemRule : AutoBuyConfig.cfg().entries) {
                        if (SpecialAuctionItems.matches(auctionItemRule, forMatch)) {
                            return index;
                        }
                    }
                }
            }
        }
        return -1;
    }

    private void finish() {
        this.state = State.FINISH;
        this.delay = 4;
    }

    private boolean inListings() {
        if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
            String var3 = abstractContainerScreen.getTitle().getString().toLowerCase(Locale.ROOT);
            return var3.contains("продаж");
        } else {
            return false;
        }
    }

    public boolean isActive() {
        return this.state != State.IDLE;
    }

    private boolean inAuction() {
        return mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen);
    }

    public synchronized void stop() {
        this.state = State.IDLE;
        this.requested = false;
    }

    private int findListingsSlot(ChestMenu chestMenu) {
        int var2 = chestMenu.getRowCount() * 9;
        for (int index = 0; index < var2; index++) {
            ItemStack item = chestMenu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                String var5 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                if (var5.equals("minecraft:ender_chest") && this.contains(item, "товары на продаже")) {
                    return index;
                }
            }
        }
        for (int index2 = 0; index2 < var2; index2++) {
            ItemStack item2 = chestMenu.getSlot(index2).getItem();
            if (!item2.isEmpty() && this.contains(item2, "товары на продаже")) {
                return index2;
            }
        }
        return -1;
    }

    private boolean contains(ItemStack stack, String var2) {
        String var3 = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (var3.contains(var2)) {
            return true;
        } else {
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    if (text.getString().toLowerCase(Locale.ROOT).contains(var2)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    public String statusLine() {
        return this.state == State.IDLE ? "Релист: ожидание" : "Релист: снято " + this.collected;
    }

    public AuctionListingCollector() {
        this.timeout = 0;
        this.collected = 0;
        this.emptyScans = 0;
        this.requested = false;
    }

    private void click(int var1, int var2, int var3) {
        if (mc.gameMode != null && mc.player != null) {
            InventoryClickCoordinator.click(mc.gameMode, var1, var2, var3, ContainerInput.PICKUP, mc.player);
        }
    }

    public synchronized void tick() {
        if (mc.player == null || mc.gameMode == null) {
            this.state = State.IDLE;
        } else if (this.delay > 0) {
            this.delay--;
        } else {
            switch(this.state) {
                case WAIT_LISTINGS:
                    if (!this.requested) {
                        return;
                    }
                    this.requested = false;
                    this.collected = 0;
                    this.emptyScans = 0;
                    this.state = this.inAuction() ? State.OPEN_LISTINGS : State.OPEN_AUCTION;
                    break;
                case WAIT_AUCTION:
                    if (mc.gui.screen() != null) {
                        mc.player.closeContainer();
                        this.delay = 6;
                    } else {
                        mc.player.connection.sendCommand("ah");
                        this.state = State.WAIT_AUCTION;
                        this.timeout = 60;
                    }
                    break;
                case FINISH:
                    if (this.inAuction()) {
                        this.state = State.OPEN_LISTINGS;
                        this.delay = 4;
                    } else if (--this.timeout <= 0) {
                        this.finish();
                    }
                    break;
                case OPEN_LISTINGS:
                    if (!this.inAuction()) {
                        this.finish();
                        return;
                    }
                    if (!(mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) || 
                        !(abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu)) {
                        this.finish();
                        return;
                    }
                    int listingsSlot = this.findListingsSlot(chestMenu);
                    if (listingsSlot < 0) {
                        this.message("§e[Релист] Эндер-сундук «Товары на продаже» не найден");
                        this.finish();
                        return;
                    }
                    this.click(chestMenu.containerId, listingsSlot, 0);
                    this.state = State.WAIT_LISTINGS;
                    this.timeout = 60;
                    break;
                case IDLE:
                    if (this.inListings()) {
                        this.state = State.COLLECT;
                        this.delay = 6;
                        this.emptyScans = 0;
                    } else if (--this.timeout <= 0) {
                        this.finish();
                    }
                    break;
                case OPEN_AUCTION:
                    if (!this.inListings()) {
                        this.finish();
                        return;
                    }
                    if (!(mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen2) || 
                        !(abstractContainerScreen2.getMenu() instanceof ChestMenu chestMenu2)) {
                        this.finish();
                        return;
                    }
                    int ownLot = this.findOwnLot(chestMenu2);
                    if (ownLot < 0) {
                        if (++this.emptyScans >= 3) {
                            this.finish();
                        } else {
                            this.delay = 4;
                        }
                    } else {
                        this.emptyScans = 0;
                        this.click(chestMenu2.containerId, ownLot, 1);
                        this.collected++;
                        this.delay = 10;
                        if (this.collected >= 300) {
                            this.finish();
                        }
                    }
                    break;
                case COLLECT:
                    if (mc.gui.screen() != null) {
                        mc.player.closeContainer();
                        this.delay = 6;
                    } else {
                        if (this.collected > 0) {
                            this.message("§a[Релист] Снято лотов: §f" + this.collected + "§a — перевыставляю");
                            AutoBuyController.INSTANCE.seller.triggerRelist();
                        } else {
                            this.message("§7[Релист] Своих лотов из списка нет");
                        }
                        this.state = State.IDLE;
                    }
                    break;
                default:
                    this.state = State.IDLE;
            }
        }
    }

    static enum State {

        IDLE,
        OPEN_AUCTION,
        WAIT_AUCTION,
        OPEN_LISTINGS,
        WAIT_LISTINGS,
        COLLECT,
        FINISH
    }
}
