package klodovka.klaifmvp.autobuy;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

public class AuctionListing {

    public final int slot;

    public final boolean barrier;

    public final String name;

    public final String seller;

    public final long unitPrice;

    public final int durability;

    public Set<String> potionEffects = Collections.emptySet();

    public final Set<String> customEnch;

    public final long totalPrice;

    public ItemStack stack;

    public final Map<String, String> pbv;

    public final String lore;

    public final int count;

    public boolean hasMending;

    public final String itemId;

    public final Map<String, String> customData;

    public final boolean hasMarkers;

    public boolean damageable = false;

    public AuctionListing(
        int slot, 
        String itemId, 
        String name, 
        String var4, 
        String var5, 
        int count, 
        long unitPrice, 
        long totalPrice, 
        int durability, 
        boolean barrier, 
        boolean hasMarkers, 
        Map<String, String> map, 
        Set<String> set, 
        Map<String, String> map2) {
        this.hasMending = false;
        this.stack = ItemStack.EMPTY;
        this.slot = slot;
        this.itemId = itemId;
        this.name = name;
        this.lore = var4 == null ? "" : var4;
        this.seller = var5 == null ? "" : var5;
        this.count = count;
        this.unitPrice = unitPrice;
        this.totalPrice = totalPrice;
        this.durability = durability;
        this.barrier = barrier;
        this.hasMarkers = hasMarkers;
        this.pbv = map == null ? Collections.emptyMap() : map;
        this.customEnch = set == null ? Collections.emptySet() : set;
        this.customData = map2 == null ? Collections.emptyMap() : map2;
    }

    public AuctionListing withSlotAndPrice(int slot, long unitPrice) {
        AuctionListing auctionListing = new AuctionListing(
            slot, 
            this.itemId, 
            this.name, 
            this.lore, 
            this.seller, 
            this.count, 
            unitPrice, 
            this.totalPrice > 0L ? this.totalPrice : unitPrice * Math.max(1, this.count), 
            this.durability, 
            this.barrier, 
            this.hasMarkers, 
            this.pbv, 
            this.customEnch, 
            this.customData);
        auctionListing.potionEffects = this.potionEffects;
        auctionListing.damageable = this.damageable;
        auctionListing.hasMending = this.hasMending;
        auctionListing.stack = this.stack;
        return auctionListing;
    }

    public static AuctionListing barrier(int slot) {
        return new AuctionListing(
            slot, 
            "minecraft:barrier", 
            null, 
            "", 
            "", 
            0, 
            0L, 
            0L, 
            100, 
            true, 
            false, 
            new HashMap<>(), 
            new HashSet<>(), 
            new HashMap<>());
    }
}
