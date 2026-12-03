package klodovka.klaifmvp.autobuy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

public class AuctionPriceScanner {

    private int timeout;

    private long bestPrice;

    private long pageHash;

    private static final Minecraft mc = Minecraft.getInstance();

    private int stableCount;

    private int index;

    private State state = State.IDLE;

    private int delay;

    private static final int POST_SORT_CLICKS = 2;

    private long lastHash;

    private int dbgScanned;

    private int sortClicks;

    private AuctionSort pendingSortMode;

    private String pageIndicator;

    private boolean sortConfirmed;

    private int page;

    private AuctionSort targetSort;

    private static final int MAX_PAGES = 25;

    private String status;

    private int retryCount;

    private String lastTitle;

    private int dbgMatched;

    private static final int STABLE_TICKS = 2;

    private static final int SCAN_TICKS = 10;

    private List<AuctionItemRule> queue = new ArrayList<>();

    private static final int MAX_MODE_SWITCHES = 2;

    private static final int PRE_SORT_CLICKS = 6;

    private boolean resumeAutoBuyOnFinish;

    private int modeSwitchClicks;

    private int lastContainerId;

    private long hash(ChestMenu chestMenu, int var2) {
        long var3 = 1L;
        for (int index = 0; index < var2; index++) {
            ItemStack item = chestMenu.getSlot(index).getItem();
            if (item.isEmpty()) {
                var3 *= 31L;
            } else {
                var3 = var3 * 31L + BuiltInRegistries.ITEM.getId(item.getItem()) * 113L + item.getCount();
                var3 = var3 * 31L + item.getDamageValue();
                var3 = var3 * 31L + item.getHoverName().getString().hashCode();
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null && !itemLore.lines().isEmpty()) {
                    for (Component text : itemLore.lines()) {
                        var3 = var3 * 31L + text.getString().hashCode();
                    }
                }
            }
        }
        return var3;
    }

    private void click(int var1, int var2) {
        if (mc.gameMode != null && mc.player != null) {
            InventoryClickCoordinator.click(mc.gameMode, var1, var2, 0, ContainerInput.PICKUP, mc.player);
        }
    }

    private void done() {
        if (AutoBuyConfig.cfg().debugMode) {
            this.message("§a[AutoBuy] Парсинг окончен");
        }
        boolean var1 = this.resumeAutoBuyOnFinish;
        this.resumeAutoBuyOnFinish = false;
        AutoBuyConfig.save();
        this.stop();
        if (var1) {
            AutoBuyConfig.cfg().enabled = true;
            AutoBuyConfig.save();
            this.message("§a[AutoBuy] Цены обновлены! AutoBuy автоматически возобновлён.");
        }
    }

    private static int findModeButton(ChestMenu chestMenu) {
        if (chestMenu == null) {
            return -1;
        } else {
            int var1 = chestMenu.getRowCount() * 9;
            for (int index = 0; index < var1; index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    StringBuilder textBuilder = new StringBuilder(AuctionText.stripFormatting(item.getHoverName().getString()));
                    ItemLore itemLore = item.get(DataComponents.LORE);
                    if (itemLore != null) {
                        for (Component text : itemLore.lines()) {
                            textBuilder.append(' ').append(AuctionText.stripFormatting(text.getString()));
                        }
                    }
                    if (AuctionText.normalize(textBuilder.toString()).contains("чтобы выбрать режим")) {
                        return index;
                    }
                }
            }
            return -1;
        }
    }

    private void beginScan() {
        this.state = State.SCAN;
        this.timeout = 10;
        this.lastHash = 0L;
        this.stableCount = 0;
        if (AutoBuyConfig.cfg().debugMode && mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
            this.message("§7[AutoBuy] экран: «" + abstractContainerScreen.getTitle().getString() + "»");
        }
    }

    private int findNextPageSlot(ChestMenu chestMenu, int var2) {
        int button = AuctionSort.findButton(chestMenu);
        if (var2 == 6) {
            ItemStack item = chestMenu.getSlot(48).getItem();
            ItemStack item2 = chestMenu.getSlot(49).getItem();
            if (!item.isEmpty()) {
                StringBuilder textBuilder = new StringBuilder(AuctionText.stripFormatting(item.getHoverName()
                    .getString())
                    .toLowerCase(Locale.ROOT));
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null) {
                    for (Component text : itemLore.lines()) {
                        textBuilder.append(' ').append(AuctionText.stripFormatting(text.getString()).toLowerCase(Locale.ROOT));
                    }
                }
                String var22 = textBuilder.toString();
                Matcher matcher = Pattern.compile("(?iu)(?:страниц[аы]?|стр\\.?|page)?\\s*(\\d+)\\s*(?:/|из|of)\\s*(\\d+)").matcher(var22);
                if (matcher.find()) {
                    try {
                        int var10 = Integer.parseInt(matcher.group(1));
                        int var11 = Integer.parseInt(matcher.group(2));
                        if (var10 >= var11) {
                            return -1;
                        }
                    } catch (Exception failure) {
                    }
                }
                if (!item2.isEmpty()) {
                    String var28 = BuiltInRegistries.ITEM.getKey(item2.getItem()).toString();
                    if (49 != button && 
                        !AuctionSort.isModeButton(item2) && 
                        !var28.contains("barrier") && 
                        !var28.contains("gray_dye") && 
                        !var28.contains("air")) {
                        StringBuilder textBuilder2 = new StringBuilder(AuctionText.stripFormatting(item2.getHoverName()
                            .getString())
                            .toLowerCase(Locale.ROOT));
                        ItemLore itemLore2 = item2.get(DataComponents.LORE);
                        if (itemLore2 != null) {
                            for (Component text2 : itemLore2.lines()) {
                                textBuilder2.append(' ').append(AuctionText.stripFormatting(text2.getString()).toLowerCase(Locale.ROOT));
                            }
                        }
                        String var30 = textBuilder2.toString();
                        if (!var30.contains("последн") && !var30.contains("назад")) {
                            return 49;
                        }
                    }
                }
            }
        }
        int var16 = (var2 - 1) * 9;
        int var17 = var2 * 9;
        for (int index = var16; index < var17; index++) {
            ItemStack item3 = chestMenu.getSlot(index).getItem();
            if (!item3.isEmpty() && 
                BuiltInRegistries.ITEM.getKey(item3.getItem())
                .toString()
                .equals("minecraft:nether_star") && 
                index + 1 < var17) {
                ItemStack item4 = chestMenu.getSlot(index + 1).getItem();
                if (!item4.isEmpty()) {
                    String var26 = BuiltInRegistries.ITEM.getKey(item4.getItem()).toString();
                    if ((var26.equals("minecraft:lime_dye") || var26.equals("minecraft:green_dye")) && !var26.contains("gray")) {
                        return index + 1;
                    }
                }
            }
        }
        for (int index2 = var16; index2 < var17; index2++) {
            ItemStack item5 = chestMenu.getSlot(index2).getItem();
            if (!item5.isEmpty() && index2 != button && !AuctionSort.isModeButton(item5)) {
                String var24 = BuiltInRegistries.ITEM.getKey(item5.getItem()).toString();
                if (!var24.contains("gray_dye") && !var24.contains("barrier")) {
                    String var27 = AuctionText.stripFormatting(item5.getHoverName().getString()).toLowerCase(Locale.ROOT);
                    if (!var27.contains("назад") && 
                        !var27.contains("пред") && 
                        !var27.contains("<-") && 
                        !var27.contains("«") && 
                        !var27.contains("обнов") && 
                        !var27.contains("сортиров") && 
                        !var27.contains("последн")) {
                        if (var27.contains("след") || 
                            var27.contains("вперед") || 
                            var27.contains("вперёд") || 
                            var27.contains("next") || 
                            var27.contains("->") || 
                            var27.contains("»")) {
                            return index2;
                        }
                        if (var24.equals("minecraft:lime_dye") || 
                            var24.equals("minecraft:green_dye") || 
                            var24.equals("minecraft:arrow") || 
                            var24.equals("minecraft:spectral_arrow")) {
                            return index2;
                        }
                    }
                }
            }
        }
        return -1;
    }

    public synchronized void onCommandCooldown() {
        if (this.state == State.WAIT_SCREEN || this.state == State.PRE_WAIT || this.state == State.POST_WAIT) {
            this.delay = 24;
            if (this.state == State.WAIT_SCREEN) {
                this.state = State.NEXT;
            } else if (this.state == State.PRE_WAIT) {
                this.state = State.PRE_OPEN;
            } else {
                this.state = State.POST_OPEN;
            }
        }
    }

    private void message(String var1) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(var1));
        }
    }

    private void postWait() {
        if (this.inAuction()) {
            this.requestSort(AuctionSort.NEWEST, 2, State.POST_SORT);
        } else if (--this.timeout <= 0) {
            this.done();
        }
    }

    public synchronized void start() {
        this.start(false);
    }

    private String pageIndicator(AbstractContainerScreen<?> abstractContainerScreen, ChestMenu chestMenu) {
        if (abstractContainerScreen != null && chestMenu != null) {
            StringBuilder textBuilder = new StringBuilder(abstractContainerScreen.getTitle().getString());
            int var4 = chestMenu.getRowCount() * 9;
            int var5 = (chestMenu.getRowCount() - 1) * 9;
            for (int index = var5; index < var4; index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    textBuilder.append('|')
                        .append(index)
                        .append(':')
                        .append(BuiltInRegistries.ITEM.getKey(item.getItem())
                        .toString())
                        .append(':')
                        .append(item.getHoverName()
                        .getString());
                }
            }
            return textBuilder.toString();
        } else {
            return "";
        }
    }

    private boolean trySwitchAuctionMode() {
        if (this.inAuction() && this.modeSwitchClicks < 2) {
            ChestMenu chestMenu = this.menu();
            int modeButton = findModeButton(chestMenu);
            if (modeButton < 0) {
                return false;
            } else {
                ItemStack item = chestMenu.getSlot(modeButton).getItem();
                String var4 = modeButtonTarget(item);
                if (var4 != null && var4.contains("торг")) {
                    this.modeSwitchClicks++;
                    this.pendingSortMode = null;
                    this.sortClicks = 6;
                    this.timeout = 40;
                    this.click(chestMenu.containerId, modeButton);
                    this.message("§e[AutoBuy] Переключаю аукцион в режим Торги (" + this.modeSwitchClicks + "/2)...");
                    if (AutoBuyConfig.cfg().debugMode) {
                        String var5 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                        this.message("§7[AutoBuy] кнопка режима: слот " + modeButton + ", " + var5 + " -> «" + var4 + "»");
                    }
                    this.delay = 8;
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private void postSort() {
        if (!this.inAuction()) {
            this.done();
        } else {
            ChestMenu chestMenu = this.menu();
            if (chestMenu == null) {
                this.done();
                return;
            }
            int button = AuctionSort.findButton(chestMenu);
            if (button < 0) {
                if (--this.timeout > 0) {
                    this.delay = 2;
                    return;
                }
                this.done();
                return;
            }
            AuctionSort auctionSort = AuctionSort.current(chestMenu.getSlot(button).getItem());
            if (auctionSort != null && this.targetSort != null) {
                if (auctionSort == this.targetSort) {
                    this.done();
                    return;
                }
                this.sortClicks = auctionSort.clicksTo(this.targetSort);
            }
            if (this.sortClicks <= 0) {
                this.done();
            } else {
                this.click(chestMenu.containerId, button);
                this.sortClicks--;
                this.delay = 8;
            }
        }
    }

    public String statusLine() {
        if (this.state == State.IDLE) {
            return "Парсер цен: ожидание";
        } else {
            int var1 = Math.min(this.index + 1, Math.max(1, this.queue.size()));
            return "Парсер: " + var1 + "/" + this.queue.size() + " — " + this.status;
        }
    }

    private void waitPage() {
        if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen)) {
            ChestMenu menu = (ChestMenu) abstractContainerScreen.getMenu();
            int rowCount = menu.getRowCount();
            int var4 = (rowCount - 1) * 9;
            long var5 = this.hash(menu, var4);
            String string = abstractContainerScreen.getTitle().getString();
            String var8 = this.pageIndicator(abstractContainerScreen, menu);
            boolean var9 = menu.containerId != this.lastContainerId || 
                !string.equals(this.lastTitle) || 
                var5 != this.pageHash || 
                !var8.equals(this.pageIndicator);
            if (var9) {
                int var10 = 0;
                for (int index = 0; index < var4; index++) {
                    if (!menu.getSlot(index).getItem().isEmpty()) {
                        var10++;
                    }
                }
                if (var10 > 0) {
                    if (mc.player != null && !mc.player.containerMenu.getCarried().isEmpty()) {
                        mc.player.containerMenu.setCarried(ItemStack.EMPTY);
                    }
                    this.beginScan();
                    return;
                }
            }
            this.timeout--;
            if (this.timeout <= 0) {
                this.commit();
            }
        } else {
            this.commit();
        }
    }

    public synchronized void start(boolean resumeAutoBuyOnFinish) {
        if (this.state != State.IDLE) {
            this.stop();
        } else if (mc.player != null) {
            this.resumeAutoBuyOnFinish = resumeAutoBuyOnFinish;
            this.queue = new ArrayList<>();
            this.sortConfirmed = false;
            this.pendingSortMode = null;
            this.modeSwitchClicks = 0;
            for (AuctionItemRule auctionItemRule : AutoBuyConfig.cfg().entries) {
                if (auctionItemRule.enabled && auctionItemRule.matchesServer(AutoBuyConfig.cfg().server)) {
                    this.queue.add(auctionItemRule);
                }
            }
            if (this.queue.isEmpty()) {
                this.message("§e[AutoBuy] Нет включённых предметов для парсинга");
                if (this.resumeAutoBuyOnFinish) {
                    this.resumeAutoBuyOnFinish = false;
                    AutoBuyConfig.cfg().enabled = true;
                    AutoBuyConfig.save();
                }
                this.stop();
                return;
            }
            this.index = 0;
            this.delay = 0;
            this.timeout = 0;
            this.sortClicks = 0;
            this.status = "сортировка";
            String var4 = AutoBuyConfig.cfg().server;
            if (var4 == null || !var4.equalsIgnoreCase("FunTime") && !var4.equalsIgnoreCase("SpookyTime")) {
                this.state = State.PRE_OPEN;
            } else {
                this.state = State.NEXT;
            }
            AutoBuyConfig.cfg().enabled = false;
            this.message("§e[AutoBuy] Парсинг цен запущен: " + this.queue.size() + " предмет(ов)");
        }
    }

    private boolean inAuction() {
        return mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen);
    }

    private void postOpen() {
        this.status = "сортировка";
        if (this.inAuction()) {
            this.requestSort(AuctionSort.NEWEST, 2, State.POST_SORT);
        } else if (mc.gui.screen() != null) {
            this.closeCurrentScreen();
            this.delay = 6;
        } else {
            mc.player.connection.sendCommand("ah");
            this.state = State.POST_WAIT;
            this.timeout = 60;
        }
    }

    private void requestSort(AuctionSort targetSort, int sortClicks, State state) {
        this.targetSort = targetSort;
        this.sortClicks = sortClicks;
        this.timeout = 40;
        ChestMenu chestMenu = this.menu();
        if (chestMenu != null) {
            AuctionSort auctionSort = AuctionSort.current(chestMenu);
            if (auctionSort != null) {
                this.sortClicks = auctionSort.clicksTo(targetSort);
            }
        }
        this.state = state;
        this.delay = 4;
    }

    public AuctionPriceScanner() {
        this.index = 0;
        this.delay = 0;
        this.bestPrice = -1L;
        this.page = 0;
        this.pageHash = 0L;
        this.timeout = 0;
        this.sortClicks = 0;
        this.retryCount = 0;
        this.status = "";
        this.lastHash = 0L;
        this.stableCount = 0;
        this.pageIndicator = "";
        this.lastTitle = "";
        this.dbgScanned = 0;
        this.dbgMatched = 0;
        this.lastContainerId = -1;
        this.targetSort = null;
        this.modeSwitchClicks = 0;
        this.resumeAutoBuyOnFinish = false;
    }

    private void abortUnverifiedSort() {
        this.message("§c[AutoBuy] Сортировка по цене за штуку не подтверждена. Парсинг остановлен, цены не изменены.");
        this.stop();
    }

    private static String modeButtonTarget(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            ArrayList<String> list = new ArrayList();
            list.add(AuctionText.stripFormatting(stack.getHoverName().getString()));
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    list.add(AuctionText.stripFormatting(text.getString()));
                }
            }
            for (String var9 : list) {
                String var5 = AuctionText.normalize(var9);
                int var6 = var5.indexOf("выбрать режим");
                if (var6 >= 0) {
                    String var7 = var5.substring(var6 + "выбрать режим".length()).replaceAll("^[^\\p{L}\\p{N}]+", "").trim();
                    if (!var7.isEmpty()) {
                        return var7;
                    }
                }
            }
            return null;
        } else {
            return null;
        }
    }

    public synchronized void tick() {
        if (this.state != State.IDLE) {
            if (mc.player == null) {
                this.stop();
            } else if (this.delay > 0) {
                this.delay--;
            } else {
                switch(this.state) {
                    case ADVANCE:
                        this.preOpen();
                        break;
                    case NEXT:
                        this.preWait();
                        break;
                    case PRE_WAIT:
                        this.preSort();
                        break;
                    case POST_WAIT:
                        this.next();
                        break;
                    case PRE_OPEN:
                        this.waitScreen();
                        break;
                    case POST_SORT:
                        this.scan();
                        break;
                    case WAIT_PAGE:
                        this.waitPage();
                        break;
                    case PRE_SORT:
                        this.advance();
                        break;
                    case SCAN:
                        this.postOpen();
                        break;
                    case POST_OPEN:
                        this.postWait();
                        break;
                    case IDLE:
                        this.postSort();
                }
            }
        }
    }

    private void advance() {
        if (mc.gui.screen() != null) {
            this.closeCurrentScreen();
            this.delay = 2;
        } else {
            this.index++;
            this.retryCount = 0;
            this.state = State.NEXT;
            this.delay = 4;
        }
    }

    private void commit() {
        AuctionItemRule auctionItemRule = this.queue.get(this.index);
        AutoBuyConfig autoBuyConfig = AutoBuyConfig.cfg();
        int var3 = Math.max(1, Math.min(100, autoBuyConfig.parsePercent));
        if (this.bestPrice > 0L) {
            long maxUnitPrice = this.bestPrice * var3 / 100L;
            auctionItemRule.maxUnitPrice = maxUnitPrice;
            auctionItemRule.marketPrice = this.bestPrice;
            if (autoBuyConfig.debugMode) {
                this.message("§a[AutoBuy] " + auctionItemRule.getName() + " -> мин. цена: " + AutoBuyConfig.formatPrice(this.bestPrice) + ", автобай: " + AutoBuyConfig.formatPrice(maxUnitPrice) + " (" + var3 + "%) [просмотрено лотов: " + this.dbgScanned + ", совпадений: " + this.dbgMatched + "]");
            }
        } else if (autoBuyConfig.debugMode) {
            this.message("§7[AutoBuy] " + auctionItemRule.getName() + " -> лотов на аукционе не найдено" + (auctionItemRule.maxUnitPrice > 0L ? " (цена сохранена: " + AutoBuyConfig.formatPrice(auctionItemRule.maxUnitPrice) + ")" : "") + " [просмотрено лотов: " + this.dbgScanned + ", совпадений: " + this.dbgMatched + "]");
        }
        AutoBuyConfig.save();
        this.state = State.ADVANCE;
        this.delay = 2;
    }

    private ChestMenu menu() {
        return mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            abstractContainerScreen.getMenu() instanceof ChestMenu chestMenu ? chestMenu : null;
    }

    private void waitScreen() {
        this.timeout--;
        if (this.timeout <= 0) {
            if (this.retryCount < 2) {
                this.retryCount++;
                this.delay = 18;
                this.state = State.NEXT;
                return;
            }
            this.commit();
        } else if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen)) {
            ChestMenu menu = (ChestMenu) abstractContainerScreen.getMenu();
            boolean var3 = false;
            int var4 = menu.getRowCount() * 9;
            for (int index = 0; index < var4; index++) {
                if (!menu.getSlot(index).getItem().isEmpty()) {
                    var3 = true;
                    break;
                }
            }
            if (var3) {
                this.retryCount = 0;
                this.beginScan();
            }
        }
    }

    private void preWait() {
        if (this.inAuction()) {
            this.requestSort(AuctionSort.CHEAPEST_PER_UNIT, 6, State.PRE_SORT);
        } else if (--this.timeout <= 0) {
            this.state = State.NEXT;
            this.delay = 8;
        }
    }

    public synchronized void stop() {
        this.resumeAutoBuyOnFinish = false;
        this.state = State.IDLE;
        this.queue.clear();
        this.index = 0;
        this.status = "";
        this.targetSort = null;
        this.pendingSortMode = null;
        this.sortConfirmed = false;
        AutoBuyConfig.cfg().setParserEnabled(false);
    }

    private void next() {
        String var1 = AutoBuyConfig.cfg().server;
        if ((var1 == null || !var1.equalsIgnoreCase("FunTime") && !var1.equalsIgnoreCase("SpookyTime")) && !this.sortConfirmed) {
            this.abortUnverifiedSort();
        } else {
            if (this.index >= this.queue.size()) {
                String var2 = AutoBuyConfig.cfg().server;
                if (var2 != null && (var2.equalsIgnoreCase("FunTime") || var2.equalsIgnoreCase("SpookyTime"))) {
                    this.done();
                    return;
                }
                this.state = State.POST_OPEN;
                this.timeout = 60;
                this.delay = 4;
            } else {
                AuctionItemRule auctionItemRule = this.queue.get(this.index);
                String status = auctionItemRule.displayName != null && 
                    !auctionItemRule.displayName.isBlank() ? auctionItemRule.displayName : auctionItemRule.itemId;
                if (auctionItemRule.loreKeyword != null && !auctionItemRule.loreKeyword.isBlank()) {
                    status = status + " [" + auctionItemRule.loreKeyword + "]";
                }
                this.status = status;
                this.bestPrice = -1L;
                this.dbgScanned = 0;
                this.dbgMatched = 0;
                this.page = 0;
                this.pageHash = 0L;
                this.lastTitle = "";
                this.lastContainerId = -1;
                if (mc.gui.screen() != null) {
                    this.closeCurrentScreen();
                    this.delay = 2;
                } else {
                    String var4 = AuctionText.stripFormatting(auctionItemRule.query()).replaceAll("[«»\"']", "").trim();
                    if (AutoBuyConfig.cfg().debugMode) {
                        this.message("§7[AutoBuy] поиск: ah search " + var4);
                    }
                    mc.player.connection.sendCommand("ah search " + var4);
                    this.state = State.WAIT_SCREEN;
                    this.delay = 0;
                    this.timeout = 60;
                }
            }
        }
    }

    public boolean isActive() {
        return this.state != State.IDLE;
    }

    private void preSort() {
        if (!this.inAuction()) {
            if (--this.timeout <= 0) {
                this.abortUnverifiedSort();
            } else {
                this.delay = 2;
            }
        } else {
            ChestMenu chestMenu = this.menu();
            if (chestMenu == null) {
                if (--this.timeout <= 0) {
                    this.abortUnverifiedSort();
                } else {
                    this.delay = 2;
                }
                return;
            }
            int button = AuctionSort.findButton(chestMenu);
            if (button < 0) {
                if (this.timeout <= 30 && this.trySwitchAuctionMode()) {
                    return;
                }
                if (--this.timeout > 0) {
                    this.delay = 2;
                    return;
                }
                if (!this.trySwitchAuctionMode()) {
                    this.abortUnverifiedSort();
                }
                return;
            }
            AuctionSort pendingSortMode = AuctionSort.current(chestMenu.getSlot(button).getItem());
            if (pendingSortMode == null) {
                if (this.timeout <= 30 && this.trySwitchAuctionMode()) {
                    return;
                }
                if (--this.timeout <= 0) {
                    if (!this.trySwitchAuctionMode()) {
                        this.abortUnverifiedSort();
                    }
                } else {
                    this.delay = 2;
                }
                return;
            }
            if (pendingSortMode == this.targetSort) {
                this.sortConfirmed = true;
                this.pendingSortMode = null;
                if (AutoBuyConfig.cfg().debugMode) {
                    String var4 = mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen ? abstractContainerScreen.getTitle()
                        .getString() : "?";
                    this.message("§7[AutoBuy] сортировка подтверждена: " + pendingSortMode.label() + ", экран: «" + var4 + "»");
                }
                this.state = State.NEXT;
                this.delay = 8;
                return;
            }
            if (this.pendingSortMode == pendingSortMode) {
                if (--this.timeout <= 0) {
                    if (!this.trySwitchAuctionMode()) {
                        this.abortUnverifiedSort();
                    }
                } else {
                    this.delay = 2;
                }
                return;
            }
            if (this.sortClicks-- <= 0 || --this.timeout <= 0) {
                if (!this.trySwitchAuctionMode()) {
                    this.abortUnverifiedSort();
                }
                return;
            }
            this.pendingSortMode = pendingSortMode;
            this.click(chestMenu.containerId, button);
            this.delay = 4;
        }
    }

    private boolean isArmor(AuctionItemRule auctionItemRule) {
        if (auctionItemRule != null && auctionItemRule.itemId != null) {
            String var2 = auctionItemRule.itemId;
            return var2.endsWith("_helmet") || var2.endsWith("_chestplate") || var2.endsWith("_leggings") || var2.endsWith("_boots");
        } else {
            return false;
        }
    }

    private void closeCurrentScreen() {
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

    private void preOpen() {
        if (this.inAuction()) {
            this.requestSort(AuctionSort.CHEAPEST_PER_UNIT, 6, State.PRE_SORT);
        } else if (mc.gui.screen() != null) {
            this.closeCurrentScreen();
            this.delay = 6;
        } else {
            mc.player.connection.sendCommand("ah");
            this.state = State.PRE_WAIT;
            this.timeout = 60;
        }
    }

    private void scan() {
        if (mc.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
            AutoBuyController.isAuctionScreen(abstractContainerScreen)) {
            ChestMenu menu = (ChestMenu) abstractContainerScreen.getMenu();
            int rowCount = menu.getRowCount();
            int var4 = (rowCount - 1) * 9;
            AuctionItemRule auctionItemRule = this.queue.get(this.index);
            int var6 = 0;
            int var7 = 0;
            for (int index = 0; index < var4; index++) {
                ItemStack item = menu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    var6++;
                }
                AuctionListing auctionListing = AuctionListingParser.parse(index, item);
                if (auctionListing != null && !auctionListing.barrier) {
                    var7++;
                    this.dbgScanned++;
                    if (item.isDamageableItem() && !auctionListing.hasMending) {
                        int var11 = Math.max(25, auctionItemRule.minDurabilityPercent);
                        if (auctionListing.durability < var11) {
                            continue;
                        }
                    }
                    boolean var18 = SpecialAuctionItems.matches(auctionItemRule, auctionListing);
                    if (var18) {
                        this.dbgMatched++;
                        AuctionItemIcons.capture(auctionItemRule, item);
                        if (this.bestPrice < 0L || auctionListing.unitPrice < this.bestPrice) {
                            this.bestPrice = auctionListing.unitPrice;
                        }
                    }
                }
            }
            long lastHash = this.hash(menu, var4);
            if (lastHash == this.lastHash) {
                this.stableCount++;
            } else {
                this.stableCount = 0;
                this.lastHash = lastHash;
            }
            this.timeout--;
            boolean var17 = var7 > 0 && this.stableCount >= 2 || var6 > 0 && this.stableCount >= 4 && this.timeout <= 6;
            if (var17 || this.timeout <= 0) {
                int nextPageSlot = this.findNextPageSlot(menu, rowCount);
                String var12 = AutoBuyConfig.cfg().server;
                boolean var13 = var12 != null && (var12.equalsIgnoreCase("FunTime") || var12.equalsIgnoreCase("SpookyTime"));
                boolean var14;
                if (var13) {
                    var14 = (this.page + 1 < 3 || this.bestPrice < 0L && this.page + 1 < 25) && nextPageSlot >= 0;
                } else {
                    var14 = this.bestPrice < 0L && this.page + 1 < 25 && nextPageSlot >= 0;
                }
                if (!var14) {
                    this.commit();
                } else {
                    this.pageHash = this.hash(menu, var4);
                    this.pageIndicator = this.pageIndicator(abstractContainerScreen, menu);
                    this.lastContainerId = menu.containerId;
                    this.lastTitle = abstractContainerScreen.getTitle().getString();
                    this.click(menu.containerId, nextPageSlot);
                    if (mc.player != null && !mc.player.containerMenu.getCarried().isEmpty()) {
                        mc.player.containerMenu.setCarried(ItemStack.EMPTY);
                    }
                    this.state = State.WAIT_PAGE;
                    this.delay = 2;
                    this.timeout = 16;
                    this.page++;
                }
            }
        } else {
            this.commit();
        }
    }

    static enum State {

        IDLE,
        PRE_OPEN,
        PRE_WAIT,
        PRE_SORT,
        NEXT,
        WAIT_SCREEN,
        SCAN,
        WAIT_PAGE,
        ADVANCE,
        POST_OPEN,
        POST_WAIT,
        POST_SORT
    }
}
