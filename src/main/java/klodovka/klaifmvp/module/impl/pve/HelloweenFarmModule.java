package klodovka.klaifmvp.module.impl.pve;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.mining.HalloweenProgress;
import klodovka.klaifmvp.automation.mining.HalloweenTargets;
import klodovka.klaifmvp.automation.mining.MiningCandidates;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.ModuleEnableException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class HelloweenFarmModule extends AutomationModule {

    private int targetSince;

    private final NavigationService navigator;

    private final HalloweenProgress progress = new HalloweenProgress(Path.of("Daamky", "helloween.json"));

    private boolean navigationActive;

    private boolean issuingDig;

    private int nextAction;

    private String nickname;

    private Vec3 lastNavigationPosition;

    private BlockPos completed;

    private BlockPos navigationGoal;

    private final Set<BlockPos> unavailable = new HashSet<>();

    private final Set<BlockPos> triedApproaches;

    private int tick;

    private boolean digging;

    private BlockPos target;

    private int lastNavigationTick;

    private int digSince;

    private int navigationStallTicks;

    @Subscribe(priority = -1000)
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacket() instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
            Action action = serverboundPlayerActionPacket.getAction();
            if (action == Action.START_DEKLAIFMVP_BLOCK || action == Action.STOP_DEKLAIFMVP_BLOCK) {
                if (event.getPhase() == Phase.PRE) {
                    if (!this.issuingDig || 
                        this.target == null || 
                        this.completed != null || 
                        !serverboundPlayerActionPacket.getPos()
                        .equals(this.target) || 
                        this.progress.contains(this.nickname, this.target)) {
                        event.cancel();
                    }
                } else if (this.issuingDig && 
                    this.target != null && 
                    serverboundPlayerActionPacket.getPos()
                    .equals(this.target) && 
                    (action == Action.STOP_DEKLAIFMVP_BLOCK || 
                    Minecraft.getInstance().player.isCreative())) {
                    this.completed = this.target.immutable();
                }
            }
        }
    }

    @Override
    protected void onPveEnable() {
        this.nickname = Minecraft.getInstance().player.getGameProfile().name();
        this.unavailable.clear();
        this.target = null;
        this.completed = null;
        this.digging = false;
        this.tick = this.nextAction = 0;
        this.navigationActive = false;
        this.lastNavigationTick = -40;
        this.navigationStallTicks = 0;
        this.lastNavigationPosition = null;
        this.navigationGoal = null;
        this.triedApproaches.clear();
        ChatMessages.info("Helloween Farm: " + this.nickname + " — собрано " + this.progress.count(this.nickname) + "/34");
    }

    private void stopNavigation() {
        if (this.navigationActive) {
            try {
                this.navigator.end();
            } catch (LinkageError | RuntimeException failure) {
            }
            this.navigationActive = false;
            this.navigationGoal = null;
        }
    }

    private ModuleEnableException reject(String var1) {
        ChatMessages.error("Helloween Farm: " + var1);
        return new ModuleEnableException(var1);
    }

    @Override
    protected void onPveDisable() {
        this.saveCompleted();
        this.stopDigging();
        this.stopNavigation();
        this.target = this.completed = null;
    }

    @Subscribe
    public void afterMovement(PlayerPositionSentEvent event) {
        if (event.isMovementAllowed() && this.target != null && this.completed == null && this.tick >= this.nextAction) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.gameMode != null && client.gui.screen() == null) {
                BlockHitResult blockHitResult = this.hit();
                if (blockHitResult != null) {
                    Vec3 vector = client.player.getEyePosition().add(client.player.getLookAngle().scale(Math.sqrt(this.reachSqr())));
                    BlockHitResult blockHitResult2 = client.level.clip(new ClipContext(
                        client.player.getEyePosition(), 
                        vector, 
                        Block.OUTLINE, 
                        Fluid.NONE, 
                        client.player));
                    if (blockHitResult2.getType() == Type.BLOCK && blockHitResult2.getBlockPos().equals(this.target)) {
                        this.issuingDig = true;
                        try {
                            if (!this.digging) {
                                this.digging = true;
                                this.digSince = this.tick;
                                client.gameMode.startDeklaifmvpBlock(this.target, blockHitResult.getDirection());
                            } else {
                                client.gameMode.continueDeklaifmvpBlock(this.target, blockHitResult.getDirection());
                            }
                            client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        } finally {
                            this.issuingDig = false;
                        }
                    }
                }
            }
        }
    }

    public HelloweenFarmModule() {
        super("Helloween Farm", "Собирает 34 головы Halloween с отдельным прогрессом для каждого ника", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.NAVIGATION, AutomationResource.COMBAT);
        this.navigator = NavigationService.INSTANCE;
        this.triedApproaches = new HashSet<>();
    }

    private boolean isHead(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && HalloweenTargets.contains(pos) && level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.PLAYER_HEAD);
    }

    private void selectTarget() {
        Minecraft client = Minecraft.getInstance();
        this.target = HalloweenTargets.nextTarget(client.player.position(), pos -> !this.progress.contains(this.nickname, pos) && 
            !this.unavailable.contains(pos))
            .orElse(null);
        this.targetSince = this.tick;
        this.lastNavigationTick = this.tick - 40;
        this.navigationStallTicks = 0;
        this.lastNavigationPosition = client.player.position();
        this.navigationGoal = null;
        this.triedApproaches.clear();
        if (this.target == null) {
            ChatMessages.error("Helloween Farm: оставшиеся головы недоступны. Прогресс сохранён; повторно включите для новой попытки");
            this.setEnabled(false);
        }
    }

    // $VF: Removed empty exception range
    private boolean saveCompleted() {
        if (this.completed == null) {
            return true;
        } else {
            BlockPos pos = this.completed;
            this.completed = null;
            try {
                this.progress.record(this.nickname, pos);
                ChatMessages.info("Helloween Farm: " + this.progress.count(this.nickname) + "/34 — " + HalloweenTargets.key(pos));
                return true;
            } catch (IOException failure) {
                ChatMessages.error("Helloween Farm: не удалось сохранить прогресс: " + failure.getMessage());
                return false;
            }
        }
    }

    private void stopDigging() {
        if (this.digging && Minecraft.getInstance().gameMode != null) {
            Minecraft.getInstance().gameMode.stopDeklaifmvpBlock();
        }
        this.digging = false;
    }

    private static Vec3 aim(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0, 0.25, 0.0);
    }

    @Override
    protected void validatePveEnable() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            throw this.reject("Сначала зайдите на сервер");
        } else if (!this.navigator.isAvailable()) {
            throw this.reject("Для автоматического маршрута нужен Baritone");
        } else {
            try {
                this.progress.load();
            } catch (IOException failure) {
                throw this.reject("Не удалось прочитать Daamky/helloween.json: " + failure.getMessage());
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    @Subscribe
    public void onTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            this.tick++;
            if (player != null && 
                client.level != null && 
                client.gameMode != null && 
                player.isAlive() && 
                this.nickname.equalsIgnoreCase(player.getGameProfile()
                .name())) {
                if (this.completed != null) {
                    if (!this.saveCompleted()) {
                        this.setEnabled(false);
                        return;
                    }
                    this.stopDigging();
                    this.target = null;
                    this.nextAction = this.tick + 6;
                }
                if (this.progress.count(this.nickname) == HalloweenTargets.POSITIONS.size()) {
                    ChatMessages.info("Helloween Farm: все 34 головы собраны для " + this.nickname);
                    this.setEnabled(false);
                } else if (client.gui.screen() == null && this.tick >= this.nextAction) {
                    if (this.target == null) {
                        this.selectTarget();
                    }
                    if (this.target != null) {
                        if (client.level.hasChunkAt(this.target) && !this.isHead(this.target)) {
                            this.skip("В точке нет player_head");
                        } else {
                            if (this.hit() != null) {
                                this.stopNavigation();
                                Vec3 vector = aim(this.target).subtract(player.getEyePosition());
                                player.setYRot((float) Math.toDegrees(Math.atan2(-vector.x, vector.z)));
                                player.setXRot((float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z)))));
                            } else {
                                this.stopDigging();
                                this.walkToTarget();
                            }
                            if (this.digging && this.tick - this.digSince > 120) {
                                this.skip("Не удалось завершить один цикл ломания головы");
                            }
                        }
                    }
                } else {
                    this.stopDigging();
                    this.stopNavigation();
                }
            } else {
                this.setEnabled(false);
            }
        }
    }

    private BlockHitResult hit() {
        return this.target == null ? null : this.headHit(this.target);
    }

    private double reachSqr() {
        double var1 = Math.max(0.0, Minecraft.getInstance().player.blockInteractionRange() - 0.15);
        return var1 * var1;
    }

    private BlockHitResult headHit(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (this.isHead(pos) && !(client.player.getEyePosition().distanceToSqr(aim(pos)) > this.reachSqr())) {
            BlockHitResult blockHitResult = client.level.clip(new ClipContext(
                client.player.getEyePosition(), 
                aim(pos), 
                Block.OUTLINE, 
                Fluid.NONE, 
                client.player));
            return blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos) ? blockHitResult : null;
        } else {
            return null;
        }
    }

    private void walkToTarget() {
        Minecraft client = Minecraft.getInstance();
        if (!this.navigator.isAvailable()) {
            ChatMessages.error("Helloween Farm: Baritone недоступен");
            this.setEnabled(false);
        } else {
            try {
                if (!this.navigationActive) {
                    this.navigator.beginParkour();
                    this.navigationActive = true;
                }
                Vec3 lastNavigationPosition = client.player.position();
                if (this.lastNavigationPosition != null && !(lastNavigationPosition.distanceToSqr(this.lastNavigationPosition) < 0.0025)) {
                    this.navigationStallTicks = 0;
                    this.lastNavigationPosition = lastNavigationPosition;
                } else {
                    this.navigationStallTicks++;
                }
                boolean var3 = this.navigationStallTicks >= 100 && this.tick - this.lastNavigationTick >= 100;
                boolean var4 = this.target.equals(this.navigationGoal);
                boolean var5 = this.navigationGoal != null && 
                    !var4 && 
                    !this.navigator.isPathing() && 
                    this.tick - this.lastNavigationTick >= 40 && 
                    this.approachPositions()
                    .stream()
                    .anyMatch(pos -> lastNavigationPosition.distanceToSqr(Vec3.atBottomCenterOf(pos)) < 0.8);
                if (this.navigationGoal == null || var3 || var5 || var4 && client.level.hasChunkAt(this.target)) {
                    if (var5) {
                        this.approachPositions()
                            .stream()
                            .filter(pos2 -> lastNavigationPosition.distanceToSqr(Vec3.atBottomCenterOf(pos2)) < 0.8)
                            .forEach(this.triedApproaches::add);
                    }
                    List<BlockPos> posList = client.level.hasChunkAt(this.target) ? this.approachPositions() : List.of();
                    if (client.level.hasChunkAt(this.target) && 
                        posList.isEmpty() || 
                        var3 && 
                        var4 && 
                        !client.level.hasChunkAt(this.target)) {
                        this.skip("No reachable approach without breaking blocks");
                        return;
                    }
                    if (this.navigationGoal != null) {
                        this.navigator.cancel();
                    }
                    if (client.level.hasChunkAt(this.target)) {
                        this.navigationGoal = (BlockPos) posList.getFirst();
                        this.navigator.pathToAny(posList);
                    } else {
                        this.navigationGoal = this.target;
                        this.navigator.pathTo(this.target, 2);
                    }
                    this.lastNavigationTick = this.tick;
                    this.navigationStallTicks = 0;
                    this.lastNavigationPosition = lastNavigationPosition;
                }
                if (this.tick - this.targetSince > 2400) {
                    this.skip("Baritone не дошёл до головы");
                }
            } catch (LinkageError | RuntimeException failure) {
                this.skip("Ошибка навигации: " + failure.getClass().getSimpleName());
            }
        }
    }

    private List<BlockPos> approachPositions() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        return MiningCandidates.candidates(
            this.target, 
            player.position(), 
            player.getEyeY() - player.getY(), 
            Math.sqrt(this.reachSqr()), 
            vector -> {
            if (!level.hasChunkAt(BlockPos.containing(vector))) {
                return false;
            } else {
                AABB bounds = player.getBoundingBox().move(vector.subtract(player.position()));
                return !level.getBlockState(BlockPos.containing(vector)
                    .below())
                    .isAir() && 
                    level.getWorldBorder()
                    .isWithinBounds(bounds) && 
                    level.noCollision(player, bounds) && 
                    !level.noCollision(player, bounds.move(0.0, -0.1, 0.0));
            }
        }, vector2 -> true).stream().filter(pos -> !this.triedApproaches.contains(pos)).toList();
    }

    private void skip(String var1) {
        ChatMessages.error("Helloween Farm: " + var1 + " — " + HalloweenTargets.key(this.target) + "; не отмечено собранным");
        this.unavailable.add(this.target);
        this.stopDigging();
        this.stopNavigation();
        this.target = null;
    }
}
