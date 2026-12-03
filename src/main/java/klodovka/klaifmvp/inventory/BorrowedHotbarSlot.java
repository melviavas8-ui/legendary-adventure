package klodovka.klaifmvp.inventory;

import java.util.function.BooleanSupplier;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.module.Module;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public final class BorrowedHotbarSlot implements MinecraftAccess {

    private boolean releaseRequested;

    private ItemStack originalItem = ItemStack.EMPTY;

    private final LocalPlayer player;

    private final int hotbarSlot;

    private int settleTicks;

    private final int sourceSlot;

    private final ClientLevel level;

    private ItemStack toolItem = ItemStack.EMPTY;

    private final Module owner;

    private final ClientPacketListener connection;

    private Phase phase = Phase.EQUIPPING;

    private final BooleanSupplier keepEquipped;

    public boolean isHeld() {
        return this.phase == Phase.HELD && !this.releaseRequested && this.settleTicks == 0;
    }

    boolean begin() {
        if (this.player != null && this.sourceSlot >= 9 && this.sourceSlot < 36 && this.hotbarSlot >= 0 && this.hotbarSlot < 9) {
            this.originalItem = this.player.getInventory().getItem(this.hotbarSlot).copy();
            this.toolItem = this.player.getInventory().getItem(this.sourceSlot).copy();
            if (this.toolItem.isEmpty()) {
                return false;
            } else {
                boolean var1 = InventoryActionManager.swapSlots(this.owner, this.sourceSlot, this.menuHotbarSlot(), true, false, var1x -> {
                    this.phase = var1x ? Phase.HELD : Phase.DONE;
                    this.settleTicks = var1x ? 1 : 0;
                });
                if (var1 && mc.gameMode != null) {
                    mc.gameMode.stopDeklaifmvpBlock();
                }
                return var1;
            }
        } else {
            return false;
        }
    }

    private void tryReturn() {
        if (this.settleTicks <= 0 && 
            mc.player == this.player && 
            mc.level == this.level && 
            this.player.connection == this.connection && 
            this.player.containerMenu == this.player.inventoryMenu && 
            mc.gui.screen() == null && 
            !InventoryActionManager.isBusy()) {
            if (ItemStack.matches(this.originalItem, this.player.getInventory()
                .getItem(this.sourceSlot)) && 
                isBorrowedTool(this.toolItem, this.player.getInventory()
                .getItem(this.hotbarSlot))) {
                this.phase = Phase.RETURNING;
                boolean var1 = InventoryActionManager.swapSlots(this.owner, this.sourceSlot, this.menuHotbarSlot(), true, true, var1x -> {
                    this.phase = var1x ? Phase.SETTLING : Phase.HELD;
                    this.settleTicks = var1x ? 1 : 0;
                });
                if (!var1) {
                    this.phase = Phase.HELD;
                } else if (mc.gameMode != null) {
                    mc.gameMode.stopDeklaifmvpBlock();
                }
            } else {
                this.phase = Phase.DONE;
            }
        }
    }

    private int menuHotbarSlot() {
        return 36 + this.hotbarSlot;
    }

    BorrowedHotbarSlot(Module owner, int sourceSlot, int hotbarSlot, BooleanSupplier keepEquipped) {
        this.owner = owner;
        this.sourceSlot = sourceSlot;
        this.hotbarSlot = hotbarSlot;
        this.keepEquipped = keepEquipped;
        this.player = mc.player;
        this.level = mc.level;
        this.connection = this.player == null ? null : this.player.connection;
    }

    void tick() {
        if (mc.player != this.player || mc.level != this.level || this.player == null || this.player.connection != this.connection) {
            InventoryActionManager.cancelSlotSwap(this.owner);
            this.phase = Phase.DONE;
        } else if (this.phase == Phase.SETTLING) {
            if (--this.settleTicks <= 0) {
                this.phase = Phase.DONE;
            }
        } else {
            if (this.settleTicks > 0) {
                this.settleTicks--;
            }
            if (!this.owner.isEnabled() || !this.keepEquipped.getAsBoolean()) {
                this.releaseRequested = true;
            }
            if (this.releaseRequested) {
                this.release();
            }
        }
    }

    public boolean isTransitioning() {
        return !this.isDone() && (this.phase != Phase.HELD || this.releaseRequested || this.settleTicks > 0);
    }

    boolean ownsMenuSlot(int var1) {
        return var1 == this.sourceSlot || var1 == this.menuHotbarSlot();
    }

    static boolean isBorrowedTool(ItemStack stack, ItemStack stack2) {
        if (stack2.isEmpty()) {
            return true;
        } else if (stack.isEmpty()) {
            return false;
        } else {
            ItemStack stack3 = stack2.copy();
            if (stack3.isDamageableItem()) {
                stack3.setDamageValue(stack.getDamageValue());
            }
            return ItemStack.matches(stack, stack3);
        }
    }

    public boolean isDone() {
        return this.phase == Phase.DONE;
    }

    public void release() {
        this.releaseRequested = true;
        if (this.phase == Phase.EQUIPPING) {
            InventoryActionManager.cancelSlotSwap(this.owner);
        }
        if (this.phase == Phase.HELD) {
            this.tryReturn();
        }
    }

    static enum Phase {

        EQUIPPING, HELD, RETURNING, SETTLING, DONE
    }
}
