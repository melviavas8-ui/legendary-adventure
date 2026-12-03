package klodovka.klaifmvp.module.impl.combat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.combat.PredictedBlockCandidates;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.input.InputState;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class WebTrapModule extends Module {

    public final BooleanSetting predict;

    private final Map<BlockPos, Long> pending;

    public final BooleanSetting feetOnly;

    private final Map<BlockPos, Long> retryAfter;

    private Vec3 velocity;

    private Player target;

    private Vec3 lastPosition;

    public final ModeSetting usage = this.register(new ModeSetting("Использование", "Автоматически", "Автоматически", "По бинду"));

    private ClientLevel world;

    private final Map<BlockPos, Long> holdUntil;

    public final MouseBindSetting key = this.register(new MouseBindSetting("Кнопка", -1).visibleWhen(() -> this.usage.is("По бинду")));

    private int lastSampleTick;

    private final Map<BlockPos, Long> protectedWebs;

    void rejected(BlockPos pos, long var2) {
        this.retryAfter.put(pos.immutable(), var2 + 250L);
    }

    private void reset() {
        this.world = null;
        this.target = null;
        this.lastPosition = null;
        this.velocity = Vec3.ZERO;
        this.lastSampleTick = Integer.MIN_VALUE;
        this.pending.clear();
        this.retryAfter.clear();
        this.protectedWebs.clear();
        this.holdUntil.clear();
    }

    public boolean wantsPlacement() {
        if (!this.isEnabled()) {
            return false;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || !hasCobwebInHotbar(player.getInventory())) {
                return false;
            } else if (this.usage.is("Автоматически")) {
                return true;
            } else if (!this.key.isBound()) {
                return false;
            } else {
                int var2 = this.key.getValue();
                return BindSetting.isMouse(var2) ? InputState.isMouseButtonDown(BindSetting.rawButton(var2)) : InputState.isKeyDown(var2);
            }
        }
    }

    @Subscribe
    public void onFeatureToggle(ModuleStateChangedEvent event) {
        if (event.getFeature() instanceof CrystalAuraModule crystalAuraModule && event.isDisabled()) {
            crystalAuraModule.activateCombatExecutor();
        }
    }

    void refresh(long var1) {
        Minecraft client = Minecraft.getInstance();
        if (this.world != client.level) {
            this.reset();
            this.world = client.level;
        }
        if (client.player != null && hasCobwebInHotbar(client.player.getInventory())) {
            this.pending.entrySet().removeIf(entry -> {
                if (var1 < entry.getValue()) {
                    return false;
                } else {
                    this.retryAfter.put(entry.getKey(), var1 + 200L);
                    return true;
                }
            });
            this.retryAfter.values().removeIf(var2 -> var1 >= var2);
            this.protectedWebs.values().removeIf(var2 -> var1 >= var2);
            this.holdUntil.keySet().retainAll(this.pending.keySet());
        } else {
            this.reset();
            this.world = client.level;
        }
    }

    Player findTarget(LivingEntity entity) {
        Minecraft client = Minecraft.getInstance();
        Player target = entity instanceof Player player && this.validTarget(player) ? player : null;
        if (target == null && this.validTarget(this.target)) {
            target = this.target;
        }
        if (target == null) {
            double var10 = 64.0;
            for (Player player2 : client.level.players()) {
                double var8 = client.player.distanceToSqr(player2);
                if (this.validTarget(player2) && var8 < var10) {
                    target = player2;
                    var10 = var8;
                }
            }
        }
        if (target != this.target) {
            this.target = target;
            this.lastPosition = null;
            this.velocity = Vec3.ZERO;
            this.lastSampleTick = Integer.MIN_VALUE;
        }
        if (this.target != null && this.lastSampleTick != client.player.tickCount) {
            Vec3 vector = this.lastPosition == null ? this.target.getDeltaMovement() : this.target.position().subtract(this.lastPosition);
            this.velocity = vector.horizontalDistance() > 1.5 ? Vec3.ZERO : (this.lastPosition == null ? vector : this.velocity.scale(0.35)
                .add(vector.scale(0.65)));
            this.lastPosition = this.target.position();
            this.lastSampleTick = client.player.tickCount;
        }
        return this.target;
    }

    List<BlockPos> positions(Player player) {
        Minecraft client = Minecraft.getInstance();
        PlayerInfo playerInfo = client.player.connection.getPlayerInfo(client.player.getUUID());
        Vec3 vector = this.predict.getValue() ? PredictedBlockCandidates.prediction(this.velocity, playerInfo == null ? 0 : playerInfo.getLatency()) : Vec3.ZERO;
        Vec3 vector2 = Vec3.ZERO;
        for (int index = 1; index <= 6; index++) {
            Vec3 vector3 = vector.scale(index / 6.0);
            if (!client.level.noCollision(player, player.getBoundingBox().move(vector3).deflate(0.01))) {
                break;
            }
            vector2 = vector3;
        }
        return PredictedBlockCandidates.positions(player.getBoundingBox(), vector2, this.feetOnly.getValue());
    }

    Player combatTarget() {
        return this.wantsPlacement() && this.validTarget(this.target) ? this.target : null;
    }

    private boolean validTarget(Player player) {
        Minecraft client = Minecraft.getInstance();
        return player != null && 
            player != client.player && 
            player.isAlive() && 
            !player.isSpectator() && 
            !player.getAbilities().invulnerable && 
            client.player.distanceToSqr(player) < 64.0 && 
            !FriendManager.INSTANCE.isFriend(player.getGameProfile()
            .name()) && 
            !AntiBotModule.isBot(player);
    }

    boolean awaiting(BlockPos pos) {
        return this.pending.containsKey(pos) || this.retryAfter.containsKey(pos);
    }

    @Override
    public void onDisable() {
        this.reset();
        CrystalAuraModule crystalAuraModule = this.executor();
        if (crystalAuraModule != null) {
            crystalAuraModule.releaseCombatExecutor();
        }
    }

    boolean pendingAt(BlockPos pos) {
        return this.pending.containsKey(pos);
    }

    private CrystalAuraModule executor() {
        return ModuleManager.INSTANCE.getFeature(CrystalAuraModule.class);
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    void serverCorrected() {
        this.pending.clear();
        this.retryAfter.clear();
        this.protectedWebs.clear();
        this.holdUntil.clear();
        this.target = null;
        this.lastPosition = null;
        this.velocity = Vec3.ZERO;
        this.lastSampleTick = Integer.MIN_VALUE;
    }

    boolean protects(BlockPos pos) {
        return this.protectedWebs.containsKey(pos) || this.pending.containsKey(pos);
    }

    void placed(BlockPos pos, long var2, long var4, long var6) {
        BlockPos pos2 = pos.immutable();
        this.pending.put(pos2, var2 + var4);
        this.holdUntil.put(pos2, var2 + Math.min(var6, var4));
        this.protectedWebs.put(pos2, var2 + Math.max(4000L, var4));
    }

    boolean canRequest() {
        return this.pending.size() < 2;
    }

    void confirm(BlockPos pos, boolean var2, long var3) {
        this.holdUntil.remove(pos);
        if (this.pending.remove(pos) != null && !var2) {
            this.retryAfter.put(pos.immutable(), var3 + 250L);
        }
        if (!var2) {
            this.protectedWebs.remove(pos);
        }
    }

    @Override
    public void onEnable() {
        SnowTrapModule enabled = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
        if (enabled != null) {
            enabled.setEnabled(false);
        }
        this.reset();
        CrystalAuraModule crystalAuraModule = this.executor();
        if (crystalAuraModule != null) {
            crystalAuraModule.activateCombatExecutor();
        }
    }

    boolean hasPending() {
        return !this.pending.isEmpty();
    }

    public WebTrapModule() {
        super("WebTrap", "Покрывает противника паутиной с предугадыванием движения", ModuleCategory.COMBAT, -1);
        this.feetOnly = this.register(new BooleanSetting("Покрывать только ноги", true));
        this.predict = this.register(new BooleanSetting("Предугадывать", true));
        this.pending = new HashMap<>();
        this.retryAfter = new HashMap<>();
        this.protectedWebs = new HashMap<>();
        this.holdUntil = new HashMap<>();
        this.velocity = Vec3.ZERO;
        this.lastSampleTick = Integer.MIN_VALUE;
    }

    static boolean hasCobwebInHotbar(Container container) {
        for (int index = 0; index < Math.min(9, container.getContainerSize()); index++) {
            ItemStack item = container.getItem(index);
            if (!item.isEmpty() && item.is(Items.COBWEB)) {
                return true;
            }
        }
        return false;
    }

    boolean holdsExecutor(BlockPos pos, long var2) {
        Long var4 = this.holdUntil.get(pos);
        return var4 != null && var2 < var4 && this.pending.containsKey(pos);
    }
}
