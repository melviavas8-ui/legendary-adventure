package klodovka.klaifmvp.autobuy;

import klodovka.klaifmvp.animation.ExponentialAnimation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PurchaseHistoryEntry {

    public String itemId;

    public boolean success = true;

    public transient ExponentialAnimation rowAnimation;

    public transient String cachedTrimmedLabel;

    public transient String cachedTrimmedDetails;

    public String seller;

    public long pricePerUnit;

    public String failReason;

    public String iconData;

    public long totalPrice;

    public long time;

    public transient ItemStack cachedStack;

    public transient float cachedPriceW;

    public int count;

    public String label;

    public transient String cachedPriceText;

    public PurchaseHistoryEntry() {
    }

    public PurchaseHistoryEntry(long time, String itemId, String label, String seller, long pricePerUnit, long totalPrice, int count) {
        this.time = time;
        this.itemId = itemId;
        this.label = label;
        this.seller = seller;
        this.pricePerUnit = pricePerUnit;
        this.totalPrice = totalPrice;
        this.count = count;
    }

    public ItemStack getStack() {
        if (this.cachedStack != null && !this.cachedStack.isEmpty()) {
            return this.cachedStack;
        } else {
            try {
                Item item = Items.PAPER;
                if (this.itemId != null && !this.itemId.isBlank()) {
                    Item item2 = BuiltInRegistries.ITEM.getValue(Identifier.parse(this.itemId));
                    if (item2 != null && item2 != Items.AIR) {
                        item = item2;
                    }
                }
                AuctionItemRule auctionItemRule = null;
                if (AutoBuyConfig.cfg() != null && AutoBuyConfig.cfg().entries != null) {
                    for (AuctionItemRule auctionItemRule2 : AutoBuyConfig.cfg().entries) {
                        if (auctionItemRule2.itemId != null && auctionItemRule2.itemId.equals(this.itemId)) {
                            if (this.label != null && auctionItemRule2.label().equalsIgnoreCase(this.label)) {
                                auctionItemRule = auctionItemRule2;
                                break;
                            }
                            if (auctionItemRule == null) {
                                auctionItemRule = auctionItemRule2;
                            }
                        }
                    }
                }
                this.cachedStack = AuctionItemIcons.build(auctionItemRule, item);
            } catch (Throwable failure) {
                this.cachedStack = new ItemStack(Items.PAPER);
            }
            return this.cachedStack;
        }
    }
}
