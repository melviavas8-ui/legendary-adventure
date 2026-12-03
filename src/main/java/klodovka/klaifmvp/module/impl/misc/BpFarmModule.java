package klodovka.klaifmvp.module.impl.misc;

import java.util.Locale;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.ServerChatText;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.mixin.MinecraftAccountAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class BpFarmModule extends Module implements MinecraftAccess {

    public final NumberSetting burnDelay;

    public final ModeSetting mode = this.register(new ModeSetting("Режим", "Скрафтить 30000", "Скрафтить 30000", "Сломать 200", "Оба"));

    private int warpFarmTick;

    private long lastBreakMentionTime;

    private CraftSubState craftSubState;

    private boolean intentionalScreenClose;

    private long lastCraftMentionTime;

    public final NumberSetting swapsPerTick = this.register(new NumberSetting("Свопов за тик", 72.0, 9.0, 180.0, 9.0, ""));

    private int tickCounter;

    private int currentSwapButton;

    private int warnNoWoodTick;

    private long lastBurnActionTime;

    private int savedLogSlot;

    private int bpOpenTick;

    private State state;

    private boolean inventoryOpened;

    private static boolean inChatHandling = false;

    private BlockPos findBurnGroundBlock() {
        if (this.player() != null && this.level() != null) {
            BlockPos pos = this.player().blockPosition();
            Direction direction = this.player().getDirection();
            BlockPos pos2 = pos.relative(direction, 1).below();
            if (this.isBurnableGround(pos2)) {
                return pos2;
            } else {
                BlockPos pos3 = pos.relative(direction, 1);
                if (this.isBurnableGround(pos3)) {
                    return pos3;
                } else {
                    BlockPos pos4 = pos.relative(direction, 2).below();
                    if (this.isBurnableGround(pos4)) {
                        return pos4;
                    } else {
                        BlockPos pos5 = pos.relative(direction, 2);
                        if (this.isBurnableGround(pos5)) {
                            return pos5;
                        } else {
                            for (Direction direction2 : Plane.HORIZONTAL) {
                                if (direction2 != direction.getOpposite()) {
                                    BlockPos pos6 = pos.relative(direction2, 1).below();
                                    if (this.isBurnableGround(pos6)) {
                                        return pos6;
                                    }
                                }
                            }
                            return pos.relative(direction, 1).below();
                        }
                    }
                }
            }
        } else {
            return null;
        }
    }

    private int countTotalPlanks() {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        int var2 = 0;
        for (int index = 9; index < 45; index++) {
            ItemStack item = inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty() && this.isPlank(item)) {
                var2 += item.getCount();
            }
        }
        ItemStack carried = inventoryMenu.getCarried();
        if (!carried.isEmpty() && this.isPlank(carried)) {
            var2 += carried.getCount();
        }
        return var2;
    }

    private void handleFlintPrepare() {
        int flintSlot = this.findFlintSlot();
        if (flintSlot == -1) {
            ChatMessages.error("[BpFarm] Огниво не найдено в инвентаре!");
            this.setEnabled(false);
        } else {
            this.equipHotbar(flintSlot);
            this.state = State.FLINT_BURN;
            ChatMessages.info("[BpFarm] Огниво экипировано. Трачу прочность до 1...");
        }
    }

    private int findLogSlot() {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        for (int index = 9; index < 36; index++) {
            ItemStack item = inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty() && this.isOakLog(item)) {
                return index;
            }
        }
        for (int index2 = 9; index2 < 36; index2++) {
            ItemStack item2 = inventoryMenu.getSlot(index2).getItem();
            if (!item2.isEmpty() && this.isLog(item2)) {
                return index2;
            }
        }
        for (int index3 = 36; index3 < 45; index3++) {
            ItemStack item3 = inventoryMenu.getSlot(index3).getItem();
            if (!item3.isEmpty() && this.isOakLog(item3)) {
                return index3;
            }
        }
        for (int index4 = 36; index4 < 45; index4++) {
            ItemStack item4 = inventoryMenu.getSlot(index4).getItem();
            if (!item4.isEmpty() && this.isLog(item4)) {
                return index4;
            }
        }
        return -1;
    }

    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (this.state == State.CRAFTING && this.inventoryOpened && event.getScreen() instanceof InventoryScreen) {
            if (this.intentionalScreenClose) {
                this.intentionalScreenClose = false;
                return;
            }
            ChatMessages.info("[BpFarm] Инвентарь закрыт — модуль отключен.");
            this.setEnabled(false);
        }
    }

    private int findEmptyInvSlot() {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        for (int index = 9; index < 36; index++) {
            if (inventoryMenu.getSlot(index).getItem().isEmpty()) {
                return index;
            }
        }
        return -1;
    }

    private void parseBpScreen(AbstractContainerScreen<?> abstractContainerScreen) {
        boolean var2 = false;
        boolean var3 = false;
        for (Slot slot : abstractContainerScreen.getMenu().slots) {
            ItemStack item = slot.getItem();
            if (item.is(Items.SUNFLOWER)) {
                String var9 = AuctionLore.combined(item).toLowerCase(Locale.ROOT);
                if ((var9.contains("скрафтить") || 
                    var9.contains("30000")) && 
                    var9.contains("выполнено") && 
                    !var9.contains("не выполнено")) {
                    var2 = true;
                }
                if ((var9.contains("сломать") || var9.contains("200")) && var9.contains("выполнено") && !var9.contains("не выполнено")) {
                    var3 = true;
                }
            }
        }
        this.player().closeContainer();
        if (this.mode.is("Скрафтить 30000")) {
            if (var2) {
                ChatMessages.info("[BpFarm] Задание 'Скрафтить 30000 раз' уже выполнено!");
                this.finish();
            } else {
                ChatMessages.info("[BpFarm] Приступаю к заданию: Скрафтить 30000 раз что угодно");
                this.state = State.CRAFTING;
                this.inventoryOpened = true;
                if (mc != null && this.player() != null) {
                    mc.gui.setScreen(new InventoryScreen(this.player()));
                }
            }
        } else if (this.mode.is("Сломать 200")) {
            if (var3) {
                ChatMessages.info("[BpFarm] Задание 'Сломать 200 предметов' уже выполнено!");
                this.finish();
            } else {
                ChatMessages.info("[BpFarm] Приступаю к заданию: Сломать 200 предметов");
                this.state = State.FLINT_PREPARE;
            }
        } else if (var2 && var3) {
            ChatMessages.info("[BpFarm] Оба задания уже выполнены!");
            this.finish();
        } else {
            if (!var2) {
                ChatMessages.info("[BpFarm] Приступаю к заданию: Скрафтить 30000 раз что угодно");
                this.state = State.CRAFTING;
                this.inventoryOpened = true;
                if (mc != null && this.player() != null) {
                    mc.gui.setScreen(new InventoryScreen(this.player()));
                }
            } else if (!var3) {
                ChatMessages.info("[BpFarm] Задание на крафт уже выполнено. Приступаю к: Сломать 200 предметов");
                this.state = State.FLINT_PREPARE;
            } else {
                ChatMessages.error("[BpFarm] Необходимые задания не найдены в /bp.");
                this.setEnabled(false);
            }
        }
    }

    private void handleCrafting() {
        if (this.player() != null && mc.gameMode != null) {
            if (this.screen() instanceof InventoryScreen) {
                InventoryMenu inventoryMenu = this.player().inventoryMenu;
                boolean var2 = true;
                for (int index = 36; index < 45; index++) {
                    ItemStack item = inventoryMenu.getSlot(index).getItem();
                    if (item.isEmpty() || !this.isPlank(item) || item.getCount() != 1) {
                        var2 = false;
                        break;
                    }
                }
                boolean var9 = this.isLog(inventoryMenu.getSlot(1).getItem()) && inventoryMenu.getSlot(0).hasItem();
                boolean empty = inventoryMenu.getCarried().isEmpty();
                if (var2 && var9 && empty) {
                    if (this.screen() instanceof AbstractContainerScreenAccessor abstractContainerScreenAccessor) {
                        abstractContainerScreenAccessor.setHoveredSlot(inventoryMenu.getSlot(0));
                    }
                    int var14 = this.swapsPerTick.getValue().intValue();
                    for (int index2 = 0; index2 < var14; index2++) {
                        this.clickSlot(0, this.currentSwapButton, ContainerInput.SWAP);
                        this.currentSwapButton = (this.currentSwapButton + 1) % 9;
                    }
                } else if (this.tickCounter % 2 == 0) {
                    for (int index3 = 2; index3 <= 4; index3++) {
                        if (inventoryMenu.getSlot(index3).hasItem()) {
                            this.clickSlot(index3, 0, ContainerInput.QUICK_MOVE);
                            return;
                        }
                    }
                    if (!var2) {
                        int var12 = this.countTotalPlanks();
                        if (var12 < 9) {
                            this.handleCraftPlanks(inventoryMenu);
                        } else {
                            if (this.craftSubState != CraftSubState.IDLE) {
                                if (!inventoryMenu.getCarried().isEmpty()) {
                                    int depositSlot = this.findDepositSlot(inventoryMenu.getCarried());
                                    this.clickSlot(depositSlot != -1 ? depositSlot : -999, 0, ContainerInput.PICKUP);
                                    return;
                                }
                                if (inventoryMenu.getSlot(0).hasItem()) {
                                    this.clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                                    return;
                                }
                                this.craftSubState = CraftSubState.IDLE;
                            }
                            if (!inventoryMenu.getCarried().isEmpty() && !this.isPlank(inventoryMenu.getCarried())) {
                                int depositSlot2 = this.findDepositSlot(inventoryMenu.getCarried());
                                this.clickSlot(depositSlot2 != -1 ? depositSlot2 : -999, 0, ContainerInput.PICKUP);
                            } else {
                                for (int index4 = 36; index4 < 45; index4++) {
                                    ItemStack item2 = inventoryMenu.getSlot(index4).getItem();
                                    if (!item2.isEmpty() && (!this.isPlank(item2) || item2.getCount() > 1)) {
                                        if (!inventoryMenu.getCarried().isEmpty()) {
                                            int depositSlot3 = this.findDepositSlot(inventoryMenu.getCarried());
                                            this.clickSlot(depositSlot3 != -1 ? depositSlot3 : -999, 0, ContainerInput.PICKUP);
                                            return;
                                        } else {
                                            this.clickSlot(index4, 0, ContainerInput.QUICK_MOVE);
                                            return;
                                        }
                                    }
                                }
                                int var18 = -1;
                                for (int index5 = 36; index5 < 45; index5++) {
                                    if (inventoryMenu.getSlot(index5).getItem().isEmpty()) {
                                        var18 = index5;
                                        break;
                                    }
                                }
                                if (var18 != -1) {
                                    if (this.isPlank(inventoryMenu.getCarried())) {
                                        this.clickSlot(var18, 1, ContainerInput.PICKUP);
                                    } else {
                                        int plankSlotInMainInv = this.findPlankSlotInMainInv();
                                        if (plankSlotInMainInv != -1) {
                                            this.clickSlot(plankSlotInMainInv, 0, ContainerInput.PICKUP);
                                        }
                                    }
                                } else if (!inventoryMenu.getCarried().isEmpty()) {
                                    if (this.isPlank(inventoryMenu.getCarried())) {
                                        this.clickSlot(-999, 0, ContainerInput.PICKUP);
                                    } else {
                                        int depositSlot4 = this.findDepositSlot(inventoryMenu.getCarried());
                                        this.clickSlot(depositSlot4 != -1 ? depositSlot4 : -999, 0, ContainerInput.PICKUP);
                                    }
                                }
                            }
                        }
                    } else if (!inventoryMenu.getCarried().isEmpty() && this.isPlank(inventoryMenu.getCarried())) {
                        this.clickSlot(-999, 0, ContainerInput.PICKUP);
                    } else {
                        int plankSlotInMainInv2 = this.findPlankSlotInMainInv();
                        if (plankSlotInMainInv2 != -1) {
                            this.clickSlot(plankSlotInMainInv2, 1, ContainerInput.THROW);
                        } else if (!this.isLog(inventoryMenu.getSlot(1).getItem())) {
                            if (inventoryMenu.getSlot(1).hasItem()) {
                                this.clickSlot(1, 0, ContainerInput.QUICK_MOVE);
                            } else if (this.isLog(inventoryMenu.getCarried())) {
                                this.clickSlot(1, 0, ContainerInput.PICKUP);
                            } else if (inventoryMenu.getCarried().isEmpty()) {
                                int logSlot = this.findLogSlot();
                                if (logSlot != -1) {
                                    this.clickSlot(logSlot, 0, ContainerInput.PICKUP);
                                } else {
                                    if (this.tickCounter - this.warnNoWoodTick > 100) {
                                        this.warnNoWoodTick = this.tickCounter;
                                        ChatMessages.error("[BpFarm] В инвентаре нет брёвен для крафта!");
                                    }
                                }
                            } else {
                                int depositSlot5 = this.findDepositSlot(inventoryMenu.getCarried());
                                this.clickSlot(depositSlot5 != -1 ? depositSlot5 : -999, 0, ContainerInput.PICKUP);
                            }
                        } else {
                            if (!inventoryMenu.getCarried().isEmpty()) {
                                int depositSlot6 = this.findDepositSlot(inventoryMenu.getCarried());
                                this.clickSlot(depositSlot6 != -1 ? depositSlot6 : -999, 0, ContainerInput.PICKUP);
                            }
                        }
                    }
                }
            } else if (this.inventoryOpened) {
                ChatMessages.info("[BpFarm] Инвентарь закрыт — модуль отключен.");
                this.setEnabled(false);
            } else {
                this.inventoryOpened = true;
                mc.gui.setScreen(new InventoryScreen(this.player()));
            }
        }
    }

    private int findPlankSlotInMainInv() {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        for (int index = 9; index < 36; index++) {
            ItemStack item = inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty() && this.isOakPlank(item)) {
                return index;
            }
        }
        for (int index2 = 9; index2 < 36; index2++) {
            ItemStack item2 = inventoryMenu.getSlot(index2).getItem();
            if (!item2.isEmpty() && this.isPlank(item2)) {
                return index2;
            }
        }
        return -1;
    }

    private void handleWarpFarmWait() {
        if (this.tickCounter - this.warpFarmTick > 60) {
            this.state = State.FLINT_SPAM_WARP;
            ChatMessages.info("[BpFarm] Начинаю спам кликов огнивом на /warp farm...");
        }
    }

    private int findFlintSlot() {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        for (int index = 0; index < 45; index++) {
            ItemStack item = inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty() && item.is(Items.FLINT_AND_STEEL)) {
                return index;
            }
        }
        return -1;
    }

    private void finish() {
        RotationManager.clear();
        ChatMessages.print("Все задания выполнены, прописывайте /eventshop");
        this.setEnabled(false);
    }

    public void handleIncomingChat(String var1) {
        if (var1 != null && !var1.isBlank() && !var1.contains("[BpFarm]")) {
            String var2 = var1.toLowerCase(Locale.ROOT);
            if (var2.contains("скрафтить") || var2.contains("30000")) {
                this.lastCraftMentionTime = System.currentTimeMillis();
            }
            if (var2.contains("сломать") || var2.contains("200")) {
                this.lastBreakMentionTime = System.currentTimeMillis();
            }
            boolean var3 = false;
            if ((var2.contains("скрафтить") || var2.contains("30000")) && var2.contains("выполнено")) {
                var3 = true;
            } else if (var2.contains("выполнено") && System.currentTimeMillis() - this.lastCraftMentionTime < 7000L) {
                var3 = true;
            } else if (this.state == State.CRAFTING && (var2.contains("опыта боевого пропуска") || var2.contains("ромашек"))) {
                var3 = true;
            }
            if (var3 && this.state == State.CRAFTING) {
                this.intentionalScreenClose = true;
                if (this.screen() != null && this.player() != null) {
                    this.player().closeContainer();
                }
                if (this.mode.is("Скрафтить 30000")) {
                    this.state = State.IDLE;
                    ChatMessages.info("[BpFarm] Задание на крафт выполнено!");
                    this.finish();
                } else {
                    this.state = State.FLINT_PREPARE;
                    ChatMessages.info("[BpFarm] Задание на крафт выполнено! Перехожу к заданию на слом...");
                }
            } else {
                boolean var4 = false;
                if ((var2.contains("сломать") || var2.contains("200")) && var2.contains("выполнено")) {
                    var4 = true;
                } else if (var2.contains("выполнено") && System.currentTimeMillis() - this.lastBreakMentionTime < 7000L) {
                    var4 = true;
                } else if (this.state == State.FLINT_SPAM_WARP && (var2.contains("опыта боевого пропуска") || var2.contains("ромашек"))) {
                    var4 = true;
                }
                if (var4 && (this.state == State.FLINT_SPAM_WARP || this.state == State.FLINT_BURN || this.state == State.WARP_FARM)) {
                    this.state = State.IDLE;
                    ChatMessages.info("[BpFarm] Задание Сломать 200 предметов выполнено!");
                    this.finish();
                }
            }
        }
    }

    private boolean isBurnableGround(BlockPos pos) {
        if (this.level() != null && this.player() != null) {
            BlockPos pos2 = this.player().blockPosition();
            if (!pos.equals(pos2) && !pos.above().equals(pos2)) {
                BlockState blockState = this.level().getBlockState(pos);
                if (blockState.isAir() || blockState.is(Blocks.FIRE) || blockState.is(Blocks.SOUL_FIRE)) {
                    return false;
                } else if (!blockState.canBeReplaced() && blockState.isFaceSturdy(this.level(), pos, Direction.UP)) {
                    BlockState blockState2 = this.level().getBlockState(pos.above());
                    return blockState2.isAir() || blockState2.is(Blocks.FIRE) || blockState2.is(Blocks.SOUL_FIRE);
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private int findDepositSlot(ItemStack stack) {
        InventoryMenu inventoryMenu = this.player().inventoryMenu;
        for (int index = 9; index < 45; index++) {
            ItemStack item = inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty() && 
                ItemStack.isSameItemSameComponents(stack, item) && 
                item.getCount() + stack.getCount() <= item.getMaxStackSize()) {
                return index;
            }
        }
        for (int index2 = 9; index2 < 45; index2++) {
            if (inventoryMenu.getSlot(index2).getItem().isEmpty()) {
                return index2;
            }
        }
        return -1;
    }

    private void handleCraftPlanks(InventoryMenu inventoryMenu) {
        switch(this.craftSubState) {
            case PLACE_ONE_LOG:
                if (!inventoryMenu.getCarried().isEmpty()) {
                    int depositSlot = this.findDepositSlot(inventoryMenu.getCarried());
                    this.clickSlot(depositSlot != -1 ? depositSlot : -999, 0, ContainerInput.PICKUP);
                    return;
                }
                if (inventoryMenu.getSlot(0).hasItem()) {
                    this.clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                    return;
                }
                if (inventoryMenu.getSlot(1).hasItem()) {
                    return;
                }
                int savedLogSlot = this.findLogSlot();
                if (savedLogSlot != -1) {
                    this.savedLogSlot = savedLogSlot;
                    this.clickSlot(savedLogSlot, 0, ContainerInput.PICKUP);
                    this.craftSubState = CraftSubState.PLACE_ONE_LOG;
                } else if (this.tickCounter - this.warnNoWoodTick > 100) {
                    this.warnNoWoodTick = this.tickCounter;
                    ChatMessages.error("[BpFarm] В инвентаре нет брёвен для подготовки 9 досок!");
                }
                break;
            case IDLE:
                if (this.isLog(inventoryMenu.getCarried())) {
                    this.clickSlot(1, 1, ContainerInput.PICKUP);
                    this.craftSubState = CraftSubState.RETURN_LOG;
                } else {
                    this.craftSubState = CraftSubState.IDLE;
                }
                break;
            case TAKE_PLANKS:
                int var2 = this.savedLogSlot;
                ItemStack carried = inventoryMenu.getCarried();
                if (var2 < 9 || 
                    var2 >= 45 || 
                    !inventoryMenu.getSlot(var2)
                    .getItem()
                    .isEmpty() && 
                    (!ItemStack.isSameItemSameComponents(carried, inventoryMenu.getSlot(var2)
                    .getItem()) || 
                    inventoryMenu.getSlot(var2)
                    .getItem()
                    .getCount() + carried.getCount() > inventoryMenu.getSlot(var2)
                    .getItem()
                    .getMaxStackSize())) {
                    int depositSlot2 = this.findDepositSlot(carried);
                    this.clickSlot(depositSlot2 != -1 ? depositSlot2 : -999, 0, ContainerInput.PICKUP);
                } else {
                    this.clickSlot(var2, 0, ContainerInput.PICKUP);
                }
                this.craftSubState = CraftSubState.TAKE_PLANKS;
                break;
            case RETURN_LOG:
                if (inventoryMenu.getSlot(0).hasItem()) {
                    this.clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                }
                this.craftSubState = CraftSubState.IDLE;
        }
    }

    @Override
    public void onEnable() {
        this.state = State.OPEN_BP;
        this.craftSubState = CraftSubState.IDLE;
        this.savedLogSlot = -1;
        this.tickCounter = 0;
        this.bpOpenTick = 0;
        this.warpFarmTick = 0;
        this.lastBurnActionTime = 0L;
        this.warnNoWoodTick = 0;
        this.currentSwapButton = 0;
        this.inventoryOpened = false;
        this.intentionalScreenClose = false;
        this.lastCraftMentionTime = 0L;
        this.lastBreakMentionTime = 0L;
        if (this.player() != null && this.player().connection != null) {
            ChatMessages.info("[BpFarm] Открываю /bp...");
            this.player().connection.sendCommand("bp");
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre() && this.player() != null && this.level() != null) {
            this.tickCounter++;
            switch(this.state) {
                case FLINT_SPAM_WARP:
                    this.handleOpenBp();
                    break;
                case IDLE:
                    this.handleCrafting();
                    break;
                case WARP_FARM:
                    this.handleFlintPrepare();
                    break;
                case CRAFTING:
                    this.handleFlintBurn();
                    break;
                case FLINT_PREPARE:
                    this.handleWarpFarmWait();
                    break;
                case OPEN_BP:
                    this.handleFlintSpamWarp();
            }
        }
    }

    // $VF: Removed empty exception range
    public static void onChatMessage(String var0) {
        if (!inChatHandling) {
            BpFarmModule enabled = ModuleManager.INSTANCE.getEnabled(BpFarmModule.class);
            if (enabled != null && var0 != null) {
                try {
                    inChatHandling = true;
                    enabled.handleIncomingChat(var0);
                } finally {
                    inChatHandling = false;
                }
            }
        }
    }

    private void handleFlintSpamWarp() {
        if (this.tickCounter % 2 == 0) {
            ItemStack mainHandItem = this.player().getMainHandItem();
            if (!mainHandItem.is(Items.FLINT_AND_STEEL)) {
                int flintSlot = this.findFlintSlot();
                if (flintSlot != -1) {
                    this.equipHotbar(flintSlot);
                }
            } else {
                ((MinecraftAccountAccessor) mc).setRightClickDelay(0);
                Direction direction = this.player().getDirection();
                BlockPos pos = this.player().blockPosition().relative(direction, 1).below();
                if (this.level() != null && this.level().getBlockState(pos).isAir()) {
                    pos = this.player().blockPosition().below();
                }
                Vec3 vector = Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0);
                this.aimAt(vector);
                BlockHitResult blockHitResult = new BlockHitResult(vector, Direction.UP, pos, false);
                mc.gameMode.useItemOn(this.player(), InteractionHand.MAIN_HAND, blockHitResult);
                this.player().swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            }
        }
    }

    private boolean isLog(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (stack.is(ItemTags.LOGS)) {
            return true;
        } else {
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem") || path.endsWith("_hyphae");
        }
    }

    private void clickSlot(int var1, int var2, ContainerInput containerInput) {
        if (mc.gameMode != null && this.player() != null) {
            InventoryClickCoordinator.click(
                mc.gameMode, 
                this.player().inventoryMenu.containerId, 
                var1, 
                var2, 
                containerInput, 
                this.player());
        }
    }

    private boolean isOakPlank(ItemStack stack) {
        return stack != null && !stack.isEmpty() ? stack.is(Items.OAK_PLANKS) : false;
    }

    @Override
    public void onDisable() {
        this.state = State.IDLE;
        this.craftSubState = CraftSubState.IDLE;
        this.savedLogSlot = -1;
        this.inventoryOpened = false;
        this.intentionalScreenClose = false;
        this.lastCraftMentionTime = 0L;
        this.lastBreakMentionTime = 0L;
        RotationManager.clear();
        if (mc != null) {
            try {
                if (this.screen() instanceof InventoryScreen && this.player() != null) {
                    this.player().closeContainer();
                }
                ((MinecraftAccountAccessor) mc).setRightClickDelay(4);
            } catch (Exception failure) {
            }
        }
    }

    private void handleFlintBurn() {
        long lastBurnActionTime = System.currentTimeMillis();
        if (lastBurnActionTime - this.lastBurnActionTime >= this.burnDelay.getValue().longValue()) {
            ItemStack mainHandItem = this.player().getMainHandItem();
            if (!mainHandItem.is(Items.FLINT_AND_STEEL)) {
                this.handleFlintPrepare();
            } else {
                int maxDamage = mainHandItem.getMaxDamage();
                int damageValue = mainHandItem.getDamageValue();
                int var6 = maxDamage - damageValue;
                if (var6 <= 1) {
                    RotationManager.clear();
                    ChatMessages.info("[BpFarm] Огниво сохранено с 1 прочностью (" + var6 + "/" + maxDamage + ")! Телепортируюсь на /warp farm...");
                    this.state = State.WARP_FARM;
                    this.warpFarmTick = this.tickCounter;
                    this.player().connection.sendCommand("warp farm");
                } else {
                    ((MinecraftAccountAccessor) mc).setRightClickDelay(0);
                    BlockPos burnGroundBlock = this.findBurnGroundBlock();
                    if (burnGroundBlock != null) {
                        BlockPos pos = burnGroundBlock.above();
                        boolean var9 = this.level()
                            .getBlockState(pos)
                            .is(Blocks.FIRE) || 
                            this.level()
                            .getBlockState(pos)
                            .is(Blocks.SOUL_FIRE);
                        Vec3 vector = var9 ? Vec3.atCenterOf(pos) : Vec3.atCenterOf(burnGroundBlock).add(0.0, 0.5, 0.0);
                        this.aimAt(vector);
                        if (var9) {
                            mc.gameMode.startDeklaifmvpBlock(pos, Direction.UP);
                            mc.gameMode.startDeklaifmvpBlock(burnGroundBlock, Direction.UP);
                            this.player().swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            this.level().removeBlock(pos, false);
                            this.lastBurnActionTime = lastBurnActionTime;
                        } else {
                            BlockHitResult blockHitResult = new BlockHitResult(vector, Direction.UP, burnGroundBlock, false);
                            mc.gameMode.useItemOn(this.player(), InteractionHand.MAIN_HAND, blockHitResult);
                            this.player().swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            this.level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                            this.lastBurnActionTime = lastBurnActionTime;
                            if (var6 == 2) {
                                RotationManager.clear();
                                ChatMessages.info("[BpFarm] Огниво доведено ровно до 1 прочности! Телепортируюсь на /warp farm...");
                                this.state = State.WARP_FARM;
                                this.warpFarmTick = this.tickCounter;
                                this.player().connection.sendCommand("warp farm");
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean isOakLog(ItemStack stack) {
        return stack != null && 
            !stack.isEmpty() ? stack.is(Items.OAK_LOG) || 
            stack.is(Items.OAK_WOOD) || 
            stack.is(Items.STRIPPED_OAK_LOG) || 
            stack.is(Items.STRIPPED_OAK_WOOD) : false;
    }

    private void handleOpenBp() {
        if (this.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
            String string = abstractContainerScreen.getTitle().getString();
            if (string.contains("Боевой пропуск") || string.contains("пропуск")) {
                this.parseBpScreen(abstractContainerScreen);
                return;
            }
        }
        if (this.tickCounter - this.bpOpenTick > 60) {
            this.bpOpenTick = this.tickCounter;
            ChatMessages.info("[BpFarm] Повторный запрос /bp...");
            this.player().connection.sendCommand("bp");
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null && !var2.isBlank()) {
                this.handleIncomingChat(var2);
            }
        }
    }

    private void aimAt(Vec3 vector) {
        if (this.player() != null) {
            Vec3 vector2 = vector.subtract(this.player().getEyePosition());
            double var3 = Math.hypot(vector2.x, vector2.z);
            float yHeadRot = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var6 = (float) Mth.clamp(-Math.toDegrees(Math.atan2(vector2.y, var3)), -90.0, 90.0);
            this.player().setYRot(yHeadRot);
            this.player().setXRot(var6);
            this.player().yHeadRot = yHeadRot;
            this.player().yBodyRot = yHeadRot;
            RotationManager.setRotation(yHeadRot, var6);
        }
    }

    public BpFarmModule() {
        super("BpFarm", "Автоматический фарм боевого пропуска", ModuleCategory.MISC, -1);
        this.burnDelay = this.register(new NumberSetting("Задержка огнива", 80.0, 0.0, 200.0, 10.0, "ms"));
        this.state = State.IDLE;
        this.craftSubState = CraftSubState.IDLE;
        this.savedLogSlot = -1;
    }

    private void equipHotbar(int var1) {
        if (var1 >= 36 && var1 < 45) {
            this.player().getInventory().setSelectedSlot(var1 - 36);
        } else if (var1 >= 9 && var1 < 36) {
            int selectedSlot = this.player().getInventory().getSelectedSlot();
            InventoryClickCoordinator.click(
                mc.gameMode, 
                this.player().inventoryMenu.containerId, 
                var1, 
                selectedSlot, 
                ContainerInput.SWAP, 
                this.player());
        }
    }

    private boolean isPlank(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (stack.is(ItemTags.PLANKS)) {
            return true;
        } else {
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return path.endsWith("_planks");
        }
    }

    static enum CraftSubState {

        IDLE, PLACE_ONE_LOG, RETURN_LOG, TAKE_PLANKS
    }

    public static enum State {

        IDLE,
        OPEN_BP,
        CRAFTING,
        FLINT_PREPARE,
        FLINT_BURN,
        WARP_FARM,
        FLINT_SPAM_WARP
    }
}
