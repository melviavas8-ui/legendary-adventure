package klodovka.klaifmvp.module.impl.pve;

import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.HotbarItems;
import klodovka.klaifmvp.automation.ServerIdentity;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.TickRateLimiter;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ClanUpgradeModule extends AutomationModule {

    private boolean resourcesClaimed;

    private final TickRateLimiter actionCooldown;

    private float savedYaw;

    private int upgradeSlot;

    private boolean rotationSaved;

    private int restoreSlot;

    private Item upgradeItem;

    private BlockPos supportBlock;

    private float savedPitch;

    private final StateMachine<State> machine = new StateMachine<>(State.FIND_ITEM);

    private long lastTick;

    private void resetRuntime() {
        this.machine.reset(0L);
        this.actionCooldown.reset();
        this.upgradeSlot = -1;
        this.restoreSlot = -1;
        this.upgradeItem = null;
        this.supportBlock = null;
        this.rotationSaved = false;
        this.releaseResources();
        this.lastTick = 0L;
    }

    private void placeItem(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.supportBlock != null && 
            this.upgradeItem != null && 
            player.getMainHandItem()
            .is(this.upgradeItem) && 
            player.level()
            .getBlockState(this.supportBlock)
            .isFaceSturdy(player.level(), this.supportBlock, Direction.UP)) {
            this.rotateToward(player, Vec3.atCenterOf(this.supportBlock));
            Vec3 vector = Vec3.atCenterOf(this.supportBlock).add(0.0, 0.5, 0.0);
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(vector, Direction.UP, this.supportBlock, false));
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            this.machine.transition(State.BREAK, enteredTick);
        } else {
            this.cancelAction(player, enteredTick);
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cancelAction(Minecraft.getInstance().player, this.lastTick);
        this.resetRuntime();
    }

    private void restoreSlot(LocalPlayer player) {
        if (this.restoreSlot >= 0 && this.restoreSlot < 9) {
            HotbarItems.selectHotbar(player, this.restoreSlot);
        }
        this.restoreSlot = -1;
    }

    private void breakPlacedItem(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.supportBlock == null) {
            this.cancelAction(player, enteredTick);
        } else {
            BlockPos pos = this.supportBlock.above();
            BlockState blockState = player.level().getBlockState(pos);
            boolean var7 = this.upgradeItem == Items.TORCH ? blockState.is(Blocks.TORCH) || 
                blockState.is(Blocks.WALL_TORCH) : this.upgradeItem == Items.REDSTONE && 
                blockState.is(Blocks.REDSTONE_WIRE);
            if (!var7) {
                if (this.machine.ticksInState(enteredTick) >= 10L) {
                    this.actionCooldown.defer(enteredTick, 20L);
                    this.cancelAction(player, enteredTick);
                }
            } else {
                this.rotateToward(player, Vec3.atCenterOf(pos));
                client.gameMode.startDeklaifmvpBlock(pos, Direction.UP);
                this.actionCooldown.tryAcquire(enteredTick, 5L);
                this.machine.transition(State.COOLDOWN, enteredTick);
            }
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.cancelAction(Minecraft.getInstance().player, this.lastTick);
        this.resetRuntime();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            long lastTick = client.level.getGameTime();
            this.lastTick = lastTick;
            if (ServerAdapters.current()
                .profile() != ServerProfile.FUNTIME || 
                ServerIdentity.tabHeader(client)
                .contains("lobby") || 
                ServerIdentity.tabHeader(client)
                .contains("лобби")) {
                this.cancelAction(player, lastTick);
            } else if (client.gui.screen() == null && player.containerMenu == player.inventoryMenu && !player.isUsingItem()) {
                switch((State) this.machine.state()) {
                    case PLACE:
                        this.findItem(player, lastTick);
                        break;
                    case SELECT_ITEM:
                        this.selectItem(player, lastTick);
                        break;
                    case COOLDOWN:
                        this.placeItem(client, player, lastTick);
                        break;
                    case BREAK:
                        this.breakPlacedItem(client, player, lastTick);
                        break;
                    case FIND_ITEM:
                        if (this.machine.ticksInState(lastTick) >= 5L) {
                            this.finishAction(player, lastTick);
                        }
                }
            } else {
                this.cancelAction(player, lastTick);
            }
        }
    }

    public ClanUpgradeModule() {
        super("ClanUpgrade", "Uses the held clan-upgrade items on the block below", -1, AutomationPriority.FEATURE);
        this.actionCooldown = new TickRateLimiter();
        this.upgradeSlot = -1;
        this.restoreSlot = -1;
    }

    private void findItem(LocalPlayer player, long enteredTick) {
        if (this.actionCooldown.ready(enteredTick)) {
            int upgradeSlot = HotbarItems.findHotbar(player, stack -> stack.is(Items.TORCH) || stack.is(Items.REDSTONE));
            if (upgradeSlot < 0) {
                this.actionCooldown.defer(enteredTick, 100L);
            } else {
                BlockPos pos = player.blockPosition().below();
                if (!player.level().getBlockState(pos).isFaceSturdy(player.level(), pos, Direction.UP)) {
                    this.actionCooldown.defer(enteredTick, 20L);
                } else {
                    boolean var6 = PveManagerModule.INSTANCE.rotate.getValue() ? this.claim(AutomationResource.INVENTORY, AutomationResource.ROTATION, AutomationResource.COMBAT) : this.claim(AutomationResource.INVENTORY, AutomationResource.COMBAT);
                    if (!var6) {
                        this.actionCooldown.defer(enteredTick, 5L);
                    } else {
                        this.resourcesClaimed = true;
                        this.restoreSlot = player.getInventory().getSelectedSlot();
                        this.upgradeSlot = upgradeSlot;
                        this.upgradeItem = player.getInventory().getItem(upgradeSlot).getItem();
                        this.supportBlock = pos.immutable();
                        this.machine.transition(State.SELECT_ITEM, enteredTick);
                    }
                }
            }
        }
    }

    private void finishAction(LocalPlayer player, long enteredTick) {
        this.restoreRotation(player);
        this.restoreSlot(player);
        this.upgradeSlot = -1;
        this.upgradeItem = null;
        this.supportBlock = null;
        this.machine.transition(State.FIND_ITEM, enteredTick);
        this.releaseResources();
    }

    private void rotateToward(LocalPlayer player, Vec3 vector) {
        if (PveManagerModule.INSTANCE.rotate.getValue()) {
            if (!this.rotationSaved) {
                this.savedYaw = player.getYRot();
                this.savedPitch = player.getXRot();
                this.rotationSaved = true;
            }
            Vec3 vector2 = vector.subtract(player.getEyePosition());
            double var4 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            player.setYRot((float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F);
            player.setXRot((float) (-Math.toDegrees(Math.atan2(vector2.y, var4))));
        }
    }

    private void selectItem(LocalPlayer player, long enteredTick) {
        if (!HotbarItems.selectHotbar(player, this.upgradeSlot)) {
            this.cancelAction(player, enteredTick);
        } else {
            this.machine.transition(State.PLACE, enteredTick);
        }
    }

    private void restoreRotation(LocalPlayer player) {
        if (this.rotationSaved) {
            if (player != null) {
                player.setYRot(this.savedYaw);
                player.setXRot(this.savedPitch);
            }
            this.rotationSaved = false;
        }
    }

    private void cancelAction(LocalPlayer player, long enteredTick) {
        this.restoreRotation(player);
        this.restoreSlot(player);
        this.upgradeSlot = -1;
        this.upgradeItem = null;
        this.supportBlock = null;
        this.machine.transition(State.FIND_ITEM, enteredTick);
        this.releaseResources();
    }

    @Override
    protected void onPveDisable() {
        this.cancelAction(Minecraft.getInstance().player, this.lastTick);
        this.resetRuntime();
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime();
    }

    private void releaseResources() {
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    static enum State {

        FIND_ITEM, SELECT_ITEM, PLACE, BREAK, COOLDOWN
    }
}
