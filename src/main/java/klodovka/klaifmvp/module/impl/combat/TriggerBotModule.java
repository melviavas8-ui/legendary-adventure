package klodovka.klaifmvp.module.impl.combat;

import java.security.SecureRandom;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.AttackBudget;
import klodovka.klaifmvp.combat.AttackInputFreeze;
import klodovka.klaifmvp.combat.CombatInteractions;
import klodovka.klaifmvp.combat.TargetRaycast;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerSyncPostEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;

public final class TriggerBotModule extends Module implements MinecraftAccess {

    public final MultiSelectSetting checks;

    private static final long FALL_WINDOW_STICKY_MS = 100L;

    private boolean wasEating;

    public final MultiSelectSetting targets = this.register(new MultiSelectSetting(
        "Targets", 
        List.of("Players", "Naked"), 
        "Players", 
        "Friends", 
        "Naked", 
        "Animals", 
        "Mobs"));

    public final NumberSetting attackRange;

    private LivingEntity currentTarget;

    public final NumberSetting minAttackDelay;

    public final BooleanSetting onlycrit;

    private boolean criticalMovementDispatch;

    private final AttackBudget attackWindow;

    private long lastFallWindowMs;

    private long currentEatingBoostDuration;

    public final BooleanSetting onlySpaceCritical;

    private long reallyWorldAttackTime;

    public final NumberSetting maxAttackDelay;

    private long lastAttackMillis;

    public final BooleanSetting throughWalls;

    private long attackDelayTime;

    private long lastEatingEndTime;

    private boolean waitingForShortCritical;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private boolean checkReturn(LocalPlayer player) {
        if (player.isDeadOrDying() && this.checks.isSelected("Disable on death")) {
            this.setEnabled(false);
            return true;
        } else if (this.checks.isSelected("Weapon only") && 
            !player.getMainHandItem()
            .is(ItemTags.AXES) && 
            !player.getMainHandItem()
            .is(ItemTags.SWORDS)) {
            return true;
        } else {
            if (this.checks.isSelected("Don't eat & hit")) {
                boolean usingItem = player.isUsingItem();
                if (usingItem) {
                    return true;
                }
            }
            return false;
        }
    }

    public TriggerBotModule() {
        super("TriggerBot", "Attacks the entity you are aiming at", ModuleCategory.COMBAT, -1);
        this.checks = this.register(new MultiSelectSetting(
            "Checks", 
            List.of("Disable on death"), 
            "Disable on death", 
            "Don't eat & hit", 
            "Weapon only", 
            "TPSSync"));
        this.attackRange = this.register(new NumberSetting("Attack Range", 3.0, 2.5, 6.0, 0.1, " blocks"));
        this.minAttackDelay = this.register(new NumberSetting("Min Delay", 0.0, 0.0, 500.0, 1.0, " ms"));
        this.maxAttackDelay = this.register(new NumberSetting("Max Delay", 0.0, 0.0, 500.0, 1.0, " ms"));
        this.onlycrit = this.register(new BooleanSetting("Only Criticals", false));
        this.onlySpaceCritical = this.register(new BooleanSetting("Smart Criticals", false));
        this.throughWalls = this.register(new BooleanSetting("Through Walls", true));
        this.attackWindow = new AttackBudget();
        this.attackDelayTime = 0L;
        this.lastAttackMillis = 0L;
        this.reallyWorldAttackTime = System.currentTimeMillis();
        this.lastFallWindowMs = 0L;
        this.wasEating = false;
        this.lastEatingEndTime = -1L;
        this.currentEatingBoostDuration = 1500L;
    }

    private boolean canAttack(LocalPlayer player) {
        if (CriticalsModule.active()) {
            this.waitingForShortCritical = false;
            return !this.checkReturn(player) && 
                CriticalsModule.ready(
                player, 
                System.currentTimeMillis() - this.reallyWorldAttackTime, 
                this.onlycrit.getValue(), 
                this.onlySpaceCritical.getValue(), 
                this.checks.isSelected("TPSSync"));
        } else {
            boolean var2 = player.input != null && player.input.keyPresses.jump() || mc.options.keyJump.isDown();
            if (!var2) {
                this.waitingForShortCritical = false;
            } else if (CombatInteractions.isWaterJumpCriticalAttempt(mc, player) || 
                !player.isInWater() && 
                CombatInteractions.isLowCeiling(mc, player) && 
                !CombatInteractions.isJumpBlockedByCeiling(mc, player)) {
                this.waitingForShortCritical = true;
            }
            if (!this.checkCooldownAndConditions(player)) {
                return false;
            } else if (this.waitingForShortCritical) {
                if (!player.isInWater() && !player.onGround() && !(player.fallDistance <= 0.0) && !(player.getDeltaMovement().y >= 0.0)) {
                    this.waitingForShortCritical = false;
                    return true;
                } else {
                    return false;
                }
            } else {
                boolean var3 = !player.onClimbable() && 
                    !player.isInWater() && 
                    !player.isInLava() && 
                    !player.isPassenger() && 
                    !CombatInteractions.isInWeb(mc, player);
                if (var3) {
                    boolean var4 = this.onlycrit.getValue() && !this.onlySpaceCritical.getValue();
                    boolean var5 = this.onlySpaceCritical.getValue();
                    if (var4) {
                        if (player.onGround()) {
                            if (CombatInteractions.isJumpBlockedByCeiling(mc, player)) {
                                return true;
                            }
                            if (System.currentTimeMillis() - this.lastFallWindowMs < 100L) {
                                return true;
                            }
                            return false;
                        }
                        if (player.hurtTime > 0) {
                            return true;
                        }
                        return this.checkFallWindow(player);
                    }
                    if (var5) {
                        if (player.onGround()) {
                            if (CombatInteractions.isJumpBlockedByCeiling(mc, player)) {
                                return true;
                            }
                            if (System.currentTimeMillis() - this.lastFallWindowMs < 100L) {
                                return true;
                            }
                            if (!var2) {
                                return true;
                            }
                            return false;
                        }
                        if (player.hurtTime > 0) {
                            return true;
                        }
                        return this.checkFallWindow(player);
                    }
                }
                return true;
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.currentTarget = null;
        this.attackWindow.reset();
        this.attackDelayTime = 0L;
        this.lastFallWindowMs = 0L;
        this.waitingForShortCritical = false;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.attackWindow.beginTick();
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null) {
            boolean usingItem = player.isUsingItem();
            if (usingItem && !this.wasEating) {
                this.wasEating = true;
            } else if (!usingItem && this.wasEating) {
                this.wasEating = false;
                this.lastEatingEndTime = System.currentTimeMillis();
                this.currentEatingBoostDuration = 1000L + (long) (Math.random() * 1500.0);
            }
            this.currentTarget = this.crosshairTarget(client, player);
        }
    }

    private LivingEntity crosshairTarget(Minecraft client, LocalPlayer player) {
        if (client.level == null) {
            return null;
        } else {
            double var3 = this.attackRange.getValue();
            if (client.crosshairPickEntity instanceof LivingEntity entity && this.isValidTarget(entity, player, var3)) {
                return entity;
            } else {
                for (Entity entity2 : client.level.entitiesForRendering()) {
                    if (entity2 instanceof LivingEntity entity3 && 
                        this.isValidTarget(entity3, player, var3) && 
                        TargetRaycast.rotationIntersectsTarget(
                        player, 
                        entity3, 
                        player.getYRot(), 
                        player.getXRot(), 
                        var3, 
                        0.0, 
                        0.2, 
                        this.throughWalls.getValue())) {
                        return entity3;
                    }
                }
                return null;
            }
        }
    }

    public LivingEntity getCurrentTarget() {
        return this.isEnabled() ? this.currentTarget : null;
    }

    public static TriggerBotModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(TriggerBotModule.class);
    }

    private void attemptAttack(LocalPlayer player) {
        LivingEntity entity = this.currentTarget;
        if (player != null && entity != null && entity.isAlive()) {
            if (!CriticalsModule.active() || 
                !this.onlycrit.getValue() || 
                this.criticalMovementDispatch || 
                CriticalsModule.isInWeb(player) || 
                player.onGround()) {
                if (this.isValidTarget(entity, player, this.attackRange.getValue())) {
                    if (this.attackWindow.canAttack(player)) {
                        long lastAttackMillis = System.currentTimeMillis();
                        if (this.attackDelayTime == 0L) {
                            long var5 = this.minAttackDelay.getValue().longValue();
                            long var7 = this.maxAttackDelay.getValue().longValue();
                            long var9 = var5;
                            if (var7 > var5) {
                                var9 = var5 + (long) (SECURE_RANDOM.nextDouble() * (var7 - var5));
                            }
                            this.attackDelayTime = lastAttackMillis + var9;
                        }
                        if (lastAttackMillis >= this.attackDelayTime) {
                            boolean var11;
                            if (!CriticalsModule.active() && !this.onlycrit.getValue() && !this.onlySpaceCritical.getValue()) {
                                var11 = this.checkCooldownAndConditions(player);
                            } else {
                                var11 = this.canAttack(player);
                            }
                            if (var11) {
                                AttackInputFreeze.markAttackImminent();
                                if (mc.gameMode != null) {
                                    mc.gameMode.attack(player, entity);
                                    this.attackWindow.sent(player);
                                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                    this.lastAttackMillis = lastAttackMillis;
                                    this.reallyWorldAttackTime = lastAttackMillis;
                                }
                                this.attackDelayTime = 0L;
                            }
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (!event.isPost() && !CriticalsModule.active()) {
            this.attemptAttack(event.getPlayer());
        }
    }

    @Override
    public void onDisable() {
        this.currentTarget = null;
        this.attackWindow.reset();
        this.attackDelayTime = 0L;
        this.lastFallWindowMs = 0L;
        this.waitingForShortCritical = false;
        AttackInputFreeze.reset();
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onPlayerSyncPost(PlayerSyncPostEvent event) {
        if (event.getPlayer() == mc.player && CriticalsModule.active() && this.onlycrit.getValue()) {
            LocalPlayer player = event.getPlayer();
            if (player != null && !player.onGround() && !CriticalsModule.isInWeb(player)) {
                this.criticalMovementDispatch = true;
                try {
                    this.attemptAttack(player);
                } finally {
                    this.criticalMovementDispatch = false;
                }
            }
        }
    }

    private boolean checkFallWindow(LocalPlayer player) {
        if (this.isFallWindow(player)) {
            this.lastFallWindowMs = System.currentTimeMillis();
            return true;
        } else {
            return false;
        }
    }

    private boolean isFallWindow(LocalPlayer player) {
        boolean var2 = player.getDeltaMovement().y < 0.0;
        return player.fallDistance > 0.0 && var2;
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST && 
            (event.getPacket() instanceof Pos || 
            event.getPacket() instanceof PosRot) && 
            CriticalsModule.active() && 
            this.onlycrit.getValue()) {
            LocalPlayer player = mc.player;
            if (player != null && !player.onGround() && !CriticalsModule.isInWeb(player)) {
                this.criticalMovementDispatch = true;
                try {
                    this.attemptAttack(player);
                } finally {
                    this.criticalMovementDispatch = false;
                }
            }
        }
    }

    private boolean isValidTarget(LivingEntity entity, LocalPlayer player, double var3) {
        if (entity == player) {
            return false;
        } else if (entity.tickCount < 3) {
            return false;
        } else if (player.distanceTo(entity) > var3) {
            return false;
        } else {
            if (entity instanceof Player player2) {
                if (AntiBotModule.isBot(player2)) {
                    return false;
                }
                if (!this.targets.isSelected("Friends") && FriendManager.INSTANCE.isFriend(player2.getGameProfile().name())) {
                    return false;
                }
                if (player2.getGameProfile().name().equalsIgnoreCase(player.getGameProfile().name())) {
                    return false;
                }
                if (player2.getArmorValue() == 0 && !this.targets.isSelected("Naked")) {
                    return false;
                }
                if (!this.targets.isSelected("Players")) {
                    return false;
                }
            }
            if ((entity instanceof Monster || 
                entity instanceof Phantom || 
                entity instanceof Bat || 
                entity instanceof Shulker || 
                entity instanceof Villager) && 
                !this.targets.isSelected("Mobs")) {
                return false;
            } else {
                return (entity instanceof Animal || 
                    entity instanceof AmbientCreature) && 
                    !this.targets.isSelected("Animals") ? false : !entity.isInvulnerable() && 
                    entity.isAlive() && 
                    !(entity instanceof ArmorStand);
            }
        }
    }

    private boolean checkCooldownAndConditions(LocalPlayer player) {
        return this.checkReturn(player) ? false : player.getAttackStrengthScale(this.checks.isSelected("TPSSync") ? 1.0F : 0.0F) >= 0.85F;
    }

    @Subscribe
    public void onMotionPost(PlayerPositionSentEvent event) {
        if (event.isMovementAllowed() && CriticalsModule.active() && this.onlycrit.getValue()) {
            LocalPlayer player = mc.player;
            if (player != null && !player.onGround() && !CriticalsModule.isInWeb(player)) {
                this.criticalMovementDispatch = true;
                try {
                    this.attemptAttack(player);
                } finally {
                    this.criticalMovementDispatch = false;
                }
            }
        }
    }
}
