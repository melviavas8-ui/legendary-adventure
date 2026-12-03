package klodovka.klaifmvp.autobuy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public class AutoBuyController {

    private int buyTimeIndex;

    private int awaitTicks;

    private static final float BASE_ROT_SPEED = 8.0F;

    private boolean confirmClicked;

    private int awaitCountBefore;

    private int autoParseTimerTicks;

    private int anarchyTimerTicks;

    private int relistCountdown;

    private int randomSlot;

    private String awaitItemId;

    private volatile AuctionItemRule pendingEntry;

    private static final Minecraft mc = Minecraft.getInstance();

    private int confirmScreenTicks;

    private int globalPause;

    public static final AutoBuyController INSTANCE = new AutoBuyController();

    private int unusedCountdown;

    private ChestMenu parsedMenu;

    private int randomSlotTicks;

    private int commandCooldown;

    private float speedFactor;

    private float rotSpeed;

    private volatile String pendingItemId;

    private static final Random RANDOM = ThreadLocalRandom.current();

    private int anarchyReopenTicks;

    private int idleTicks;

    private volatile long pendingMaxPrice;

    private long lastPageHash;

    private int reopenCountdownTicks;

    private long lastReopenMs;

    private long noEmeraldSince;

    private volatile boolean pendingRequireCustom;

    private float targetYaw;

    private boolean humanizerStarted;

    private float targetPitch;

    private int rotateTicks;

    private int[] parsedCounts;

    private volatile String pendingLoreKeyword;

    private int randomSlotDelay;

    private boolean resumeFlag;

    private int speedTick;

    private int actionCooldown;

    private long lastSortCheckMs;

    private volatile String pendingDisplayName;

    public final AuctionListingCollector relist;

    private int buyCooldown;

    private ItemStack[] parsedStacks;

    private AuctionListing[] parsedLots;

    private boolean rotating;

    private long lastBuyClickMs;

    private int cachedEmeraldSlot;

    private long lastRejectLog;

    private int cachedConfirmSlot;

    private int refreshCheckTick;

    private volatile List<AuctionItemMarker> pendingMarkers;

    private static final int SORT_CLICK_COOLDOWN = 6;

    private volatile boolean fastQueued;

    private int confirmDelay;

    private final long[] buyTimes;

    private PurchaseHistoryEntry pendingRecord;

    public final AuctionPriceScanner parser = new AuctionPriceScanner();

    private long sessionSpent;

    private static final Pattern BALANCE = Pattern.compile("(?iu)(?:баланс|на\\s+счету|на\\s+счёте|на\\s+счете|ваш\\s+счёт|ваш\\s+счет)[^\\d\\-]*([\\d\\s\\u00A0.,]+)");

    private static final int AWAIT_TICKS = 20;

    private long awaitConfirmUntilMs;

    private int refreshCooldown;

    private int samePageTicks;

    public final BalancePoller autoPay;

    private long lastRefreshClickMs;

    public final AuctionSeller seller = new AuctionSeller();

    private static final long REOPEN_COOLDOWN_MS = 3500L;

    private int noScreenTicks;

    private static final long NO_EMERALD_TIMEOUT_MS = 3000L;

    private boolean awaitingPurchase;

    private static String lotLabel(AuctionListing auctionListing) {
        if (auctionListing == null) {
            return "?";
        } else {
            return auctionListing.name != null && 
                !auctionListing.name.isBlank() ? auctionListing.name : String.valueOf(auctionListing.itemId);
        }
    }

    public synchronized void onInsufficientFunds() {
        if (this.awaitingPurchase || this.pendingEntry != null) {
            if (this.pendingRecord != null) {
                this.pendingRecord.success = false;
                this.pendingRecord.failReason = "недостаточно средств";
                AutoBuyConfig.cfg().addHistory(this.pendingRecord);
            }
            this.message("§c[AutoBuy] Недостаточно средств — покупка отменена");
            this.resetPurchase();
            if (AutoBuyConfig.cfg().disableOnNoFunds) {
                AutoBuyConfig.cfg().enabled = false;
                this.message("§c[AutoBuy] Автобай выключен — не хватает денег");
            }
        }
    }

    private boolean strictConfirm(AutoBuyConfig autoBuyConfig, ChestMenu chestMenu, AuctionListing auctionListing) {
        if (auctionListing != null && auctionListing.slot >= 0 && auctionListing.slot < chestMenu.getRowCount() * 9) {
            ItemStack item = chestMenu.getSlot(auctionListing.slot).getItem();
            AuctionItemRule auctionItemRule = this.pendingEntry;
            if (auctionItemRule != null && this.strictMatch(auctionItemRule, item, auctionListing)) {
                return true;
            } else {
                for (AuctionItemRule pendingEntry : autoBuyConfig.entries) {
                    if (pendingEntry.enabled && pendingEntry.maxUnitPrice > 0L && this.strictMatch(pendingEntry, item, auctionListing)) {
                        this.pendingEntry = pendingEntry;
                        return true;
                    }
                }
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean isCancelButton(ChestMenu chestMenu, int slot) {
        ItemStack item = chestMenu.getSlot(slot).getItem();
        if (item.isEmpty()) {
            return false;
        } else {
            AuctionListing auctionListing = AuctionListingParser.parse(slot, item);
            if (auctionListing != null && !auctionListing.barrier) {
                return false;
            } else {
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null) {
                    for (Component text : itemLore.lines()) {
                        String var7 = AuctionText.stripFormatting(text.getString()).toLowerCase(Locale.ROOT);
                        if (var7.contains("продавец") || var7.contains("seller") || var7.contains("цена:") || var7.contains("стоимость:")) {
                            return false;
                        }
                    }
                }
                String var10 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                if (!var10.contains("red_wool") && 
                    !var10.contains("red_concrete") && 
                    !var10.contains("red_stained_glass") && 
                    !var10.equals("minecraft:barrier")) {
                    String var11 = AuctionText.stripFormatting(item.getHoverName().getString()).toLowerCase(Locale.ROOT);
                    String var12 = AuctionText.normalize(item.getHoverName().getString());
                    String var8 = var11.replace('y', 'у')
                        .replace('k', 'к')
                        .replace('p', 'р')
                        .replace('c', 'с')
                        .replace('o', 'о')
                        .replace('a', 'а')
                        .replace('e', 'е');
                    String var9 = var12.replace('y', 'у')
                        .replace('k', 'к')
                        .replace('p', 'р')
                        .replace('c', 'с')
                        .replace('o', 'о')
                        .replace('a', 'а')
                        .replace('e', 'е');
                    return var11.contains("отмен") || 
                        var11.contains("cancel") || 
                        var11.contains("назад") || 
                        var11.contains("нет") || 
                        var12.contains("отмен") || 
                        var12.contains("cancel") || 
                        var12.contains("назад") || 
                        var12.contains("нет") || 
                        var8.contains("отмен") || 
                        var9.contains("отмен");
                } else {
                    return true;
                }
            }
        }
    }

    private void clickCancel(ChestMenu chestMenu, int var2) {
        int cancelButton = this.findCancelButton(chestMenu);
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        boolean var5 = autoBuyConfig.server != null && 
            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
        if (cancelButton < 0) {
            if (mc.player != null) {
                mc.player.closeContainer();
            }
        } else {
            this.click(var2, cancelButton, var5 ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP);
        }
    }

    private boolean isCarryingEmerald(ChestMenu chestMenu) {
        ItemStack carried = chestMenu.getCarried();
        if (carried.isEmpty()) {
            return false;
        } else {
            String var3 = BuiltInRegistries.ITEM.getKey(carried.getItem()).toString();
            if (var3.equals("minecraft:emerald")) {
                chestMenu.setCarried(ItemStack.EMPTY);
                return true;
            } else {
                String var4 = carried.getHoverName().getString().toLowerCase(Locale.ROOT);
                if (!var4.contains("обновить") && !var4.contains("refresh")) {
                    return false;
                } else {
                    chestMenu.setCarried(ItemStack.EMPTY);
                    return true;
                }
            }
        }
    }

    private boolean fixSortMode(ChestMenu chestMenu, int var2) {
        int button = AuctionSort.findButton(chestMenu);
        if (button < 0) {
            return false;
        } else {
            AuctionSort auctionSort = AuctionSort.current(chestMenu.getSlot(button).getItem());
            if (auctionSort != null && auctionSort != AuctionSort.NEWEST) {
                this.click(var2, button);
                this.buyCooldown = Math.max(this.buyCooldown, 6);
                this.lastPageHash = 0L;
                this.samePageTicks = 0;
                return true;
            } else {
                return false;
            }
        }
    }

    private static int randomBetween(int var0, int var1) {
        return var0 >= var1 ? var0 : var0 + RANDOM.nextInt(var1 - var0 + 1);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client != null && client.player != null && client.level != null) {
            this.onUpdate();
        }
    }

    public void onPacket(Packet<?> packet) {
        if (packet instanceof ClientboundContainerSetContentPacket || packet instanceof ClientboundContainerSetSlotPacket) {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            if (autoBuyConfig.enabled && 
                autoBuyConfig.instantReact && 
                !this.fastQueued && 
                !this.parser.isActive() && 
                !this.seller.isActive() && 
                !this.relist.isActive()) {
                this.fastQueued = true;
                mc.execute(() -> mc.execute(this::fastPath));
            }
        }
        if (packet instanceof ClientboundContainerClosePacket && 
            this.pendingEntry != null && 
            !this.awaitingPurchase && 
            System.currentTimeMillis() > this.awaitConfirmUntilMs) {
            this.resetPurchase();
        }
        if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            AutoBuyConfig autoBuyConfig2 = AutoBuyConfig.cfg();
            String var4 = clientboundSystemChatPacket.content().getString().toLowerCase(Locale.ROOT);
            if (var4.contains("недостаточно средств") || 
                var4.contains("не хватает монет") || 
                var4.contains("недостаточно монет") || 
                var4.contains("не хватает денег")) {
                this.onInsufficientFunds();
            }
            if ((var4.contains("этот товар уже купили") || 
                var4.contains("уже купили") || 
                var4.contains("предмет уже куплен") || 
                var4.contains("лот уже куплен")) && 
                (this.awaitingPurchase || 
                this.pendingEntry != null)) {
                if (this.pendingRecord != null) {
                    this.pendingRecord.success = false;
                    this.pendingRecord.failReason = "товар уже купили";
                    AutoBuyConfig.cfg().addHistory(this.pendingRecord);
                }
                this.message("§e[AutoBuy] Лот уже купил другой игрок");
                this.resetPurchase();
                this.forceRefresh();
            }
            if ((var4.contains("вы успешно купили") || 
                var4.contains("успешно куплен")) && 
                (this.awaitingPurchase || 
                this.pendingEntry != null)) {
                if (this.pendingRecord != null) {
                    this.pendingRecord.success = true;
                    AutoBuyConfig.cfg().addHistory(this.pendingRecord);
                }
                this.recordBuy(this.pendingRecord);
                this.announcePurchase();
                this.resetPurchase();
                this.forceRefresh();
            }
            if (var4.contains("не можете больше выставлять")) {
                this.seller.onAuctionFull();
            }
            if (var4.contains("купил у вас")) {
                this.seller.onSold();
            }
            if (var4.contains("успешно выставили")) {
                this.seller.onListed();
            }
            if (var4.contains("подождите") && var4.contains("для использования этой команды")) {
                this.seller.onCommandCooldown();
                this.parser.onCommandCooldown();
                this.commandCooldown = Math.max(this.commandCooldown, this.commandDelay(autoBuyConfig2));
            }
            if (!var4.contains("пополнен") && !var4.contains("купил у вас")) {
                Long balance = parseBalance(var4);
                if (balance != null) {
                    this.autoPay.onBalance(balance);
                }
            }
        }
    }

    public static boolean isAuctionScreen(AbstractContainerScreen<?> abstractContainerScreen) {
        if (!(abstractContainerScreen != null && abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu)) {
            return false;
        } else if (chestMenu.getRowCount() != 6) {
            return false;
        } else {
            String var7 = AuctionText.stripFormatting(abstractContainerScreen.getTitle().getString()).toLowerCase(Locale.ROOT);
            if (var7.contains("аукцион") || 
                var7.contains("auction") || 
                var7.contains("рынок") || 
                var7.contains("поиск") || 
                var7.contains("каталог") || 
                var7.contains("категори")) {
                return true;
            } else if (var7.contains(":")) {
                return true;
            } else {
                for (char var6 : var7.toCharArray()) {
                    if (var6 >= '\ue000' && var6 <= '\uf8ff') {
                        return true;
                    }
                }
                for (int index = 45; index < 54; index++) {
                    ItemStack item = chestMenu.getSlot(index).getItem();
                    if (!item.isEmpty()) {
                        String var10 = AuctionText.stripFormatting(item.getHoverName().getString()).toLowerCase(Locale.ROOT);
                        if (var10.contains("страниц") || 
                            var10.contains("обновит") || 
                            var10.contains("refresh") || 
                            var10.contains("следующ") || 
                            var10.contains("предыдущ") || 
                            var10.contains("1/") || 
                            var10.contains("выставит") || 
                            var10.contains("поиск")) {
                            return true;
                        }
                    }
                }
                return false;
            }
        }
    }

    private boolean withinLimits(AutoBuyConfig autoBuyConfig, AuctionListing auctionListing) {
        long var3 = System.currentTimeMillis();
        if (autoBuyConfig.maxBuysPerMinute > 0 && this.buysWithin(var3, 60000L) >= autoBuyConfig.maxBuysPerMinute) {
            this.reject("лимит покупок в минуту достигнут");
            return false;
        } else {
            if (autoBuyConfig.sessionSpendLimit > 0L && auctionListing != null) {
                long var5 = auctionListing.totalPrice > 0L ? auctionListing.totalPrice : auctionListing.unitPrice * Math.max(1, auctionListing.count);
                if (this.sessionSpent + var5 > autoBuyConfig.sessionSpendLimit) {
                    this.reject("лимит трат за сессию достигнут");
                    return false;
                }
            }
            return true;
        }
    }

    private void reject(String var1) {
        if (AutoBuyConfig.cfg().logRejects || AutoBuyConfig.cfg().debugMode) {
            long lastRejectLog = System.currentTimeMillis();
            if (lastRejectLog - this.lastRejectLog >= 250L) {
                this.lastRejectLog = lastRejectLog;
                this.message("§8[AutoBuy] " + var1);
            }
        }
    }

    private void humanizer() {
        if (mc.player != null) {
            if (RANDOM.nextInt(4) == 0) {
                this.rotSpeed = 8.0F * (0.8F + RANDOM.nextFloat() * 0.4F) * this.speedFactor;
            }
            if (this.rotating) {
                if (this.rotateTicks > 0) {
                    this.rotateTicks--;
                    float yRot = mc.player.getYRot();
                    float xRot = mc.player.getXRot();
                    float var3 = Mth.wrapDegrees(this.targetYaw - yRot);
                    float var4 = Mth.wrapDegrees(this.targetPitch - xRot);
                    float var5 = 0.9F + RANDOM.nextFloat() * 0.2F;
                    float var6 = Math.min(Math.abs(var3), this.rotSpeed * var5) * Math.signum(var3);
                    float var7 = Math.min(Math.abs(var4), this.rotSpeed * 0.9F * var5) * Math.signum(var4);
                    if (Math.abs(var3) < 0.5F && Math.abs(var4) < 0.5F) {
                        this.rotating = false;
                        this.idleTicks = randomBetween(2, 30);
                    } else {
                        mc.player.setYRot(yRot + var6);
                        mc.player.setXRot(xRot + var7);
                    }
                } else {
                    this.rotating = false;
                    this.idleTicks = randomBetween(2, 30);
                }
            } else if (this.idleTicks > 0) {
                this.idleTicks--;
            } else {
                this.pickRotation();
            }
        }
    }

    private void fastPath() {
        this.fastQueued = false;
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        if (autoBuyConfig.enabled && autoBuyConfig.instantReact && mc.player != null && mc.gameMode != null) {
            if (!this.parser.isActive() && !this.seller.isActive() && !this.relist.isActive() && this.globalPause <= 0) {
                if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
                    try {
                        if (isConfirmScreen(abstractContainerScreen)) {
                            this.awaitConfirmUntilMs = 0L;
                            this.handleConfirmScreen(autoBuyConfig, abstractContainerScreen, false);
                        } else if (isAuctionScreen(abstractContainerScreen)) {
                            this.fastBuy(autoBuyConfig, abstractContainerScreen);
                        }
                    } catch (Throwable failure) {
                    }
                }
            }
        }
    }

    private Target scanTarget(AutoBuyConfig autoBuyConfig, ChestMenu parsedMenu, int var3) {
        if (this.parsedMenu != parsedMenu || this.parsedStacks.length != var3) {
            this.parsedMenu = parsedMenu;
            this.parsedStacks = new ItemStack[var3];
            this.parsedCounts = new int[var3];
            this.parsedLots = new AuctionListing[var3];
        }
        boolean var4 = autoBuyConfig.turbo || autoBuyConfig.strictVerify;
        if (var4) {
            AuctionCandidateIndex.refresh(autoBuyConfig);
            if (AuctionCandidateIndex.isEmpty()) {
                return null;
            }
        }
        for (int index = 0; index < var3; index++) {
            ItemStack item = parsedMenu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                String var7 = null;
                if (var4) {
                    var7 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                    if (!AuctionCandidateIndex.isCandidate(var7)) {
                        continue;
                    }
                }
                ItemStack stack = this.parsedStacks[index];
                AuctionListing auctionListing;
                if (stack == null || this.parsedCounts[index] != item.getCount() || stack != item && !ItemStack.matches(stack, item)) {
                    auctionListing = AuctionListingParser.parse(index, item);
                    this.parsedStacks[index] = item;
                    this.parsedCounts[index] = item.getCount();
                    this.parsedLots[index] = auctionListing;
                } else {
                    auctionListing = this.parsedLots[index];
                }
                if (auctionListing != null && !auctionListing.barrier) {
                    AuctionItemRule auctionItemRule = this.pickEntry(autoBuyConfig, auctionListing, var7);
                    if (auctionItemRule != null) {
                        if (!autoBuyConfig.strictVerify || this.strictMatch(auctionItemRule, item, auctionListing)) {
                            AuctionItemIcons.capture(auctionItemRule, item);
                            return new Target(auctionListing, auctionItemRule);
                        }
                        this.reject("пропуск: «" + lotLabel(auctionListing) + "» не прошёл строгую проверку");
                    }
                }
            }
        }
        return null;
    }

    private int refreshDelay(AutoBuyConfig autoBuyConfig) {
        if (autoBuyConfig.refreshIntervalTicks > 0) {
            return autoBuyConfig.refreshIntervalTicks;
        } else {
            int var2 = autoBuyConfig.turbo ? 3 : 4;
            return Math.max(var2, this.toTicks(autoBuyConfig.minRefreshDelayMs));
        }
    }

    private AuctionItemRule pickEntry(AutoBuyConfig autoBuyConfig, AuctionListing auctionListing, String var3) {
        if (mc.player == null) {
            return null;
        } else {
            String var4 = mc.player.getGameProfile().name();
            if (var4 != null && auctionListing.seller != null && var4.equalsIgnoreCase(auctionListing.seller)) {
                return null;
            } else if (autoBuyConfig.ignored(auctionListing.seller)) {
                return null;
            } else if (autoBuyConfig.minPriceEnabled && autoBuyConfig.minPrice > 0L && auctionListing.unitPrice < autoBuyConfig.minPrice) {
                return null;
            } else {
                boolean var5 = autoBuyConfig.turbo || autoBuyConfig.strictVerify;
                List<AuctionItemRule> auctionItemRules;
                if (var5) {
                    AuctionCandidateIndex.refresh(autoBuyConfig);
                    auctionItemRules = AuctionCandidateIndex.candidates(var3 != null ? var3 : auctionListing.itemId);
                    if (auctionItemRules.isEmpty()) {
                        return null;
                    }
                } else {
                    ArrayList<AuctionItemRule> auctionItemRules2 = new ArrayList();
                    for (AuctionItemRule auctionItemRule : autoBuyConfig.entries) {
                        if (auctionItemRule.matchesServer(autoBuyConfig.server)) {
                            auctionItemRules2.add(auctionItemRule);
                        }
                    }
                    if (RANDOM.nextInt(2) == 0) {
                        Collections.shuffle(auctionItemRules2, RANDOM);
                    }
                    auctionItemRules = auctionItemRules2;
                }
                AuctionItemRule auctionItemRule2 = null;
                int var13 = -1;
                for (AuctionItemRule auctionItemRule3 : auctionItemRules) {
                    if (auctionItemRule3.enabled && 
                        auctionItemRule3.maxUnitPrice > 0L && 
                        SpecialAuctionItems.matches(auctionItemRule3, auctionListing) && 
                        auctionListing.unitPrice <= auctionItemRule3.maxUnitPrice) {
                        int var11 = (auctionItemRule3.displayName != null ? auctionItemRule3.displayName.length() * 2 : 0) + (auctionItemRule3.loreKeyword != null && 
                            !auctionItemRule3.loreKeyword.isBlank() ? (var5 ? 32 : randomBetween(15, 50)) : 0) + (auctionItemRule3.matchAnySword ? (var5 ? -20 : -randomBetween(10, 30)) : 0) + (auctionItemRule3.requireCustom ? (var5 ? 20 : randomBetween(10, 30)) : 0) + (var5 ? 0 : RANDOM.nextInt(20) - 10);
                        if (var11 > var13) {
                            var13 = var11;
                            auctionItemRule2 = auctionItemRule3;
                        }
                    }
                }
                return auctionItemRule2;
            }
        }
    }

    private void click(int var1, int var2) {
        this.click(var1, var2, ContainerInput.PICKUP);
    }

    private void message(String var1) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(var1));
        }
    }

    private static boolean isIgnoredConfirmItem(ItemStack stack, AuctionItemRule auctionItemRule) {
        if (stack != null && !stack.isEmpty()) {
            String var2 = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!var2.contains("stained_glass") && 
                !var2.contains("concrete") && 
                !var2.contains("wool") && 
                !var2.contains("glass_pane") && 
                !var2.contains("glass")) {
                boolean var3 = auctionItemRule != null && auctionItemRule.itemId != null && auctionItemRule.itemId.contains("blaze_rod");
                if (!var3 && var2.equals("minecraft:blaze_rod")) {
                    return true;
                } else {
                    boolean var4 = auctionItemRule != null && auctionItemRule.itemId != null && auctionItemRule.itemId.contains("paper");
                    if (!var4 && var2.equals("minecraft:paper")) {
                        return true;
                    } else {
                        boolean var5 = auctionItemRule != null && auctionItemRule.itemId != null && auctionItemRule.itemId.contains("book");
                        if (var5 || 
                            !var2.equals("minecraft:book") && 
                            !var2.equals("minecraft:writable_book") && 
                            !var2.equals("minecraft:written_book")) {
                            boolean var6 = auctionItemRule != null && 
                                auctionItemRule.itemId != null && 
                                auctionItemRule.itemId.contains("compass");
                            if (var6 || !var2.equals("minecraft:compass") && !var2.equals("minecraft:recovery_compass")) {
                                boolean var7 = auctionItemRule != null && 
                                    auctionItemRule.itemId != null && 
                                    auctionItemRule.itemId.contains("clock");
                                if (!var7 && var2.equals("minecraft:clock")) {
                                    return true;
                                } else {
                                    boolean var8 = auctionItemRule != null && 
                                        auctionItemRule.itemId != null && 
                                        auctionItemRule.itemId.contains("barrier");
                                    if (!var8 && var2.equals("minecraft:barrier")) {
                                        return true;
                                    } else {
                                        String var9 = AuctionText.stripFormatting(stack.getHoverName()
                                            .getString())
                                            .toLowerCase(Locale.ROOT);
                                        return var9.contains("баланс") || 
                                            var9.contains("информаци") || 
                                            var9.contains("правила") || 
                                            var9.contains("курс") || 
                                            var9.contains("справка");
                                    }
                                }
                            } else {
                                return true;
                            }
                        } else {
                            return true;
                        }
                    }
                }
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    private void tickRelistSchedule() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        if (!autoBuyConfig.enabled) {
            this.resumeFlag = false;
            this.unusedCountdown = -1;
            this.relistCountdown = -1;
        } else {
            if (this.resumeFlag) {
                this.resumeFlag = false;
                autoBuyConfig.enabled = true;
            }
            if (autoBuyConfig.autoRelist) {
                if (this.relistCountdown < 0) {
                    this.relistCountdown = Math.max(5, autoBuyConfig.relistIntervalSeconds * 10) + randomBetween(-20, 50);
                }
                if (--this.relistCountdown <= 0) {
                    int var2 = Math.max(5, autoBuyConfig.relistIntervalSeconds * 10);
                    this.relistCountdown = var2 + randomBetween(-var2 / 4, var2 / 3);
                    if (RANDOM.nextInt(3) == 0) {
                        this.relistCountdown = this.relistCountdown + randomBetween(5, 20);
                    } else {
                        this.relist.start();
                    }
                    return;
                }
            } else {
                this.relistCountdown = -1;
            }
            this.actionCooldown = Math.max(0, this.confirmDelayTicks(autoBuyConfig) - 1);
        }
    }

    private int findConfirmButton(ChestMenu chestMenu) {
        int var2 = chestMenu.getRowCount() * 9;
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        boolean var4 = autoBuyConfig.server != null && 
            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
        if (var4 && var2 > 1 && isConfirmButton(chestMenu, 1)) {
            this.cachedConfirmSlot = 1;
            return 1;
        } else if (!var4 && var2 > 11 && isConfirmButton(chestMenu, 11)) {
            this.cachedConfirmSlot = 11;
            return 11;
        } else {
            int slot = this.cachedConfirmSlot;
            if (slot >= 0 && slot < var2 && isConfirmButton(chestMenu, slot)) {
                return slot;
            } else {
                for (int cachedConfirmSlot = 0; cachedConfirmSlot < var2; cachedConfirmSlot++) {
                    if (isConfirmButton(chestMenu, cachedConfirmSlot)) {
                        this.cachedConfirmSlot = cachedConfirmSlot;
                        return cachedConfirmSlot;
                    }
                }
                if (!var4 && var2 > 11 && isConfirmButton(chestMenu, 11)) {
                    this.cachedConfirmSlot = 11;
                    return 11;
                } else if (var2 > 1 && isConfirmButton(chestMenu, 1)) {
                    this.cachedConfirmSlot = 1;
                    return 1;
                } else {
                    return -1;
                }
            }
        }
    }

    private void tickConfirm() {
        if (this.awaitingPurchase) {
            this.awaitTicks--;
            if (this.awaitItemId != null && this.countInInventory(this.awaitItemId) > this.awaitCountBefore) {
                if (this.pendingRecord != null) {
                    this.pendingRecord.success = true;
                    AutoBuyConfig.cfg().addHistory(this.pendingRecord);
                }
                this.recordBuy(this.pendingRecord);
                this.announcePurchase();
                this.resetPurchase();
                this.forceRefresh();
            } else if (this.awaitTicks <= 0) {
                if (this.pendingRecord != null) {
                    this.pendingRecord.success = false;
                    this.pendingRecord.failReason = "таймаут подтверждения";
                    AutoBuyConfig.cfg().addHistory(this.pendingRecord);
                }
                this.resetPurchase();
            }
        }
    }

    private boolean isEmerald(ChestMenu chestMenu, int var2) {
        ItemStack item = chestMenu.getSlot(var2).getItem();
        if (item.isEmpty()) {
            return false;
        } else {
            String var4 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
            if (var4.equals("minecraft:emerald")) {
                return true;
            } else {
                String var5 = item.getHoverName().getString().toLowerCase(Locale.ROOT);
                return var5.contains("обновить") || var5.contains("refresh");
            }
        }
    }

    private void tickRandomSlot() {
        if (this.randomSlotDelay > 0) {
            this.randomSlotDelay--;
            if (this.randomSlotDelay == 0) {
                this.randomSlot = -1;
                this.randomSlotTicks = 0;
            }
        } else if (RANDOM.nextInt(40) == 0) {
            this.randomSlotDelay = randomBetween(1, 2);
        }
    }

    private void pickRotation() {
        if (mc.player != null) {
            float yRot = mc.player.getYRot();
            float xRot = mc.player.getXRot();
            this.targetYaw = yRot + (RANDOM.nextFloat() * 160.0F - 80.0F);
            this.targetPitch = Mth.clamp(xRot + (RANDOM.nextFloat() * 60.0F - 30.0F), -80.0F, 80.0F);
            this.rotateTicks = randomBetween(1, 10);
            this.rotating = true;
            this.rotSpeed = 8.0F * (0.8F + RANDOM.nextFloat() * 0.4F) * this.speedFactor;
        }
    }

    private void rememberPendingLot(AuctionListing auctionListing, AuctionItemRule auctionItemRule) {
        if (auctionListing != null) {
            int count = Math.max(1, auctionListing.count);
            long totalPrice = auctionListing.totalPrice > 0L ? auctionListing.totalPrice : auctionListing.unitPrice * count;
            String label = auctionListing.name != null && 
                !auctionListing.name.isBlank() ? auctionListing.name : auctionItemRule.displayName;
            this.pendingRecord = new PurchaseHistoryEntry(
                System.currentTimeMillis(), 
                auctionListing.itemId, 
                label, 
                auctionListing.seller, 
                auctionListing.unitPrice, 
                totalPrice, 
                count);
            this.pendingRecord.iconData = auctionItemRule.iconData;
        }
    }

    public void onUpdate() {
        if (mc.player != null && mc.gameMode != null) {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            this.speedTick++;
            if (this.speedTick >= 3) {
                this.speedTick = 0;
                this.speedFactor = 0.9F + RANDOM.nextFloat() * 0.3F;
            }
            if (this.reopenCountdownTicks > 0) {
                this.reopenCountdownTicks--;
                if (this.reopenCountdownTicks == 0 && 
                    !(mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
                    isAuctionScreen(abstractContainerScreen)) && 
                    mc.player != null && 
                    mc.player.connection != null) {
                    this.commandCooldown = 0;
                    mc.player.connection.sendCommand("ah");
                    if (autoBuyConfig.debugMode) {
                        this.message("§e[AutoBuy] Отправлена команда /ah");
                    }
                }
            }
            if (this.globalPause > 0) {
                this.globalPause--;
            } else {
                try {
                    this.parser.tick();
                } catch (Throwable failure) {
                }
                if (autoBuyConfig.autoParse5m && autoBuyConfig.enabled && !this.parser.isActive()) {
                    this.autoParseTimerTicks++;
                    if (this.autoParseTimerTicks >= 6000) {
                        this.autoParseTimerTicks = 0;
                        if (mc.player != null && mc.player.connection != null) {
                            if (autoBuyConfig.debugMode) {
                                mc.player.sendSystemMessage(Component.literal("§e[AutoBuy] 5 минут прошло: запуск авто-парсинга цен..."));
                            }
                            this.parser.start(true);
                        }
                    }
                } else if (!autoBuyConfig.enabled && !this.parser.isActive()) {
                    this.autoParseTimerTicks = 0;
                }
                boolean var13 = autoBuyConfig.server != null && 
                    (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
                    autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
                if (autoBuyConfig.anarchySwitch && autoBuyConfig.enabled && var13 && !this.parser.isActive()) {
                    if (this.anarchyReopenTicks > 0) {
                        this.anarchyReopenTicks--;
                        if (this.anarchyReopenTicks == 0 && mc.player != null && mc.player.connection != null) {
                            mc.player.connection.sendCommand("ah");
                            this.message("§a[AutoBuy] Анархия сменена! Открываю /ah.");
                        }
                        return;
                    }
                    this.anarchyTimerTicks++;
                    if (this.anarchyTimerTicks >= 8400) {
                        this.anarchyTimerTicks = 0;
                        int var14 = 210 + RANDOM.nextInt(16);
                        if (mc.player != null && mc.player.connection != null) {
                            this.closeScreen();
                            mc.player.connection.sendCommand("an" + var14);
                            this.message("§e[AutoBuy] Смена анархии -> /an" + var14 + ". Открытие /ah через 10 сек...");
                            this.anarchyReopenTicks = 200;
                            return;
                        }
                    }
                } else if (!autoBuyConfig.enabled) {
                    this.anarchyTimerTicks = 0;
                    this.anarchyReopenTicks = 0;
                }
                boolean var15 = autoBuyConfig.humanizer && (autoBuyConfig.enabled || this.parser.isActive() && var13);
                if (var15) {
                    if (!this.humanizerStarted) {
                        this.idleTicks = randomBetween(2, 20);
                        this.rotSpeed = 8.0F * (0.9F + RANDOM.nextFloat() * 0.2F) * this.speedFactor;
                        this.humanizerStarted = true;
                    }
                    this.humanizer();
                } else if (this.humanizerStarted) {
                    this.rotating = false;
                    this.targetYaw = Float.NaN;
                    this.targetPitch = Float.NaN;
                    this.humanizerStarted = false;
                }
                if (!this.parser.isActive() && autoBuyConfig.enabled) {
                    if (this.actionCooldown > 0) {
                        this.actionCooldown--;
                    } else {
                        if (autoBuyConfig.autoPay && (autoBuyConfig.turbo || RANDOM.nextInt(2) == 0)) {
                            try {
                                this.autoPay.tick();
                            } catch (Throwable failure2) {
                            }
                        }
                        try {
                            if (autoBuyConfig.turbo || RANDOM.nextInt(2) == 0) {
                                this.relist.tick();
                            }
                        } catch (Throwable failure3) {
                        }
                        if (!this.relist.isActive()) {
                            try {
                                if (autoBuyConfig.turbo || RANDOM.nextInt(2) == 0) {
                                    this.seller.tick();
                                }
                            } catch (Throwable failure4) {
                            }
                            if (!this.seller.isActive()) {
                                try {
                                    this.tickRelistSchedule();
                                } catch (Throwable failure5) {
                                }
                                try {
                                    this.tickBuy();
                                } catch (Throwable failure6) {
                                }
                                try {
                                    this.tickConfirm();
                                } catch (Throwable failure7) {
                                }
                                try {
                                    this.tickRefresh();
                                } catch (Throwable failure8) {
                                }
                                try {
                                    this.tickEmeraldWatchdog();
                                } catch (Throwable failure9) {
                                }
                                this.tickRandomSlot();
                            }
                        }
                    }
                }
            }
        }
    }

    private int findCancelButton(ChestMenu chestMenu) {
        int var2 = chestMenu.getRowCount() * 9;
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        boolean var4 = autoBuyConfig.server != null && 
            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
        if (chestMenu.getRowCount() >= 3 && var2 > 15 && isCancelButton(chestMenu, 15)) {
            return 15;
        } else {
            for (int index = 0; index < var2; index++) {
                if (isCancelButton(chestMenu, index)) {
                    return index;
                }
            }
            if (15 < var2 && isCancelButton(chestMenu, 15)) {
                return 15;
            } else {
                return var4 && chestMenu.getRowCount() <= 2 && var2 > 7 ? 7 : -1;
            }
        }
    }

    private long hash(ChestMenu chestMenu, int var2) {
        long var3 = 1L;
        for (int index = 0; index < var2; index++) {
            ItemStack item = chestMenu.getSlot(index).getItem();
            var3 = var3 * 31L + (item.isEmpty() ? 0L : BuiltInRegistries.ITEM.getId(item.getItem()) * 113L + item.getCount());
        }
        return var3;
    }

    public void init() {
        AutoBuyConfig.load();
        try {
            EventBus.subscribe(this);
        } catch (Throwable failure) {
        }
    }

    private int findItemSlot(ChestMenu chestMenu, int var2, int var3, String var4) {
        ArrayList<Integer> list = new ArrayList();
        for (int index = var2; index < var3; index++) {
            list.add(index);
        }
        if (RANDOM.nextInt(2) == 0) {
            Collections.shuffle(list, RANDOM);
        }
        for (int var7 : list) {
            ItemStack item = chestMenu.getSlot(var7).getItem();
            if (!item.isEmpty()) {
                String var9 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                if (var9.equals(var4)) {
                    return var7;
                }
            }
        }
        return -1;
    }

    private int countInInventory(String var1) {
        if (mc.player != null && var1 != null) {
            Inventory inventory = mc.player.getInventory();
            int var3 = 0;
            int containerSize = inventory.getContainerSize();
            int var5 = AutoBuyConfig.cfg().turbo ? 0 : RANDOM.nextInt(Math.max(1, containerSize / 2));
            for (int index = var5; index < containerSize; index++) {
                ItemStack item = inventory.getItem(index);
                if (!item.isEmpty() && BuiltInRegistries.ITEM.getKey(item.getItem()).toString().equals(var1)) {
                    var3 += item.getCount();
                }
            }
            for (int index2 = 0; index2 < var5; index2++) {
                ItemStack item2 = inventory.getItem(index2);
                if (!item2.isEmpty() && BuiltInRegistries.ITEM.getKey(item2.getItem()).toString().equals(var1)) {
                    var3 += item2.getCount();
                }
            }
            return var3;
        } else {
            return 0;
        }
    }

    public static boolean isConfirmScreen(AbstractContainerScreen<?> abstractContainerScreen) {
        if (abstractContainerScreen == null) {
            return false;
        } else {
            String string = abstractContainerScreen.getTitle().getString();
            String var2 = AuctionText.stripFormatting(string).toLowerCase(Locale.ROOT);
            String var3 = AuctionText.normalize(string);
            if (!var2.contains("покупк") && 
                !var2.contains("подтвержд") && 
                !var2.contains("confirm") && 
                !var2.contains("купить") && 
                !var2.contains("подозрительн") && 
                !var3.contains("подозрительн") && 
                !var3.contains("покупк") && 
                !var3.contains("подтвержд") && 
                !var3.contains("confirm") && 
                !var3.contains("купить")) {
                if (abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu && chestMenu.getRowCount() <= 4) {
                    boolean var9 = false;
                    boolean var6 = false;
                    int var7 = chestMenu.getRowCount() * 9;
                    for (int index = 0; index < var7; index++) {
                        if (isConfirmButton(chestMenu, index)) {
                            var9 = true;
                        }
                        if (isCancelButton(chestMenu, index)) {
                            var6 = true;
                        }
                    }
                    return var9 && var6;
                } else {
                    return false;
                }
            } else {
                return true;
            }
        }
    }

    private void clickRefresh(ChestMenu chestMenu, int var2, int var3) {
        if (mc.player != null) {
            if (chestMenu.getCarried().isEmpty() || this.isCarryingEmerald(chestMenu)) {
                long lastRefreshClickMs = System.currentTimeMillis();
                if (lastRefreshClickMs - this.lastRefreshClickMs >= this.refreshGapMs(AutoBuyConfig.cfg())) {
                    if (this.refreshCooldown <= 0) {
                        int var6 = var3 * 9;
                        int var7 = -1;
                        int var8 = AutoBuyConfig.cfg().refreshSlot;
                        if (var8 >= 0 && var8 < var6) {
                            ItemStack item = chestMenu.getSlot(var8).getItem();
                            if (!item.isEmpty()) {
                                String var10 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                                if (var10.equals("minecraft:emerald")) {
                                    var7 = var8;
                                }
                            }
                        }
                        if (var7 < 0) {
                            var7 = AutoBuyConfig.cfg().turbo ? this.findRefreshSlot(chestMenu, var3) : this.findItemSlot(chestMenu, (var3 - 1) * 9, var6, "minecraft:emerald");
                        }
                        if (var7 >= 0) {
                            this.lastRefreshClickMs = lastRefreshClickMs;
                            this.click(var2, var7);
                            this.refreshCooldown = this.refreshDelay(AutoBuyConfig.cfg());
                            this.lastPageHash = 0L;
                            this.samePageTicks = 0;
                        }
                    }
                }
            }
        }
    }

    private int commandDelay(AutoBuyConfig autoBuyConfig) {
        int var2 = autoBuyConfig.delayMsForStage(1.0F, 200, 1150);
        return Math.max(1, this.toTicks(var2 + RANDOM.nextInt(60)));
    }

    private long refreshGapMs(AutoBuyConfig autoBuyConfig) {
        long var2 = autoBuyConfig.turbo ? 160L : 220L;
        return Math.max(var2, (long) autoBuyConfig.minRefreshDelayMs);
    }

    private static boolean isConfirmButton(ChestMenu chestMenu, int slot) {
        ItemStack item = chestMenu.getSlot(slot).getItem();
        if (item.isEmpty()) {
            return false;
        } else {
            AuctionListing auctionListing = AuctionListingParser.parse(slot, item);
            if (auctionListing != null && !auctionListing.barrier) {
                return false;
            } else {
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null) {
                    for (Component text : itemLore.lines()) {
                        String var7 = AuctionText.stripFormatting(text.getString()).toLowerCase(Locale.ROOT);
                        if (var7.contains("продавец") || var7.contains("seller") || var7.contains("цена:") || var7.contains("стоимость:")) {
                            return false;
                        }
                    }
                }
                String var10 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                if (!var10.contains("lime_") && !var10.contains("green_") && !var10.equals("minecraft:emerald")) {
                    String var11 = AuctionText.stripFormatting(item.getHoverName().getString()).toLowerCase(Locale.ROOT);
                    String var12 = AuctionText.normalize(item.getHoverName().getString());
                    String var8 = var11.replace('y', 'у')
                        .replace('k', 'к')
                        .replace('p', 'р')
                        .replace('c', 'с')
                        .replace('o', 'о')
                        .replace('a', 'а')
                        .replace('e', 'е');
                    String var9 = var12.replace('y', 'у')
                        .replace('k', 'к')
                        .replace('p', 'р')
                        .replace('c', 'с')
                        .replace('o', 'о')
                        .replace('a', 'а')
                        .replace('e', 'е');
                    return var11.contains("купить") || 
                        var11.contains("подтверд") || 
                        var11.contains("confirm") || 
                        var11.contains("соглас") || 
                        var11.contains("да") || 
                        var12.contains("купить") || 
                        var12.contains("подтверд") || 
                        var12.contains("confirm") || 
                        var12.contains("соглас") || 
                        var12.contains("да") || 
                        var8.contains("купить") || 
                        var8.contains("подтверд") || 
                        var9.contains("купить") || 
                        var9.contains("подтверд");
                } else {
                    return true;
                }
            }
        }
    }

    private void tickRefresh() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        if (autoBuyConfig.autoRefresh) {
            long var2 = System.currentTimeMillis();
            if (this.pendingEntry != null && 
                !this.awaitingPurchase && 
                var2 > this.awaitConfirmUntilMs && 
                mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
                !isConfirmScreen(abstractContainerScreen)) {
                this.resetPurchase();
            }
            if (this.pendingEntry != null || this.awaitingPurchase || this.awaitConfirmUntilMs > var2) {
                return;
            }
            if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen2 && 
                isAuctionScreen(abstractContainerScreen2) && 
                abstractContainerScreen2.getMenu() instanceof ChestMenu chestMenu) {
                int var12 = (chestMenu.getRowCount() - 1) * 9;
                long lastPageHash = this.hash(chestMenu, var12);
                this.refreshCheckTick++;
                if (this.refreshCheckTick >= 0) {
                    this.refreshCheckTick = 0;
                    if (lastPageHash != this.lastPageHash) {
                        this.lastPageHash = lastPageHash;
                        this.samePageTicks = 0;
                        if (this.refreshCooldown <= 0) {
                            this.clickRefresh(chestMenu, chestMenu.containerId, chestMenu.getRowCount());
                            this.refreshCooldown = this.refreshDelay(AutoBuyConfig.cfg());
                        }
                    } else {
                        this.samePageTicks++;
                        if (this.samePageTicks >= 1 + RANDOM.nextInt(2) && this.refreshCooldown <= 0) {
                            this.clickRefresh(chestMenu, chestMenu.containerId, chestMenu.getRowCount());
                            this.refreshCooldown = this.refreshDelay(AutoBuyConfig.cfg());
                            this.samePageTicks = 0;
                        }
                    }
                }
            }
        }
    }

    private int buyDelay(AutoBuyConfig autoBuyConfig) {
        int var2 = autoBuyConfig.delayMsForStage(0.18F, 28, 210);
        int var3 = Math.max(0, autoBuyConfig.clickIntervalTicks) * 16;
        int var4 = Math.max(1, this.toTicks((var2 + var3 + RANDOM.nextInt(28)) / 100));
        return Math.max(var4, this.toTicks(autoBuyConfig.minBuyDelayMs));
    }

    private void reopenAuction(long lastReopenMs) {
        this.noEmeraldSince = 0L;
        this.lastReopenMs = lastReopenMs;
        this.resetPurchase();
        this.pendingItemId = null;
        this.pendingMaxPrice = 0L;
        this.pendingMarkers = null;
        this.awaitConfirmUntilMs = 0L;
        this.cachedEmeraldSlot = -1;
        this.cachedConfirmSlot = -1;
        this.lastPageHash = 0L;
        this.samePageTicks = 0;
        this.noScreenTicks = 0;
        this.buyCooldown = 0;
        this.refreshCooldown = 0;
        this.commandCooldown = 0;
        this.closeScreen();
        this.reopenCountdownTicks = 8;
        this.message("§e[AutoBuy] Кнопка обновления отсутствует 3 сек — нажимаю Escape и открываю аукцион заново");
    }

    private boolean strictMatch(AuctionItemRule auctionItemRule, ItemStack stack, AuctionListing auctionListing) {
        if (auctionItemRule == null || auctionListing == null || stack == null || stack.isEmpty()) {
            return false;
        } else if (auctionItemRule.enabled && 
            auctionItemRule.maxUnitPrice > 0L && 
            auctionListing.unitPrice > 0L && 
            auctionListing.unitPrice <= auctionItemRule.maxUnitPrice) {
            AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
            if (autoBuyConfig.minPriceEnabled && autoBuyConfig.minPrice > 0L && auctionListing.unitPrice < autoBuyConfig.minPrice) {
                return false;
            } else if (autoBuyConfig.ignored(auctionListing.seller)) {
                return false;
            } else {
                if (mc.player != null) {
                    String var5 = mc.player.getGameProfile().name();
                    if (var5 != null && auctionListing.seller != null && var5.equalsIgnoreCase(auctionListing.seller)) {
                        return false;
                    }
                }
                AuctionListing forMatch = AuctionListingParser.parseForMatch(stack);
                if (forMatch == null || 
                    !SpecialAuctionItems.matches(auctionItemRule, forMatch) || 
                    !SpecialAuctionItems.matches(auctionItemRule, auctionListing)) {
                    return false;
                } else {
                    return autoBuyConfig.exactName && 
                        auctionItemRule.displayName != null && 
                        !auctionItemRule.displayName.isBlank() ? AuctionText.normalize(auctionItemRule.displayName)
                        .equals(AuctionText.normalize(forMatch.name)) : true;
                }
            }
        } else {
            return false;
        }
    }

    private void click(int var1, int var2, ContainerInput containerInput) {
        if (mc.gameMode != null && mc.player != null) {
            InventoryClickCoordinator.click(
                mc.gameMode, 
                var1, 
                var2, 
                0, 
                containerInput != null ? containerInput : ContainerInput.PICKUP, 
                mc.player);
        }
    }

    private void announcePurchase() {
        if (AutoBuyConfig.cfg().logBuys) {
            String var1 = this.pendingRecord != null ? this.pendingRecord.label : (this.awaitItemId == null ? "?" : this.awaitItemId);
            long var2 = this.pendingRecord != null ? this.pendingRecord.totalPrice : 0L;
            this.message("§a[AutoBuy] Куплено: §f" + var1 + (var2 > 0L ? " §7за §f" + AutoBuyConfig.formatPrice(var2) : ""));
        }
    }

    private void recordBuy(PurchaseHistoryEntry purchaseHistoryEntry) {
        this.buyTimes[this.buyTimeIndex] = System.currentTimeMillis();
        this.buyTimeIndex = (this.buyTimeIndex + 1) % this.buyTimes.length;
        if (purchaseHistoryEntry != null) {
            this.sessionSpent = this.sessionSpent + Math.max(0L, purchaseHistoryEntry.totalPrice);
        }
    }

    private AutoBuyController() {
        this.relist = new AuctionListingCollector();
        this.autoPay = new BalancePoller();
        this.relistCountdown = -1;
        this.unusedCountdown = -1;
        this.resumeFlag = false;
        this.autoParseTimerTicks = 0;
        this.reopenCountdownTicks = 0;
        this.buyCooldown = 0;
        this.lastPageHash = 0L;
        this.samePageTicks = 0;
        this.refreshCooldown = 0;
        this.commandCooldown = 0;
        this.noScreenTicks = 0;
        this.pendingItemId = null;
        this.pendingDisplayName = null;
        this.pendingLoreKeyword = null;
        this.pendingMaxPrice = 0L;
        this.pendingRequireCustom = false;
        this.pendingMarkers = null;
        this.pendingEntry = null;
        this.buyTimes = new long[128];
        this.buyTimeIndex = 0;
        this.sessionSpent = 0L;
        this.lastRejectLog = 0L;
        this.fastQueued = false;
        this.lastBuyClickMs = 0L;
        this.lastRefreshClickMs = 0L;
        this.parsedMenu = null;
        this.parsedStacks = new ItemStack[0];
        this.parsedCounts = new int[0];
        this.parsedLots = new AuctionListing[0];
        this.awaitConfirmUntilMs = 0L;
        this.cachedConfirmSlot = -1;
        this.cachedEmeraldSlot = -1;
        this.lastSortCheckMs = 0L;
        this.noEmeraldSince = 0L;
        this.lastReopenMs = 0L;
        this.confirmDelay = 0;
        this.confirmScreenTicks = 0;
        this.confirmClicked = false;
        this.awaitingPurchase = false;
        this.awaitItemId = null;
        this.awaitCountBefore = 0;
        this.awaitTicks = 0;
        this.pendingRecord = null;
        this.targetYaw = Float.NaN;
        this.targetPitch = Float.NaN;
        this.rotateTicks = 0;
        this.idleTicks = 0;
        this.rotating = false;
        this.humanizerStarted = false;
        this.rotSpeed = 8.0F;
        this.actionCooldown = 0;
        this.randomSlot = -1;
        this.randomSlotTicks = 0;
        this.randomSlotDelay = 0;
        this.globalPause = 0;
        this.speedFactor = 1.0F;
        this.speedTick = 0;
        this.refreshCheckTick = 0;
        this.anarchyTimerTicks = 0;
        this.anarchyReopenTicks = 0;
    }

    private int toTicks(int var1) {
        return (int) Math.ceil(Math.max(0, var1) / 50.0);
    }

    public long getSessionSpent() {
        return this.sessionSpent;
    }

    private void closeScreen() {
        if (mc.gui.screen() != null) {
            try {
                mc.gui.screen().onClose();
            } catch (Throwable failure) {
            }
        }
        if (mc.player != null) {
            try {
                mc.player.closeContainer();
            } catch (Throwable failure2) {
            }
        }
        if (mc.gui != null) {
            mc.gui.setScreen(null);
        }
        mc.setScreenAndShow(null);
    }

    private void cancel(ChestMenu chestMenu, int var2) {
        this.confirmDelay = this.confirmDelayTicks(AutoBuyConfig.cfg());
        this.clickCancel(chestMenu, var2);
    }

    private void tickEmeraldWatchdog() {
        if (this.awaitingPurchase) {
            this.noEmeraldSince = 0L;
        } else if (!(mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            isAuctionScreen(abstractContainerScreen) && 
            !isConfirmScreen(abstractContainerScreen))) {
            this.noEmeraldSince = 0L;
        } else if (!(abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu)) {
            this.noEmeraldSince = 0L;
        } else if (this.findRefreshSlot(chestMenu, chestMenu.getRowCount()) < 0 && !this.isCarryingEmerald(chestMenu)) {
            long noEmeraldSince = System.currentTimeMillis();
            if (noEmeraldSince - this.lastRefreshClickMs < 500L) {
                this.noEmeraldSince = 0L;
            } else if (this.noEmeraldSince == 0L) {
                this.noEmeraldSince = noEmeraldSince;
            } else if (noEmeraldSince - this.noEmeraldSince >= 3000L) {
                if (noEmeraldSince - this.lastReopenMs >= 3500L) {
                    this.reopenAuction(noEmeraldSince);
                }
            }
        } else {
            this.noEmeraldSince = 0L;
        }
    }

    public void forceRefresh() {
        this.refreshCooldown = 0;
        this.lastPageHash = 0L;
        this.samePageTicks = 999;
        this.refreshCheckTick = 999;
        if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            isAuctionScreen(abstractContainerScreen) && 
            abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu) {
            this.clickRefresh(chestMenu, chestMenu.containerId, chestMenu.getRowCount());
        }
    }

    private void handleConfirmScreen(AutoBuyConfig autoBuyConfig, AbstractContainerScreen<?> abstractContainerScreen, boolean var3) {
        if (abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu) {
            this.confirmScreenTicks++;
            int var27 = chestMenu.containerId;
            int confirmButton = this.findConfirmButton(chestMenu);
            if (confirmButton >= 0) {
                AuctionListing confirmLot = this.findConfirmLot(chestMenu);
                if (confirmLot != null) {
                    if (this.pendingEntry != null && !SpecialAuctionItems.matches(this.pendingEntry, confirmLot)) {
                        if (this.confirmScreenTicks >= 5) {
                            this.reject("отмена: предмет в окне («" + lotLabel(confirmLot) + "») не совпадает с правилом («" + this.pendingEntry.label() + "»)");
                            this.cancel(chestMenu, var27);
                            this.resetPurchase();
                        }
                    } else {
                        if (this.pendingEntry == null && this.pendingMaxPrice <= 0L) {
                            for (AuctionItemRule pendingEntry : autoBuyConfig.entries) {
                                if (pendingEntry.enabled && 
                                    pendingEntry.maxUnitPrice > 0L && 
                                    SpecialAuctionItems.matches(pendingEntry, confirmLot)) {
                                    this.pendingEntry = pendingEntry;
                                    this.pendingMaxPrice = pendingEntry.maxUnitPrice;
                                    this.pendingItemId = confirmLot.itemId;
                                    this.pendingDisplayName = pendingEntry.displayName;
                                    this.pendingLoreKeyword = pendingEntry.loreKeyword;
                                    this.pendingRequireCustom = pendingEntry.requireCustom;
                                    this.pendingMarkers = pendingEntry.resolveMarkers();
                                    break;
                                }
                            }
                            if (this.pendingEntry == null) {
                                if (System.currentTimeMillis() - this.lastBuyClickMs < 3000L) {
                                    this.cancel(chestMenu, var27);
                                    this.resetPurchase();
                                    return;
                                }
                                return;
                            }
                        }
                        boolean var28 = autoBuyConfig.server != null && 
                            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
                            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
                        if (var28 && 
                            SpecialAuctionItems.requiresOriginalMarker(this.pendingEntry, confirmLot) && 
                            !SpecialAuctionItems.hasOriginalItemMarker(confirmLot.lore)) {
                            this.reject("отмена: «" + lotLabel(confirmLot) + "» не содержит «Оригинальный предмет» (защита от скама)");
                            this.message("§c[AutoBuy] Покупка отменена: предмет не содержит «Оригинальный предмет»! Защита от скама.");
                            this.cancel(chestMenu, var27);
                            this.resetPurchase();
                        } else if (SpecialAuctionItems.isTntCannon(this.pendingEntry, confirmLot) && 
                            !SpecialAuctionItems.hasTntCannonLore(confirmLot.lore)) {
                            this.reject("отмена: «" + lotLabel(confirmLot) + "» не содержит описание ТНТ-Пушки (защита от скама на наковальне)");
                            this.message("§c[AutoBuy] Покупка отменена: фейковая Тнт-Пушка с наковальни! Защита от скама.");
                            this.cancel(chestMenu, var27);
                            this.resetPurchase();
                        } else {
                            ItemStack item = chestMenu.getSlot(confirmButton).getItem();
                            String var10 = AuctionText.stripFormatting(item.getHoverName().getString());
                            StringBuilder textBuilder = new StringBuilder(var10);
                            ItemLore itemLore = item.get(DataComponents.LORE);
                            if (itemLore != null) {
                                for (Component text : itemLore.lines()) {
                                    textBuilder.append(' ').append(AuctionText.stripFormatting(text.getString()));
                                }
                            }
                            long var30 = AuctionListingParser.number(Pattern.compile("(?iu)(?:цена|стоимость|купить|\\$)\\s*[:\\s]*[\\$€₽₴]?\\s*([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]*)"), textBuilder.toString());
                            if (var30 <= 0L) {
                                var30 = AuctionListingParser.number(Pattern.compile("(?iu)([0-9][0-9,\\.\\s\\u00A0\\u202F\\u2007\\u2009]+)\\s*\\$"), textBuilder.toString());
                            }
                            long var15 = this.pendingMaxPrice;
                            if (var15 <= 0L && confirmLot != null) {
                                for (AuctionItemRule pendingEntry2 : autoBuyConfig.entries) {
                                    if (pendingEntry2.enabled && 
                                        pendingEntry2.maxUnitPrice > 0L && 
                                        SpecialAuctionItems.matches(pendingEntry2, confirmLot)) {
                                        var15 = pendingEntry2.maxUnitPrice;
                                        this.pendingEntry = pendingEntry2;
                                        this.pendingItemId = confirmLot.itemId;
                                        this.pendingRequireCustom = pendingEntry2.requireCustom;
                                        this.pendingMarkers = pendingEntry2.resolveMarkers();
                                        break;
                                    }
                                }
                            }
                            if (var15 > 0L) {
                                if (var30 > 0L && confirmLot.count > 0) {
                                    long var31 = var30 / confirmLot.count;
                                    if (var31 > var15) {
                                        this.reject("отмена покупки: цена на кнопке " + AutoBuyConfig.formatPrice(var31) + " > " + AutoBuyConfig.formatPrice(var15));
                                        this.cancel(chestMenu, var27);
                                        this.resetPurchase();
                                        return;
                                    }
                                }
                                if (!this.withinLimits(autoBuyConfig, confirmLot)) {
                                    this.cancel(chestMenu, var27);
                                    this.resetPurchase();
                                    return;
                                }
                                if (this.confirmScreenTicks > 60) {
                                    this.reject("таймаут окна подтверждения (>3 сек)");
                                    this.cancel(chestMenu, var27);
                                    this.resetPurchase();
                                    return;
                                }
                                int var32 = autoBuyConfig.turbo ? 1 : Math.max(2, this.confirmDelayTicks(autoBuyConfig));
                                if (this.confirmScreenTicks < var32) {
                                    return;
                                }
                                if (!this.confirmClicked || this.confirmScreenTicks % 2 == 0) {
                                    this.confirmClicked = true;
                                    ContainerInput containerInput = var28 ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
                                    if (!this.awaitingPurchase) {
                                        String awaitItemId = confirmLot.itemId != null ? confirmLot.itemId : this.pendingItemId;
                                        this.awaitItemId = awaitItemId;
                                        this.awaitCountBefore = awaitItemId != null ? this.countInInventory(awaitItemId) : 0;
                                        this.awaitTicks = 20 + RANDOM.nextInt(5);
                                        long pricePerUnit = confirmLot.unitPrice > 0L ? confirmLot.unitPrice : var15;
                                        int count = confirmLot.count > 0 ? confirmLot.count : 1;
                                        long totalPrice = var30 > 0L ? var30 : pricePerUnit * count;
                                        String label = confirmLot.name != null && 
                                            !confirmLot.name.isBlank() ? confirmLot.name : (this.pendingDisplayName != null ? this.pendingDisplayName : awaitItemId);
                                        String seller = confirmLot.seller != null ? confirmLot.seller : "";
                                        if (this.pendingRecord == null) {
                                            this.pendingRecord = new PurchaseHistoryEntry(
                                                System.currentTimeMillis(), 
                                                awaitItemId, 
                                                label, 
                                                seller, 
                                                pricePerUnit, 
                                                totalPrice, 
                                                count);
                                        } else {
                                            this.pendingRecord.itemId = awaitItemId;
                                            this.pendingRecord.label = label;
                                            this.pendingRecord.seller = seller;
                                            this.pendingRecord.pricePerUnit = pricePerUnit;
                                            this.pendingRecord.totalPrice = totalPrice;
                                            this.pendingRecord.count = count;
                                        }
                                        if (this.pendingEntry != null) {
                                            this.pendingRecord.iconData = this.pendingEntry.iconData;
                                        }
                                        this.awaitingPurchase = true;
                                    }
                                    this.click(var27, confirmButton, containerInput);
                                    if (var28 && confirmButton != 1 && chestMenu.getRowCount() <= 2) {
                                        this.click(var27, 1, ContainerInput.QUICK_MOVE);
                                    }
                                }
                            } else {
                                this.cancel(chestMenu, var27);
                                this.resetPurchase();
                            }
                        }
                    }
                }
            }
        }
    }

    private int findRefreshSlot(ChestMenu chestMenu, int var2) {
        int var3 = var2 * 9;
        int var4 = this.cachedEmeraldSlot;
        if (var4 >= 0 && var4 < var3 && this.isEmerald(chestMenu, var4)) {
            return var4;
        } else {
            int cachedEmeraldSlot = AutoBuyConfig.cfg().refreshSlot;
            if (cachedEmeraldSlot >= 0 && cachedEmeraldSlot < var3 && this.isEmerald(chestMenu, cachedEmeraldSlot)) {
                this.cachedEmeraldSlot = cachedEmeraldSlot;
                return cachedEmeraldSlot;
            } else {
                for (int cachedEmeraldSlot2 = (var2 - 1) * 9; cachedEmeraldSlot2 < var3; cachedEmeraldSlot2++) {
                    if (this.isEmerald(chestMenu, cachedEmeraldSlot2)) {
                        this.cachedEmeraldSlot = cachedEmeraldSlot2;
                        return cachedEmeraldSlot2;
                    }
                }
                return var4 >= 0 && var4 < var3 && System.currentTimeMillis() - this.lastRefreshClickMs < 400L ? var4 : -1;
            }
        }
    }

    private int confirmDelayTicks(AutoBuyConfig autoBuyConfig) {
        int var2 = autoBuyConfig.delayMsForStage(0.7F, 10, 130);
        return Math.max(0, this.toTicks((var2 + RANDOM.nextInt(18)) / 100));
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && event.getPacket() != null) {
            this.onPacket(event.getPacket());
        }
    }

    private void openAuction() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        if (this.commandCooldown <= 0 && mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("ah");
            this.commandCooldown = this.commandDelay(autoBuyConfig);
        }
    }

    private AuctionListing findConfirmLot(ChestMenu chestMenu) {
        int var2 = chestMenu.getRowCount() * 9;
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        boolean var4 = autoBuyConfig.server != null && 
            (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
            autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
        AuctionItemRule auctionItemRule = this.pendingEntry;
        int slot = var4 ? 4 : 13;
        if (var2 > slot) {
            ItemStack item = chestMenu.getSlot(slot).getItem();
            if (!item.isEmpty() && 
                !isConfirmButton(chestMenu, slot) && 
                !isCancelButton(chestMenu, slot) && 
                !isIgnoredConfirmItem(item, auctionItemRule)) {
                AuctionListing auctionListing = AuctionListingParser.parse(slot, item);
                if (auctionListing != null && !auctionListing.barrier) {
                    return auctionListing;
                }
                AuctionListing forMatch = AuctionListingParser.parseForMatch(item);
                if (forMatch != null) {
                    return forMatch.withSlotAndPrice(slot, this.pendingMaxPrice > 0L ? this.pendingMaxPrice : 1L);
                }
            }
        }
        if (auctionItemRule != null) {
            for (int index = 0; index < var2; index++) {
                if (index != slot && !isConfirmButton(chestMenu, index) && !isCancelButton(chestMenu, index)) {
                    ItemStack item2 = chestMenu.getSlot(index).getItem();
                    if (!isIgnoredConfirmItem(item2, auctionItemRule)) {
                        AuctionListing auctionListing2 = AuctionListingParser.parse(index, item2);
                        if (auctionListing2 != null && 
                            !auctionListing2.barrier && 
                            SpecialAuctionItems.matches(auctionItemRule, auctionListing2)) {
                            return auctionListing2;
                        }
                        AuctionListing forMatch2 = AuctionListingParser.parseForMatch(item2);
                        if (forMatch2 != null) {
                            AuctionListing auctionListing3 = forMatch2.withSlotAndPrice(index, this.pendingMaxPrice > 0L ? this.pendingMaxPrice : 1L);
                            if (SpecialAuctionItems.matches(auctionItemRule, auctionListing3)) {
                                return auctionListing3;
                            }
                        }
                    }
                }
            }
        }
        for (int index2 = 0; index2 < var2; index2++) {
            if (!isConfirmButton(chestMenu, index2) && !isCancelButton(chestMenu, index2)) {
                ItemStack item3 = chestMenu.getSlot(index2).getItem();
                if (!isIgnoredConfirmItem(item3, auctionItemRule)) {
                    AuctionListing auctionListing4 = AuctionListingParser.parse(index2, item3);
                    if (auctionListing4 != null && !auctionListing4.barrier) {
                        return auctionListing4;
                    }
                    AuctionListing forMatch3 = AuctionListingParser.parseForMatch(item3);
                    if (forMatch3 != null) {
                        return forMatch3.withSlotAndPrice(index2, this.pendingMaxPrice > 0L ? this.pendingMaxPrice : 1L);
                    }
                }
            }
        }
        return null;
    }

    private int buysWithin(long var1, long var3) {
        int var5 = 0;
        for (long var9 : this.buyTimes) {
            if (var9 > 0L && var1 - var9 <= var3) {
                var5++;
            }
        }
        return var5;
    }

    private static Long parseBalance(String var0) {
        Matcher matcher = BALANCE.matcher(var0);
        if (!matcher.find()) {
            return null;
        } else {
            String var2 = matcher.group(1).replaceAll("[\\s\\u00A0]+", "");
            int var3 = var2.indexOf(46);
            int var4 = var2.indexOf(44);
            int var5 = var3 < 0 ? var4 : (var4 < 0 ? var3 : Math.min(var3, var4));
            if (var5 >= 0) {
                var2 = var2.substring(0, var5);
            }
            String var7 = var2.replaceAll("\\D", "");
            if (var7.isEmpty()) {
                return null;
            } else {
                try {
                    return Long.parseLong(var7);
                } catch (NumberFormatException failure) {
                    return null;
                }
            }
        }
    }

    private void resetPurchase() {
        this.pendingEntry = null;
        this.pendingItemId = null;
        this.pendingDisplayName = null;
        this.pendingLoreKeyword = null;
        this.pendingMaxPrice = 0L;
        this.pendingMarkers = null;
        this.awaitingPurchase = false;
        this.awaitItemId = null;
        this.awaitCountBefore = 0;
        this.awaitTicks = 0;
        this.pendingRecord = null;
        this.confirmScreenTicks = 0;
        this.confirmClicked = false;
        this.buyCooldown = Math.max(this.buyCooldown, this.buyDelay(AutoBuyConfig.cfg()));
    }

    private void tickBuy() {
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        if (this.buyCooldown > 0) {
            this.buyCooldown--;
        }
        if (this.refreshCooldown > 0) {
            this.refreshCooldown--;
        }
        if (this.commandCooldown > 0) {
            this.commandCooldown--;
        }
        if (!autoBuyConfig.turbo && RANDOM.nextInt(20) == 0) {
            this.globalPause = randomBetween(1, 3);
        } else if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
            this.noScreenTicks = 0;
            if (isConfirmScreen(abstractContainerScreen)) {
                this.awaitConfirmUntilMs = 0L;
                this.handleConfirmScreen(autoBuyConfig, abstractContainerScreen, false);
            } else {
                this.confirmScreenTicks = 0;
                this.confirmClicked = false;
                if (isAuctionScreen(abstractContainerScreen)) {
                    if (this.pendingEntry != null && !this.awaitingPurchase && System.currentTimeMillis() > this.awaitConfirmUntilMs) {
                        this.resetPurchase();
                    }
                    if (!(abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu)) {
                        return;
                    }
                    int var12 = chestMenu.containerId;
                    int rowCount = chestMenu.getRowCount();
                    int var7 = (rowCount - 1) * 9;
                    if (System.currentTimeMillis() - this.lastSortCheckMs >= 500L) {
                        this.lastSortCheckMs = System.currentTimeMillis();
                        if (this.fixSortMode(chestMenu, var12)) {
                            return;
                        }
                    }
                    if (this.pendingEntry != null || this.awaitingPurchase || this.awaitConfirmUntilMs > System.currentTimeMillis()) {
                        return;
                    }
                    if (this.buyCooldown <= 0) {
                        Target target = this.scanTarget(autoBuyConfig, chestMenu, var7);
                        if (target != null) {
                            AuctionListing auctionListing = target.lot;
                            AuctionItemRule pendingEntry = target.entry;
                            if (!this.withinLimits(autoBuyConfig, auctionListing)) {
                                return;
                            }
                            this.pendingEntry = pendingEntry;
                            this.pendingItemId = auctionListing.itemId;
                            this.pendingDisplayName = pendingEntry.displayName;
                            this.pendingLoreKeyword = pendingEntry.loreKeyword;
                            this.pendingMaxPrice = pendingEntry.maxUnitPrice;
                            this.pendingRequireCustom = pendingEntry.requireCustom;
                            this.pendingMarkers = pendingEntry.resolveMarkers();
                            this.rememberPendingLot(auctionListing, pendingEntry);
                            this.buyCooldown = Math.max(this.buyDelay(autoBuyConfig), 10);
                            this.reject("клик по «" + lotLabel(auctionListing) + "» за " + auctionListing.unitPrice + " (правило: " + pendingEntry.label() + ")");
                            this.lastBuyClickMs = System.currentTimeMillis();
                            this.awaitConfirmUntilMs = this.lastBuyClickMs + 1500L;
                            boolean var11 = autoBuyConfig.server != null && 
                                (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
                                autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
                            this.click(var12, auctionListing.slot, var11 ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP);
                        }
                    }
                }
            }
        } else {
            this.samePageTicks = 0;
            this.lastPageHash = 0L;
            this.noScreenTicks++;
            if (this.pendingEntry != null && !this.awaitingPurchase && System.currentTimeMillis() > this.awaitConfirmUntilMs) {
                this.resetPurchase();
            }
            if (this.noScreenTicks > 20) {
                this.openAuction();
                this.noScreenTicks = 0;
            }
        }
    }

    private void fastBuy(AutoBuyConfig autoBuyConfig, AbstractContainerScreen<?> abstractContainerScreen) {
        if (abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu) {
            int rowCount = chestMenu.getRowCount();
            int var5 = (rowCount - 1) * 9;
            long lastSortCheckMs = System.currentTimeMillis();
            if (this.pendingEntry != null && !this.awaitingPurchase && lastSortCheckMs > this.awaitConfirmUntilMs) {
                this.resetPurchase();
            }
            if (lastSortCheckMs - this.lastSortCheckMs >= 500L) {
                this.lastSortCheckMs = lastSortCheckMs;
                if (this.fixSortMode(chestMenu, chestMenu.containerId)) {
                    return;
                }
            }
            boolean var8 = this.awaitConfirmUntilMs > lastSortCheckMs || this.pendingEntry != null || this.awaitingPurchase;
            if (!var8 && lastSortCheckMs - this.lastBuyClickMs >= autoBuyConfig.minBuyDelayMs && this.buyCooldown <= 0) {
                Target target = this.scanTarget(autoBuyConfig, chestMenu, var5);
                if (target != null) {
                    if (!this.withinLimits(autoBuyConfig, target.lot)) {
                        return;
                    }
                    this.pendingEntry = target.entry;
                    this.pendingItemId = target.lot.itemId;
                    this.pendingDisplayName = target.entry.displayName;
                    this.pendingLoreKeyword = target.entry.loreKeyword;
                    this.pendingMaxPrice = target.entry.maxUnitPrice;
                    this.pendingRequireCustom = target.entry.requireCustom;
                    this.pendingMarkers = target.entry.resolveMarkers();
                    this.rememberPendingLot(target.lot, target.entry);
                    this.lastBuyClickMs = lastSortCheckMs;
                    this.awaitConfirmUntilMs = lastSortCheckMs + 1500L;
                    this.buyCooldown = Math.max(this.buyDelay(autoBuyConfig), 10);
                    this.lastPageHash = this.hash(chestMenu, var5);
                    this.reject("клик по «" + lotLabel(target.lot) + "» за " + target.lot.unitPrice + " (правило: " + target.entry.label() + ")");
                    boolean var10 = autoBuyConfig.server != null && 
                        (autoBuyConfig.server.equalsIgnoreCase("FunTime") || 
                        autoBuyConfig.server.equalsIgnoreCase("SpookyTime"));
                    this.click(chestMenu.containerId, target.lot.slot, var10 ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP);
                    return;
                }
            }
            if (autoBuyConfig.autoRefresh && 
                !var8 && 
                this.pendingEntry == null && 
                !this.awaitingPurchase && 
                chestMenu.getCarried()
                .isEmpty() && 
                lastSortCheckMs - this.lastRefreshClickMs >= this.refreshGapMs(autoBuyConfig) && 
                this.refreshCooldown <= 0) {
                int refreshSlot = this.findRefreshSlot(chestMenu, rowCount);
                if (refreshSlot >= 0) {
                    this.lastRefreshClickMs = lastSortCheckMs;
                    this.lastPageHash = 0L;
                    this.samePageTicks = 0;
                    this.refreshCooldown = this.refreshDelay(autoBuyConfig);
                    this.click(chestMenu.containerId, refreshSlot);
                }
            }
        }
    }

    static final class Target {

        private final AuctionItemRule entry;

        private final AuctionListing lot;

        private Target(AuctionListing lot, AuctionItemRule entry) {
            this.lot = lot;
            this.entry = entry;
        }
    }
}
