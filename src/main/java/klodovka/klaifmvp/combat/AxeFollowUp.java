package klodovka.klaifmvp.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

public final class AxeFollowUp {

    private int temporarySlot;

    private int useKeyRestoreTicks;

    private int restoreSlot = -1;

    public void releaseShieldBeforeAttack(LocalPlayer player) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null && 
            this.useKeyRestoreTicks < 0 && 
            player.isUsingItem() && 
            player.getItemBlockingWith() != null && 
            client.options.keyUse.isDown()) {
            client.gameMode.releaseUsingItem(player);
            client.options.keyUse.setDown(false);
            this.useKeyRestoreTicks = 0;
        }
    }

    private void clearRestore() {
        this.restoreSlot = -1;
        this.temporarySlot = -1;
    }

    private int findHotbarAxe(LocalPlayer player) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        if (this.isAxe(player.getInventory().getItem(selectedSlot))) {
            return selectedSlot;
        } else {
            for (int index = 0; index < 9; index++) {
                if (this.isAxe(player.getInventory().getItem(index))) {
                    return index;
                }
            }
            return -1;
        }
    }

    public AxeFollowUp() {
        this.temporarySlot = -1;
        this.useKeyRestoreTicks = -1;
    }

    public void tick(LocalPlayer player) {
        if (this.useKeyRestoreTicks >= 0 && --this.useKeyRestoreTicks < 0) {
            Minecraft.getInstance().options.keyUse.setDown(true);
        }
        if (this.restoreSlot >= 0 && player != null) {
            if (player.getInventory().getSelectedSlot() == this.temporarySlot) {
                player.getInventory().setSelectedSlot(this.restoreSlot);
            }
            this.clearRestore();
        }
    }

    public void reset(LocalPlayer player) {
        if (player != null && this.restoreSlot >= 0 && player.getInventory().getSelectedSlot() == this.temporarySlot) {
            player.getInventory().setSelectedSlot(this.restoreSlot);
        }
        this.clearRestore();
        this.useKeyRestoreTicks = -1;
    }

    private void axeFollowUp(Minecraft client, LocalPlayer player, LivingEntity entity) {
        int temporarySlot = this.findHotbarAxe(player);
        if (temporarySlot >= 0) {
            int restoreSlot = player.getInventory().getSelectedSlot();
            if (temporarySlot != restoreSlot) {
                player.getInventory().setSelectedSlot(temporarySlot);
                this.restoreSlot = restoreSlot;
                this.temporarySlot = temporarySlot;
            }
            client.gameMode.attack(player, entity);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    public boolean attack(LocalPlayer player, LivingEntity entity, boolean var3) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null && player != null && entity != null && entity.isAlive()) {
            WeaponAttack.attack(entity);
            if (var3 && entity.isBlocking()) {
                this.axeFollowUp(client, player, entity);
            }
            return true;
        } else {
            return false;
        }
    }

    private boolean isAxe(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ItemTags.AXES);
    }
}
