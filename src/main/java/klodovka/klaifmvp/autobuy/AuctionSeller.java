package klodovka.klaifmvp.autobuy;

import java.util.HashSet;
import java.util.Set;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public class AuctionSeller {

    private static final Minecraft mc = Minecraft.getInstance();

    private int timeout;

    private boolean relistMode;

    private String currentItemId;

    private volatile boolean waitingForSale;

    private final Set<String> skipped;

    private volatile boolean requestedRelist;

    private int currentCount;

    private volatile boolean requested;

    private int fullWait;

    private State state = State.IDLE;

    private AuctionItemRule currentEntry;

    private volatile boolean auctionFull;

    private int delay = 0;

    private volatile boolean commandCooldown;

    private static final int FULL_AUCTION_WAIT = 600;

    private volatile boolean listed;

    private int reopenAttempts;

    public synchronized void tick() {
        if (mc.player != null) {
            if (this.delay > 0) {
                this.delay--;
            } else {
                switch(this.state) {
                    case CLOSE:
                        if (this.waitingForSale) {
                            if (--this.fullWait > 0) {
                                return;
                            }
                            this.waitingForSale = false;
                            this.requested = true;
                            this.requestedRelist = this.relistMode;
                        }
                        if (!this.requested) {
                            return;
                        }
                        this.requested = false;
                        this.relistMode = this.requestedRelist;
                        this.requestedRelist = false;
                        this.skipped.clear();
                        this.state = State.CLOSE;
                        break;
                    case SELL_AUTO:
                        if (mc.gui.screen() != null) {
                            mc.player.closeContainer();
                            this.delay = 6;
                        } else {
                            this.state = State.SWEEP;
                        }
                        break;
                    case IDLE:
                        int sellableSlot = this.findSellableSlot();
                        if (sellableSlot < 0) {
                            this.reopenAttempts = 0;
                            this.state = State.REOPEN;
                        } else {
                            ItemStack item = mc.player.getInventory().getItem(sellableSlot);
                            this.currentItemId = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                            this.currentEntry = this.matchEntry(item);
                            this.currentCount = Math.max(1, item.getCount());
                            this.holdSlot(sellableSlot);
                            this.state = State.SELL_AUTO;
                            this.delay = 8;
                        }
                        break;
                    case WAIT_REOPEN:
                        this.listed = false;
                        this.auctionFull = false;
                        mc.player.connection.sendCommand(this.sellCommand());
                        this.state = State.WAIT;
                        this.timeout = 100;
                        break;
                    case REOPEN:
                        if (this.auctionFull) {
                            this.auctionFull = false;
                            this.waitingForSale = true;
                            this.fullWait = 600;
                            this.reopenAttempts = 0;
                            this.state = State.REOPEN;
                        } else if (this.listed) {
                            this.listed = false;
                            this.state = State.SWEEP;
                            this.delay = 6;
                        } else {
                            this.timeout--;
                            if (this.timeout <= 0) {
                                if (this.currentItemId != null) {
                                    this.skipped.add(this.currentItemId);
                                }
                                this.state = State.SWEEP;
                                this.delay = 4;
                            }
                        }
                        break;
                    case SWEEP:
                        this.commandCooldown = false;
                        mc.player.connection.sendCommand("ah");
                        this.reopenAttempts++;
                        this.state = State.WAIT_REOPEN;
                        this.timeout = 40;
                        break;
                    case WAIT:
                        if (this.inAuction()) {
                            this.reopenAttempts = 0;
                            this.state = State.IDLE;
                            this.delay = 10;
                        } else if (this.commandCooldown) {
                            this.commandCooldown = false;
                            this.state = State.REOPEN;
                            this.delay = 25;
                        } else {
                            this.timeout--;
                            if (this.timeout <= 0) {
                                if (this.reopenAttempts < 6) {
                                    this.state = State.REOPEN;
                                    this.delay = 10;
                                } else {
                                    this.reopenAttempts = 0;
                                    this.state = State.IDLE;
                                }
                            }
                        }
                        break;
                    default:
                        this.state = State.IDLE;
                }
            }
        }
    }

    private void selectHotbar(int var1) {
        mc.player.getInventory().setSelectedSlot(var1);
        mc.player.connection.send(new ServerboundSetCarriedItemPacket(var1));
    }

    private boolean isSellable(ItemStack stack) {
        return this.matchEntry(stack) != null;
    }

    private void holdSlot(int var1) {
        if (var1 < 9) {
            this.selectHotbar(var1);
        } else {
            int selectedSlot = mc.player.getInventory().getSelectedSlot();
            if (mc.gameMode != null) {
                InventoryClickCoordinator.click(mc.gameMode, 0, var1, selectedSlot, ContainerInput.SWAP, mc.player);
            }
            this.selectHotbar(selectedSlot);
        }
    }

    public void trigger() {
        this.requested = true;
        this.requestedRelist = false;
    }

    private String sellCommand() {
        long var1 = this.currentEntry != null ? this.currentEntry.marketPrice : 0L;
        if (var1 <= 0L) {
            return "ah sell auto";
        } else {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            int var4 = this.relistMode ? autoBuyConfig.relistDiscountPercent : autoBuyConfig.sellDiscountPercent;
            var4 = Math.max(0, Math.min(99, var4));
            long var5 = var1 * Math.max(1, this.currentCount) * (100L - var4) / 100L;
            if (var5 < 1L) {
                var5 = 1L;
            }
            return "ah sell " + var5;
        }
    }

    public void onListed() {
        if (this.state == State.WAIT) {
            this.listed = true;
        }
    }

    public void stop() {
        this.state = State.IDLE;
        this.delay = 0;
        this.timeout = 0;
        this.reopenAttempts = 0;
        this.fullWait = 0;
        this.currentItemId = null;
        this.currentEntry = null;
        this.currentCount = 1;
        this.relistMode = false;
        this.skipped.clear();
        this.requested = false;
        this.requestedRelist = false;
        this.waitingForSale = false;
        this.listed = false;
        this.auctionFull = false;
        this.commandCooldown = false;
    }

    public void onSold() {
        if (this.waitingForSale) {
            this.waitingForSale = false;
            this.requested = true;
        }
    }

    public void triggerRelist() {
        this.requested = true;
        this.requestedRelist = true;
    }

    public AuctionSeller() {
        this.timeout = 0;
        this.reopenAttempts = 0;
        this.fullWait = 0;
        this.currentItemId = null;
        this.currentEntry = null;
        this.currentCount = 1;
        this.relistMode = false;
        this.skipped = new HashSet<>();
        this.requested = false;
        this.requestedRelist = false;
        this.waitingForSale = false;
        this.listed = false;
        this.auctionFull = false;
        this.commandCooldown = false;
    }

    private AuctionItemRule matchEntry(ItemStack stack) {
        AuctionListing forMatch = AuctionListingParser.parseForMatch(stack);
        if (forMatch == null) {
            return null;
        } else {
            for (AuctionItemRule auctionItemRule : AutoBuyConfig.cfg().entries) {
                if (SpecialAuctionItems.matches(auctionItemRule, forMatch)) {
                    return auctionItemRule;
                }
            }
            return null;
        }
    }

    public void onCommandCooldown() {
        if (this.state == State.REOPEN || this.state == State.WAIT_REOPEN) {
            this.commandCooldown = true;
        }
    }

    public boolean isActive() {
        return this.state != State.IDLE;
    }

    public void onAuctionFull() {
        if (this.state == State.SELL_AUTO || this.state == State.WAIT) {
            this.auctionFull = true;
        }
    }

    private int findSellableSlot() {
        if (mc.player == null) {
            return -1;
        } else {
            Inventory inventory = mc.player.getInventory();
            for (int index = 0; index < 36; index++) {
                ItemStack item = inventory.getItem(index);
                if (!item.isEmpty()) {
                    String var4 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                    if (!this.skipped.contains(var4) && this.isSellable(item)) {
                        return index;
                    }
                }
            }
            return -1;
        }
    }

    private boolean inAuction() {
        return mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen);
    }

    static enum State {

        IDLE,
        CLOSE,
        SWEEP,
        SELL_AUTO,
        WAIT,
        REOPEN,
        WAIT_REOPEN
    }
}
