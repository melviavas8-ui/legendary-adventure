package klodovka.klaifmvp.autobuy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.config.ConfigFiles;
import net.fabricmc.loader.api.FabricLoader;

public class AutoBuyConfig {

    public int minBuyDelayMs;

    public int sellDiscountPercent;

    public List<String> banList;

    public float delayPoint0;

    public boolean chatNotify;

    public boolean strictVerify;

    public boolean autoPay;

    public float refreshRandomizationPoint1;

    public boolean autoRefresh;

    public long autoPayKeepBalance;

    public boolean anarchySwitch;

    public int maxBuysPerMinute;

    public boolean showPurchaseHistory;

    public float delayPoint1;

    public boolean instantReact;

    public float refreshRandomizationPoint0;

    public int parsePercent;

    public int clickDelayMs;

    public int autoPayIntervalSeconds;

    public int minRefreshDelayMs;

    public int relistDiscountPercent;

    public boolean autoRelist;

    public boolean autoClose;

    public float refreshRandomizationPoint3;

    public boolean turbo;

    public String autoPayNick;

    public int relistIntervalSeconds;

    public float refreshRandomizationPoint2;

    public float delayPoint2;

    public String server;

    public boolean logRejects;

    public long sessionSpendLimit;

    public boolean exactName;

    public boolean autoSell;

    public boolean checkDurabilityNoMending;

    public long defaultPriceIfMissing;

    public int historyMaxSize;

    public boolean parserEnabled;

    public boolean autoParse5m;

    public int parseIntervalSeconds;

    public long minPrice;

    public List<AuctionItemRule> entries;

    public float delayPoint3;

    public boolean humanizer;

    public boolean autoParse;

    public boolean enabled;

    public boolean minPriceEnabled;

    public int refreshSlot;

    public int minDurabilityNoMending;

    public boolean disableOnNoFunds;

    public boolean soundOnBuy;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int refreshIntervalTicks;

    public boolean debugMode;

    public static AutoBuyConfig INSTANCE = new AutoBuyConfig();

    public boolean globalEnabled = true;

    public List<PurchaseHistoryEntry> history;

    public boolean logBuys;

    public int clickIntervalTicks;

    public float getDelayPoint(int var1) {
        return switch(var1) {
            case 0 ->
                this.delayPoint0;
            case 1 ->
                this.delayPoint1;
            case 2 ->
                this.delayPoint2;
            default ->
                this.delayPoint3;
        };
    }

    public int delayMsForStage(float var1, int var2, int var3) {
        return Math.round(var2 + (var3 - var2) * this.sampleDelayCurve(var1));
    }

    public float sampleDelayCurve(float var1) {
        this.clampDelayCurve();
        float var2 = clamp01(var1);
        float var3 = var2 * 3.0F;
        int var4 = Math.min(2, (int) Math.floor(var3));
        float var5 = var3 - var4;
        float delayPoint = this.getDelayPoint(var4);
        float delayPoint2 = this.getDelayPoint(var4 + 1);
        return delayPoint + (delayPoint2 - delayPoint) * var5;
    }

    public void setParserEnabled(boolean parserEnabled) {
        this.parserEnabled = parserEnabled;
        this.autoParse = parserEnabled;
        save();
    }

    private AuctionItemRule findExisting(AuctionItemRule auctionItemRule) {
        for (AuctionItemRule auctionItemRule2 : this.entries) {
            boolean var4 = auctionItemRule2.itemId != null && auctionItemRule2.itemId.equals(auctionItemRule.itemId);
            boolean var5 = key(auctionItemRule2.displayName).equals(key(auctionItemRule.displayName));
            boolean var6 = key(auctionItemRule2.loreKeyword)
                .equals(key(auctionItemRule.loreKeyword)) || 
                auctionItemRule2.loreKeyword == null || 
                auctionItemRule2.loreKeyword.isBlank();
            boolean var7 = auctionItemRule2.matchesServer(auctionItemRule.getServer());
            if (var4 && var5 && var6 && var7 && auctionItemRule2.matchAnySword == auctionItemRule.matchAnySword) {
                return auctionItemRule2;
            }
        }
        return null;
    }

    public static AutoBuyConfig cfg() {
        return INSTANCE;
    }

    public static String formatPrice(long var0) {
        return var0 <= 0L ? "0$" : String.format(Locale.GERMANY, "%,d$", var0);
    }

    public float getRefreshRandomizationPoint(int var1) {
        return switch(var1) {
            case 0 ->
                this.refreshRandomizationPoint0;
            case 1 ->
                this.refreshRandomizationPoint1;
            case 2 ->
                this.refreshRandomizationPoint2;
            default ->
                this.refreshRandomizationPoint3;
        };
    }

    public int getClickDelayMs() {
        return this.minBuyDelayMs > 0 ? this.minBuyDelayMs : this.clickDelayMs;
    }

    public void setAutoClose(boolean autoClose) {
        this.autoClose = autoClose;
        save();
    }

    public int getRefreshDelayMs(float var1) {
        this.clampRefreshRandomization();
        float var2 = clamp01(var1);
        float var3 = var2 * 3.0F;
        int var4 = Math.min(2, (int) Math.floor(var3));
        float var5 = var3 - var4;
        float refreshRandomizationPoint = this.getRefreshRandomizationPoint(var4);
        float refreshRandomizationPoint2 = this.getRefreshRandomizationPoint(var4 + 1);
        float var8 = refreshRandomizationPoint + (refreshRandomizationPoint2 - refreshRandomizationPoint) * var5;
        return 50 + (int) (var8 * 950.0F);
    }

    public boolean isChatNotify() {
        return this.chatNotify;
    }

    private static String key(String var0) {
        return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
    }

    public void setRefreshRandomizationPoint(int var1, float var2) {
        float refreshRandomizationPoint0 = clamp01(var2);
        switch(var1) {
            case 0:
                this.refreshRandomizationPoint0 = refreshRandomizationPoint0;
                break;
            case 1:
                this.refreshRandomizationPoint1 = refreshRandomizationPoint0;
                break;
            case 2:
                this.refreshRandomizationPoint2 = refreshRandomizationPoint0;
                break;
            default:
                this.refreshRandomizationPoint3 = refreshRandomizationPoint0;
        }
        save();
    }

    public void setDelayPoint(int var1, float var2) {
        float delayPoint0 = clamp01(var2);
        switch(var1) {
            case 0:
                this.delayPoint0 = delayPoint0;
                break;
            case 1:
                this.delayPoint1 = delayPoint0;
                break;
            case 2:
                this.delayPoint2 = delayPoint0;
                break;
            default:
                this.delayPoint3 = delayPoint0;
        }
        save();
    }

    public boolean ignored(String var1) {
        if (var1 != null && !var1.isBlank()) {
            for (String var3 : this.banList) {
                if (var3 != null && var3.equalsIgnoreCase(var1)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<AuctionItemRule> getEntriesByCategory(String var1) {
        if (this.entries == null || this.entries.isEmpty()) {
            this.reconcileWithDatabase();
        }
        String var2 = this.server != null && !this.server.isBlank() ? this.server : "HolyWorld";
        ArrayList<AuctionItemRule> auctionItemRules = new ArrayList();
        for (AuctionItemRule auctionItemRule : this.entries) {
            if (auctionItemRule.matchesServer(var2)) {
                auctionItemRules.add(auctionItemRule);
            }
        }
        if (!"Все".equalsIgnoreCase(var1) && var1 != null && !var1.isBlank()) {
            ArrayList<AuctionItemRule> auctionItemRules2 = new ArrayList();
            for (AuctionItemRule auctionItemRule2 : auctionItemRules) {
                if (var1.equalsIgnoreCase(auctionItemRule2.getCategory())) {
                    auctionItemRules2.add(auctionItemRule2);
                }
            }
            return auctionItemRules2;
        } else {
            return auctionItemRules;
        }
    }

    public AuctionItemRule find(String var1) {
        if (var1 == null) {
            return null;
        } else {
            for (AuctionItemRule auctionItemRule : this.entries) {
                if (auctionItemRule.enabled && auctionItemRule.maxUnitPrice > 0L && auctionItemRule.matches(var1)) {
                    return auctionItemRule;
                }
            }
            return null;
        }
    }

    public boolean isAutoClose() {
        return this.autoClose;
    }

    public void reconcileWithDatabase() {
        if (AuctionItemCatalog.LIST.isEmpty()) {
            AuctionItemCatalog.reload();
        }
        if (this.entries == null) {
            this.entries = new ArrayList<>();
        }
        ArrayList<AuctionItemRule> entries = new ArrayList();
        for (AuctionItemRule auctionItemRule : AuctionItemCatalog.LIST) {
            AuctionItemRule existing = this.findExisting(auctionItemRule);
            if (existing != null) {
                existing.server = auctionItemRule.server;
                existing.donItem = auctionItemRule.donItem;
                existing.requireCustom = auctionItemRule.requireCustom;
                existing.matchAnySword = auctionItemRule.matchAnySword;
                existing.isArmor = auctionItemRule.isArmor;
                existing.searchQuery = auctionItemRule.searchQuery;
                existing.loreKeyword = auctionItemRule.loreKeyword;
                if (existing.markers == null || existing.markers.isEmpty()) {
                    existing.markers = new ArrayList<>(auctionItemRule.markers);
                }
                entries.add(existing);
            } else {
                AuctionItemRule auctionItemRule2 = new AuctionItemRule();
                auctionItemRule2.server = auctionItemRule.server;
                auctionItemRule2.donItem = auctionItemRule.donItem;
                auctionItemRule2.itemId = auctionItemRule.itemId;
                auctionItemRule2.displayName = auctionItemRule.displayName;
                auctionItemRule2.searchQuery = auctionItemRule.searchQuery;
                auctionItemRule2.loreKeyword = auctionItemRule.loreKeyword;
                auctionItemRule2.requireCustom = auctionItemRule.requireCustom;
                auctionItemRule2.matchAnySword = auctionItemRule.matchAnySword;
                auctionItemRule2.isArmor = auctionItemRule.isArmor;
                auctionItemRule2.markers = new ArrayList<>(auctionItemRule.markers);
                auctionItemRule2.enabled = false;
                auctionItemRule2.maxUnitPrice = 0L;
                entries.add(auctionItemRule2);
            }
        }
        for (AuctionItemRule auctionItemRule3 : entries) {
            auctionItemRule3.getServer();
        }
        this.entries = entries;
    }

    public void clampDelayCurve() {
        this.delayPoint0 = clamp01(this.delayPoint0);
        this.delayPoint1 = clamp01(this.delayPoint1);
        this.delayPoint2 = clamp01(this.delayPoint2);
        this.delayPoint3 = clamp01(this.delayPoint3);
    }

    private static Path file() {
        Path path = ConfigFiles.resolve("autobuy.json");
        try {
            if (!Files.exists(path)) {
                Path path2 = null;
                try {
                    path2 = FabricLoader.getInstance().getGameDir().resolve("Daamky").resolve("configs").resolve("autobuy.json");
                } catch (Throwable failure) {
                }
                if (path2 != null && !path2.equals(path) && Files.isRegularFile(path2)) {
                    Files.createDirectories(path.getParent());
                    Files.copy(path2, path, StandardCopyOption.REPLACE_EXISTING);
                    return path;
                }
                Path path3 = new File(System.getProperty("user.home"), ".daamky/configs/autobuy.json").toPath();
                if (Files.isRegularFile(path3)) {
                    Files.createDirectories(path.getParent());
                    Files.copy(path3, path, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (Exception failure2) {
        }
        return path;
    }

    public static AutoBuyConfig getInstance() {
        return INSTANCE;
    }

    public AutoBuyConfig() {
        this.parserEnabled = false;
        this.clickDelayMs = 120;
        this.soundOnBuy = true;
        this.chatNotify = true;
        this.autoClose = false;
        this.enabled = false;
        this.clickIntervalTicks = 1;
        this.autoRefresh = true;
        this.refreshIntervalTicks = -1;
        this.refreshSlot = -1;
        this.minPriceEnabled = true;
        this.minPrice = 15000L;
        this.autoSell = false;
        this.sellDiscountPercent = 5;
        this.relistDiscountPercent = 8;
        this.autoRelist = false;
        this.relistIntervalSeconds = 180;
        this.autoParse = true;
        this.autoParse5m = false;
        this.parseIntervalSeconds = 600;
        this.autoPay = false;
        this.autoPayKeepBalance = 5000000L;
        this.autoPayNick = "";
        this.autoPayIntervalSeconds = 300;
        this.parsePercent = 80;
        this.defaultPriceIfMissing = 50000000L;
        this.delayPoint0 = 0.1F;
        this.delayPoint1 = 0.14F;
        this.delayPoint2 = 0.3F;
        this.delayPoint3 = 0.28F;
        this.refreshRandomizationPoint0 = 0.0F;
        this.refreshRandomizationPoint1 = 0.33F;
        this.refreshRandomizationPoint2 = 0.66F;
        this.refreshRandomizationPoint3 = 1.0F;
        this.turbo = true;
        this.instantReact = true;
        this.strictVerify = true;
        this.server = "HolyWorld";
        this.checkDurabilityNoMending = true;
        this.minDurabilityNoMending = 50;
        this.debugMode = false;
        this.exactName = false;
        this.minBuyDelayMs = 0;
        this.minRefreshDelayMs = 0;
        this.humanizer = true;
        this.maxBuysPerMinute = 0;
        this.sessionSpendLimit = 0L;
        this.disableOnNoFunds = false;
        this.logBuys = true;
        this.logRejects = false;
        this.entries = new ArrayList<>();
        this.banList = new ArrayList<>();
        this.history = new ArrayList<>();
        this.historyMaxSize = 500;
        this.showPurchaseHistory = false;
        this.anarchySwitch = false;
    }

    public boolean isParserEnabled() {
        return this.autoParse;
    }

    public void setChatNotify(boolean chatNotify) {
        this.chatNotify = chatNotify;
        save();
    }

    public void clearHistory() {
        this.history.clear();
        save();
    }

    public static void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(INSTANCE));
        } catch (Exception failure) {
            System.err.println("[AutoBuy] save failed: " + failure);
        }
    }

    public void clampRefreshRandomization() {
        this.refreshRandomizationPoint0 = clamp01(this.refreshRandomizationPoint0);
        this.refreshRandomizationPoint1 = clamp01(this.refreshRandomizationPoint1);
        this.refreshRandomizationPoint2 = clamp01(this.refreshRandomizationPoint2);
        this.refreshRandomizationPoint3 = clamp01(this.refreshRandomizationPoint3);
    }

    private static float clamp01(float var0) {
        return Math.max(0.0F, Math.min(1.0F, var0));
    }

    public static void load() {
        AuctionItemCatalog.reload();
        try {
            Path path = file();
            if (Files.exists(path)) {
                String string = Files.readString(path);
                AutoBuyConfig INSTANCE2 = (AutoBuyConfig) GSON.fromJson(string, AutoBuyConfig.class);
                if (INSTANCE2 != null) {
                    INSTANCE = INSTANCE2;
                    if (INSTANCE.entries == null) {
                        INSTANCE.entries = new ArrayList<>();
                    }
                    if (INSTANCE.banList == null) {
                        INSTANCE.banList = new ArrayList<>();
                    }
                    if (INSTANCE.history == null) {
                        INSTANCE.history = new ArrayList<>();
                    }
                    if (INSTANCE.autoPayNick == null) {
                        INSTANCE.autoPayNick = "";
                    }
                    if (INSTANCE.parsePercent <= 0 || INSTANCE.parsePercent > 100) {
                        INSTANCE.parsePercent = 80;
                    }
                    INSTANCE.clampDelayCurve();
                    INSTANCE.clampRefreshRandomization();
                    INSTANCE.enabled = false;
                    INSTANCE.autoSell = false;
                    INSTANCE.autoRelist = false;
                    INSTANCE.autoPay = false;
                }
            }
        } catch (Exception failure) {
            System.err.println("[AutoBuy] load failed: " + failure);
        }
        INSTANCE.reconcileWithDatabase();
        save();
    }

    public void setSoundOnBuy(boolean soundOnBuy) {
        this.soundOnBuy = soundOnBuy;
        save();
    }

    public void setClickDelayMs(int var1) {
        this.clickDelayMs = Math.max(20, Math.min(1000, var1));
        this.minBuyDelayMs = this.clickDelayMs;
        save();
    }

    public boolean isSoundOnBuy() {
        return this.soundOnBuy;
    }

    public void addHistory(PurchaseHistoryEntry purchaseHistoryEntry) {
        if (purchaseHistoryEntry != null) {
            if (this.history == null) {
                this.history = new ArrayList<>();
            }
            if (this.history.contains(purchaseHistoryEntry)) {
                return;
            }
            purchaseHistoryEntry.label = AuctionText.displayText(purchaseHistoryEntry.label);
            purchaseHistoryEntry.seller = AuctionText.displayText(purchaseHistoryEntry.seller);
            this.history.add(0, purchaseHistoryEntry);
            while (this.history.size() > Math.max(1, this.historyMaxSize)) {
                this.history.remove(this.history.size() - 1);
            }
            save();
        }
    }

    public boolean isGlobalEnabled() {
        return this.enabled;
    }

    public void setGlobalEnabled(boolean globalEnabled) {
        this.globalEnabled = globalEnabled;
        this.enabled = globalEnabled;
        save();
    }
}
