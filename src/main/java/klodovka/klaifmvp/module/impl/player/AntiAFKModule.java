package klodovka.klaifmvp.module.impl.player;

import java.util.EnumSet;
import klodovka.klaifmvp.automation.ActionTickTimer;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class AntiAFKModule extends AutomationModule {

    private float lastPitch;

    private boolean orientationKnown;

    private static final float TURN_DEGREES = 3.0F;

    public final StringSetting chatText;

    public final BooleanSetting turnHead;

    public final BooleanSetting jump;

    private ClientLevel observedLevel;

    public final BooleanSetting sendChatMessage;

    private static final float ROTATION_EPSILON = 0.01F;

    private float turnDirection;

    private float lastYaw;

    private final ActionTickTimer timer;

    public final NumberSetting actionInterval = this.register(new NumberSetting("Action Interval", 20.0, 1.0, 300.0, 1.0, " s"));

    private void turnSlightly(LocalPlayer player) {
        float var2 = Mth.wrapDegrees(player.getYRot() + 3.0F * this.turnDirection);
        this.turnDirection = -this.turnDirection;
        player.setYRot(var2);
        player.setYHeadRot(var2);
        this.rememberOrientation(player);
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.reset(event.getLevel());
    }

    public AntiAFKModule() {
        super("AntiAFK", "Performs small idle actions at a configurable interval", ModuleCategory.PLAYER, -1, AutomationPriority.BACKGROUND);
        this.turnHead = this.register(new BooleanSetting("Turn Head", true));
        this.jump = this.register(new BooleanSetting("Jump", true));
        this.sendChatMessage = this.register(new BooleanSetting("Send Chat Message", false));
        this.chatText = this.register(new StringSetting("Chat Text", "Still here", 256).visibleWhen(this.sendChatMessage::getValue));
        this.timer = new ActionTickTimer();
        this.turnDirection = 1.0F;
    }

    private boolean canJumpSafely(LocalPlayer player) {
        return player.isAlive() && 
            player.onGround() && 
            !player.isPassenger() && 
            !player.isCrouching() && 
            !player.isSpectator() && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.isInWater() && 
            !player.isInLava() && 
            !player.onClimbable();
    }

    @Override
    protected void onPveDisable() {
        this.reset(null);
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset(null);
    }

    private boolean automationIsBusy() {
        AutomationCoordinator automationCoordinator = AutomationCoordinator.INSTANCE;
        return automationCoordinator.isClaimedByOther(this, AutomationResource.MOVEMENT) || 
            automationCoordinator.isClaimedByOther(this, AutomationResource.ROTATION) || 
            automationCoordinator.isClaimedByOther(this, AutomationResource.CHAT);
    }

    private boolean hasConfiguredAction() {
        return this.turnHead.getValue() || this.jump.getValue() || this.sendChatMessage.getValue() && !this.chatText.getValue().isBlank();
    }

    @Override
    protected void onPveEnable() {
        this.reset(null);
    }

    private void rememberOrientation(LocalPlayer player) {
        this.lastYaw = player.getYRot();
        this.lastPitch = player.getXRot();
        this.orientationKnown = true;
    }

    private boolean hasManualActivity(Minecraft client, LocalPlayer player) {
        boolean var3 = client.options.keyUp.isDown() || 
            client.options.keyDown.isDown() || 
            client.options.keyLeft.isDown() || 
            client.options.keyRight.isDown() || 
            client.options.keyJump.isDown() || 
            client.options.keyShift.isDown() || 
            client.options.keySprint.isDown() || 
            client.options.keyAttack.isDown() || 
            client.options.keyUse.isDown();
        if (!this.orientationKnown) {
            this.rememberOrientation(player);
            return var3;
        } else {
            boolean var4 = Math.abs(Mth.wrapDegrees(player.getYRot() - this.lastYaw)) > 0.01F || 
                Math.abs(player.getXRot() - this.lastPitch) > 0.01F;
            this.rememberOrientation(player);
            return var3 || var4;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null) {
            this.reset(null);
        } else if (level != this.observedLevel) {
            this.reset(level);
            this.rememberOrientation(player);
        } else if (client.gui.screen() != null) {
            this.timer.reset();
            this.rememberOrientation(player);
        } else {
            this.timer.advance();
            if (this.hasManualActivity(client, player)) {
                this.timer.reset();
            } else if (!this.hasConfiguredAction()) {
                this.timer.reset();
            } else {
                long var5 = ActionTickTimer.secondsToTicks(this.actionInterval.getValue());
                if (this.timer.isDue(var5) && !this.automationIsBusy()) {
                    boolean var7 = this.turnHead.getValue();
                    boolean var8 = this.jump.getValue() && this.canJumpSafely(player);
                    String var9 = this.chatText.getValue().trim();
                    boolean var10 = this.sendChatMessage.getValue() && !var9.isEmpty();
                    var enumSet = EnumSet.noneOf(AutomationResource.class);
                    if (var7) {
                        enumSet.add(AutomationResource.ROTATION);
                    }
                    if (var8) {
                        enumSet.add(AutomationResource.MOVEMENT);
                    }
                    if (var10) {
                        enumSet.add(AutomationResource.CHAT);
                    }
                    if (!enumSet.isEmpty() && AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.BACKGROUND, enumSet)) {
                        try {
                            if (var7) {
                                this.turnSlightly(player);
                            }
                            if (var8) {
                                player.jumpFromGround();
                            }
                            if (var10) {
                                player.connection.sendChat(var9);
                            }
                            this.timer.actionPerformed();
                        } finally {
                            AutomationCoordinator.INSTANCE.release(this);
                        }
                    }
                }
            }
        }
    }

    private void reset(ClientLevel observedLevel) {
        this.observedLevel = observedLevel;
        this.timer.reset();
        this.orientationKnown = false;
        this.lastYaw = 0.0F;
        this.lastPitch = 0.0F;
        this.turnDirection = 1.0F;
    }
}
