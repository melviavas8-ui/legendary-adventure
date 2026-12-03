package klodovka.klaifmvp.module.impl.player;

import java.util.function.IntFunction;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.inventory.BorrowedHotbarSlot;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class AutoToolModule extends Module {

    private ItemStack originalVisibleItem;

    public final BooleanSetting useInventory = this.register(new BooleanSetting("Use Inventory", true));

    private BorrowedHotbarSlot borrowedTool;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "Silent", "Silent", "Normal"));

    private static final int INVENTORY_SIZE = 36;

    private int originalHotbarSlot = -1;

    private static final int HOTBAR_SIZE = 9;

    private void selectHotbarTool(LocalPlayer player, int var2) {
        player.getInventory().setSelectedSlot(var2);
    }

    public boolean swapForBlock(BlockState blockState) {
        LocalPlayer player = Minecraft.getInstance().player;
        return this.isEnabled() && 
            player != null && 
            blockState != null && 
            !AuraModule.suppressesAutoToolForWallBypass() ? this.selectTool(player, blockState) : false;
    }

    @Override
    public void onDisable() {
        this.restore();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (NoClipModule.controlsBlockBreaking()) {
            this.restore();
        } else {
            Minecraft client = event.getClient();
            LocalPlayer player = client.player;
            if (player == null || client.level == null || player.isCreative() || client.gui.screen() != null || ClickGuiManager.isOpen()) {
                this.restore();
            } else if (AuraModule.suppressesAutoToolForWallBypass()) {
                this.restore();
            } else if (!client.options.keyAttack.isDown() || !player.isAlive() || player.isUsingItem()) {
                this.restore();
            } else if (this.isBreakingBlock(client)) {
                BlockHitResult blockHitResult = (BlockHitResult) client.hitResult;
                BlockState blockState = client.level.getBlockState(blockHitResult.getBlockPos());
                this.selectTool(player, blockState);
            }
        }
    }

    public ItemStack firstPersonVisibleItem() {
        return this.mode.is("Silent") && this.originalHotbarSlot >= 0 ? this.originalVisibleItem : null;
    }

    public AutoToolModule() {
        super("AutoTool", "Picks the best tool for the targeted block", ModuleCategory.PLAYER, -1);
        this.originalVisibleItem = ItemStack.EMPTY;
    }

    private boolean selectTool(LocalPlayer player, BlockState blockState) {
        if (this.borrowedTool != null && this.borrowedTool.isDone()) {
            this.borrowedTool = null;
        }
        int bestToolSlot = this.findBestToolSlot(player, blockState);
        if (this.borrowedTool == null) {
            if (InventoryActionManager.isBusy()) {
                return false;
            } else if (bestToolSlot == -1) {
                this.restore();
                return false;
            } else {
                if (this.originalHotbarSlot == -1) {
                    this.originalHotbarSlot = player.getInventory().getSelectedSlot();
                    this.originalVisibleItem = player.getMainHandItem().copy();
                }
                if (bestToolSlot < 9) {
                    this.selectHotbarTool(player, bestToolSlot);
                    return true;
                } else {
                    player.getInventory().setSelectedSlot(this.originalHotbarSlot);
                    int hotbarSlot = this.originalHotbarSlot;
                    this.borrowedTool = InventoryActionManager.borrowTool(this, bestToolSlot, hotbarSlot, () -> (this.useInventory.getValue() || 
                        blockState.is(Blocks.COBWEB)) && 
                        this.canKeepInventoryTool(player, hotbarSlot));
                    return false;
                }
            }
        } else {
            boolean var4 = keepsBorrowedTool(blockState, player.getInventory()::getItem, this.originalHotbarSlot, this.useInventory.getValue() || 
                blockState.is(Blocks.COBWEB));
            if (this.borrowedTool.isHeld() && !var4) {
                this.borrowedTool.release();
            }
            return this.borrowedTool.isHeld() && var4;
        }
    }

    private boolean isBreakingBlock(Minecraft client) {
        return client.options.keyAttack.isDown() && 
            client.hitResult != null && 
            client.hitResult.getType() == Type.BLOCK && 
            client.level != null && 
            !client.level.getBlockState(((BlockHitResult) client.hitResult).getBlockPos())
            .isAir();
    }

    private boolean canKeepInventoryTool(LocalPlayer player, int var2) {
        Minecraft client = Minecraft.getInstance();
        return client.player == player && 
            client.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            !player.isCreative() && 
            player.isAlive() && 
            !player.isUsingItem() && 
            player.getInventory()
            .getSelectedSlot() == var2 && 
            client.options.keyAttack.isDown() && 
            !AuraModule.suppressesAutoToolForWallBypass() && 
            !NoClipModule.controlsBlockBreaking();
    }

    private int findBestToolSlot(LocalPlayer player, BlockState blockState) {
        return findBestToolSlot(blockState, player.getInventory()::getItem, this.useInventory.getValue() || blockState.is(Blocks.COBWEB));
    }

    public boolean hasActiveSlotSwap() {
        return this.originalHotbarSlot >= 0 || this.borrowedTool != null;
    }

    static int findBestToolSlot(BlockState blockState, IntFunction<ItemStack> intFunction, boolean var2) {
        if (blockState.is(Blocks.COBWEB)) {
            int var3 = var2 ? 36 : 9;
            int var4 = -1;
            int var5 = -1;
            for (int index = 0; index < var3; index++) {
                ItemStack stack = (ItemStack) intFunction.apply(index);
                if (stack.is(Items.SHEARS) && var4 == -1) {
                    var4 = index;
                } else if (stack.is(ItemTags.SWORDS) && var5 == -1) {
                    var5 = index;
                }
            }
            if (var4 != -1) {
                return var4;
            }
            if (var5 != -1) {
                return var5;
            }
        }
        int var9 = var2 ? 36 : 9;
        int var10 = -1;
        float var11 = 1.0F;
        for (int index2 = 0; index2 < var9; index2++) {
            ItemStack stack2 = (ItemStack) intFunction.apply(index2);
            if (!stack2.isEmpty()) {
                float deklaifmvpSpeed = stack2.getDeklaifmvpSpeed(blockState);
                if (deklaifmvpSpeed > var11) {
                    var11 = deklaifmvpSpeed;
                    var10 = index2;
                }
            }
        }
        return var10;
    }

    public void restoreForWallBypass() {
        this.restore();
    }

    static boolean keepsBorrowedTool(BlockState blockState, IntFunction<ItemStack> intFunction, int var2, boolean var3) {
        if (var2 >= 0 && var2 < 9) {
            ItemStack stack = (ItemStack) intFunction.apply(var2);
            int bestToolSlot = findBestToolSlot(blockState, intFunction, var3);
            return !stack.isEmpty() && 
                bestToolSlot >= 0 && 
                stack.getDeklaifmvpSpeed(blockState) >= ((ItemStack) intFunction.apply(bestToolSlot)).getDeklaifmvpSpeed(blockState);
        } else {
            return false;
        }
    }

    private void restore() {
        if (this.originalHotbarSlot != -1) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (this.borrowedTool != null) {
                this.borrowedTool.release();
                if (!this.borrowedTool.isDone()) {
                    return;
                }
                this.borrowedTool = null;
            }
            if (player != null) {
                player.getInventory().setSelectedSlot(this.originalHotbarSlot);
            }
            this.originalHotbarSlot = -1;
            this.originalVisibleItem = ItemStack.EMPTY;
        }
    }
}
