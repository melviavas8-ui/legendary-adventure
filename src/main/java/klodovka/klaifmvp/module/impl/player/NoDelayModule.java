package klodovka.klaifmvp.module.impl.player;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.mixin.LivingEntityPhysicsAccessor;
import klodovka.klaifmvp.mixin.MinecraftAccountAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.movement.JumpDelay;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;

public final class NoDelayModule extends Module {

    public final BooleanSetting experienceBottlesOnly;

    private static final int DEFAULT_BLOCK_BREAK_DELAY = 5;

    private static final int DEFAULT_JUMP_DELAY = 10;

    public final BooleanSetting blockBreak;

    private LocalPlayer trackedPlayer;

    private static final int DEFAULT_RIGHT_CLICK_DELAY = 4;

    public final BooleanSetting jump = this.register(new BooleanSetting("Jump", true));

    private final JumpDelay jumpTiming;

    public final BooleanSetting jumpRandomization = this.register(new BooleanSetting("Рандомизация прыжка", true).configKey("nodelay.jumpRandomization")
        .visibleWhen(this.jump::getValue));

    public final BooleanSetting rightClick = this.register(new BooleanSetting("Right Click", false));

    @Override
    public void onDisable() {
        this.jumpTiming.reset();
        this.trackedPlayer = null;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            ((LivingEntityPhysicsAccessor) client.player).setNoJumpDelay(10);
        }
        ((MinecraftAccountAccessor) client).setRightClickDelay(4);
        if (client.gameMode != null) {
            ((GameModeBlockAccessor) client.gameMode).setDeklaifmvpDelay(5);
        }
    }

    public NoDelayModule() {
        super("NoDelay", "Removes selected player action delays", ModuleCategory.PLAYER, -1);
        this.experienceBottlesOnly = this.register(new BooleanSetting("Experience Bottles Only", false).visibleWhen(this.rightClick::getValue));
        this.blockBreak = this.register(new BooleanSetting("Block Break", false));
        this.jumpTiming = new JumpDelay();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player == null) {
            this.jumpTiming.reset();
            this.trackedPlayer = null;
        } else {
            if (this.trackedPlayer != client.player) {
                this.jumpTiming.reset();
                this.trackedPlayer = client.player;
            }
            if (this.jump.getValue()) {
                int var3 = 0;
                if (!this.jumpRandomization.getValue()) {
                    this.jumpTiming.reset();
                } else {
                    boolean var4 = client.options.keyJump.isDown() || client.player.input != null && client.player.input.keyPresses.jump();
                    var3 = this.jumpTiming.nextDelay(client.player.onGround(), var4);
                }
                ((LivingEntityPhysicsAccessor) client.player).setNoJumpDelay(var3);
            } else {
                this.jumpTiming.reset();
            }
            if (this.rightClick.getValue() && 
                (!this.experienceBottlesOnly.getValue() || 
                client.player.getMainHandItem()
                .is(Items.EXPERIENCE_BOTTLE) || 
                client.player.getOffhandItem()
                .is(Items.EXPERIENCE_BOTTLE))) {
                ((MinecraftAccountAccessor) client).setRightClickDelay(0);
            }
            if (this.blockBreak.getValue() && client.gameMode != null) {
                ((GameModeBlockAccessor) client.gameMode).setDeklaifmvpDelay(0);
            }
        }
    }
}
