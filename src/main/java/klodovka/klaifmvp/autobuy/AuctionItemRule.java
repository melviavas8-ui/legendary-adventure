package klodovka.klaifmvp.autobuy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.animation.ExponentialAnimation;
import klodovka.klaifmvp.server.item.DonorItemCatalog.DonItem;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Server;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AuctionItemRule {

    public String potionEffect;

    public String iconData;

    public boolean enabled = true;

    public List<AuctionItemMarker> markers = new ArrayList<>();

    public int minDurabilityPercent;

    public transient String cachedLabel;

    public transient ItemStack cachedStack;

    public String searchQuery;

    public String itemId;

    public String displayName;

    public String server;

    public transient String cachedTrimmedLabel;

    public boolean requireCustom;

    public String loreKeyword;

    public transient DonItem donItem;

    public boolean isArmor;

    public long maxUnitPrice;

    public long minUnitPrice;

    public transient ExponentialAnimation toggleAnimation;

    public long marketPrice;

    public boolean matchAnySword;

    public AuctionItemRule(String itemId, long maxUnitPrice) {
        this.itemId = itemId;
        this.maxUnitPrice = maxUnitPrice;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public List<AuctionItemMarker> resolveMarkers() {
        if (this.markers != null && !this.markers.isEmpty()) {
            return this.markers;
        } else {
            String var1 = this.displayName == null ? "" : this.displayName.trim().toLowerCase(Locale.ROOT);
            String var2 = this.searchQuery == null ? "" : this.searchQuery.trim().toLowerCase(Locale.ROOT);
            for (AuctionItemRule auctionItemRule : AuctionItemCatalog.LIST) {
                if (auctionItemRule.markers != null && !auctionItemRule.markers.isEmpty()) {
                    String var5 = auctionItemRule.displayName == null ? "" : auctionItemRule.displayName.toLowerCase(Locale.ROOT);
                    String var6 = auctionItemRule.searchQuery == null ? "" : auctionItemRule.searchQuery.toLowerCase(Locale.ROOT);
                    boolean var7 = (auctionItemRule.matchAnySword || 
                        auctionItemRule.itemId != null && 
                        auctionItemRule.itemId.equals(this.itemId)) && 
                        (!auctionItemRule.matchAnySword || 
                        this.itemId != null && 
                        this.itemId.endsWith("_sword"));
                    if (var7) {
                        if (!var1.isEmpty() && var1.equals(var5)) {
                            return auctionItemRule.markers;
                        }
                        if (!var2.isEmpty() && var2.equals(var6)) {
                            return auctionItemRule.markers;
                        }
                    }
                }
            }
            return (List<AuctionItemMarker>) (this.markers != null ? this.markers : new ArrayList<>());
        }
    }

    public boolean matchesServer(String var1) {
        String server = this.getServer();
        if ("All".equalsIgnoreCase(server)) {
            return true;
        } else if (var1 != null && !var1.isBlank()) {
            String var3 = var1.equalsIgnoreCase("SpookyTime") ? "FunTime" : var1;
            String var4 = server.equalsIgnoreCase("SpookyTime") ? "FunTime" : server;
            return var4.equalsIgnoreCase(var3);
        } else {
            return true;
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getServer() {
        if (this.donItem != null) {
            this.server = this.donItem.server() == Server.FUNTIME ? "FunTime" : "HolyWorld";
            return this.server;
        } else if (AuctionItemCatalog.isHolyWorldSpecific(this)) {
            this.server = "HolyWorld";
            return this.server;
        } else if (AuctionItemCatalog.isFunTimeSpecific(this)) {
            this.server = "FunTime";
            return this.server;
        } else if (this.server != null && !this.server.isBlank()) {
            return this.server;
        } else {
            this.server = "All";
            return this.server;
        }
    }

    public boolean matches(String var1) {
        if (var1 == null) {
            return false;
        } else {
            return this.matchAnySword ? var1.endsWith("_sword") : var1.equals(this.itemId);
        }
    }

    public String getName() {
        return this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.label();
    }

    public void setPrice(long var1) {
        this.maxUnitPrice = Math.max(0L, var1);
    }

    public String label() {
        if (this.cachedLabel != null) {
            return this.cachedLabel;
        } else {
            String cachedLabel = this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.itemId;
            if (this.loreKeyword != null && !this.loreKeyword.isBlank()) {
                cachedLabel = cachedLabel + " [" + this.loreKeyword + "]";
            }
            if (this.matchAnySword) {
                cachedLabel = "Меч+" + cachedLabel;
            }
            this.cachedLabel = cachedLabel;
            return cachedLabel;
        }
    }

    public String query() {
        if (this.searchQuery != null && !this.searchQuery.isBlank()) {
            return this.searchQuery;
        } else {
            return this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.itemId;
        }
    }

    public long getPrice() {
        return this.maxUnitPrice;
    }

    public String getCategory() {
        String var1 = this.displayName != null ? this.displayName.toLowerCase(Locale.ROOT) : "";
        String var2 = this.itemId != null ? this.itemId.toLowerCase(Locale.ROOT) : "";
        if (var1.contains("талисман")) {
            return "Талисманы";
        } else if (var1.contains("сфера")) {
            return "Сферы";
        } else if (this.isArmor || 
            var2.endsWith("_helmet") || 
            var2.endsWith("_chestplate") || 
            var2.endsWith("_leggings") || 
            var2.endsWith("_boots")) {
            return "Броня";
        } else if (this.matchAnySword || 
            var2.endsWith("_sword") || 
            var2.endsWith("_axe") || 
            var2.endsWith("_pickaxe") || 
            var2.endsWith("_shovel") || 
            var2.endsWith("_hoe") || 
            var2.contains("mace") || 
            var2.contains("bow") || 
            var2.contains("trident") || 
            var2.contains("spear") || 
            var1.contains("меч") || 
            var1.contains("катана") || 
            var1.contains("булава") || 
            var1.contains("трезубец") || 
            var1.contains("арбалет") || 
            var1.contains("лук") || 
            var1.contains("кирка") || 
            var1.contains("топор") || 
            var1.contains("лопата")) {
            return "Оружие & Инструменты";
        } else if (var2.contains("potion") || 
            var2.contains("arrow") || 
            var1.contains("зелье") || 
            var1.contains("зель") || 
            var1.contains("хлопушк") || 
            var1.contains("снотворн") || 
            var1.contains("святая вода") || 
            var1.contains("стрела")) {
            return "Зелья";
        } else {
            return !var1.contains("трапк") && 
                !var1.contains("пласт") && 
                !var1.contains("пыль") && 
                !var1.contains("смерч") && 
                !var1.contains("аура") && 
                !var1.contains("яблоко") && 
                !var1.contains("опыт") && 
                !var1.contains("снежок") && 
                !var1.contains("снежк") && 
                !var1.contains("дезориент") && 
                !var1.contains("морков") && 
                !var1.contains("стан") && 
                !var1.contains("жемчуг") && 
                !var1.contains("хорус") && 
                !var1.contains("динамит") && 
                !var1.contains("с4") && 
                !var1.contains("взрыв") && 
                !var1.contains("стиллер") && 
                !var1.contains("руна") && 
                !var2.contains("tnt") && 
                !var2.contains("clay") && 
                !var2.contains("golden_apple") && 
                !var2.contains("golden_carrot") && 
                !var2.contains("snowball") && 
                !var2.contains("experience_bottle") && 
                !var2.contains("ender_pearl") && 
                !var2.contains("chorus_fruit") && 
                !var1.contains("бутылек") ? "Разное" : "Расходники";
        }
    }

    public AuctionItemRule(String itemId, String displayName, long maxUnitPrice) {
        this.itemId = itemId;
        this.displayName = displayName;
        this.maxUnitPrice = maxUnitPrice;
    }

    public AuctionItemRule() {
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
                this.cachedStack = AuctionItemIcons.build(this, item);
            } catch (Throwable failure) {
                this.cachedStack = new ItemStack(Items.PAPER);
            }
            return this.cachedStack;
        }
    }
}
