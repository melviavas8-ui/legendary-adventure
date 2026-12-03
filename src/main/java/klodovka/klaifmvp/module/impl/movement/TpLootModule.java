package klodovka.klaifmvp.module.impl.movement;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.exploit.TeleportController;
import klodovka.klaifmvp.exploit.UndergroundClip;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class TpLootModule extends Module implements MinecraftAccess {

    private UUID targetId;

    private Vec3 origin;

    public final NumberSetting radius;

    private static final Set<Item> VALUABLES = Set.of(
        Items.TOTEM_OF_UNDYING, 
        Items.CRYING_OBSIDIAN, 
        Items.ENCHANTED_GOLDEN_APPLE, 
        Items.GOLDEN_APPLE, 
        Items.ELYTRA, 
        Items.NAME_TAG, 
        Items.NETHERITE_INGOT, 
        Items.NETHERITE_CHESTPLATE, 
        Items.NETHERITE_HELMET, 
        Items.NETHERITE_BOOTS, 
        Items.NETHERITE_LEGGINGS, 
        Items.NETHERITE_SWORD, 
        Items.PLAYER_HEAD);

    private int stateTicks;

    private int scanCooldown;

    private volatile boolean rolledBack;

    private int chargeTicks;

    private int collectTicks;

    private long homeAt;

    public final ModeSetting returnMode = this.register(new ModeSetting("Возврат", "Назад", "Назад", "/home", "Никуда"));

    private State state;

    private int cooldown;

    public final NumberSetting stepDelay;

    private ClientLevel world;

    private final Set<UUID> skipped;

    private int targetEntityId;

    private boolean collectedBatch;

    private Vec3 landing;

    private Vec3 position;

    private double voidY;

    public final NumberSetting homeDelay = this.register(new NumberSetting(
        "Задержка /home", 
        100.0, 
        50.0, 
        1000.0, 
        50.0, 
        " ms").visibleWhen(() -> this.returnMode.is("/home")));

    private void search() {
        if (this.scanCooldown-- <= 0) {
            this.scanCooldown = 3;
            ItemEntity target = this.findTarget();
            if (target == null) {
                if (this.collectedBatch) {
                    this.finishBatch();
                }
            } else {
                this.targetId = target.getUUID();
                this.targetEntityId = target.getId();
                this.collectedBatch = true;
                this.cooldown = 0;
                this.transition(State.TRAVEL);
            }
        }
    }

    private boolean loaded(Vec3 vector) {
        return this.world.hasChunk(SectionPos.blockToSectionCoord(vector.x), SectionPos.blockToSectionCoord(vector.z));
    }

    private static int charge(double var0) {
        return UndergroundClip.packetsFor(var0) + 2;
    }

    private void travelToItem() {
        ItemEntity itemEntity = this.target();
        if (itemEntity != null && this.reachable(itemEntity.position()) && this.hasInventorySpace(itemEntity.getItem())) {
            if (this.travel(itemEntity.position())) {
                this.landing = this.findLanding(itemEntity);
                if (this.landing == null) {
                    this.abandonTarget();
                    return;
                }
                this.chargeTicks = charge(this.landing.y - this.voidY);
                this.transition(State.ASCEND);
            }
        } else {
            this.abandonTarget();
        }
    }

    public boolean controlsMovement() {
        return this.isEnabled() && !this.rolledBack && this.state != State.IDLE && this.state != State.STANDBY;
    }

    private boolean hasInventorySpace(ItemStack stack) {
        for (int index = 0; index < 36; index++) {
            ItemStack item = mc.player.getInventory().getItem(index);
            if (item.isEmpty() || ItemStack.isSameItemSameComponents(item, stack) && item.getCount() < item.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private void skipTarget() {
        if (this.targetId != null) {
            if (this.skipped.size() >= 512) {
                this.skipped.remove(this.skipped.iterator().next());
            }
            this.skipped.add(this.targetId);
        }
    }

    @Subscribe
    public void onTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (this.rolledBack) {
                this.fail("TpLoot: сервер откатил позицию, сбор остановлен.");
            } else {
                LocalPlayer player = mc.player;
                if (this.world == null || mc.level != this.world || player == null || !player.isAlive()) {
                    this.setEnabled(false);
                } else if (!canFly(player)) {
                    this.fail("TpLoot: полёт отключён, сбор остановлен.");
                } else if (TeleportController.get().isRunning()) {
                    this.fail("TpLoot: управление передано команде .tp.");
                } else if (!mc.isPaused()) {
                    this.stateTicks++;
                    if (this.state != State.SEARCH && this.state != State.STANDBY && this.state != State.HOME && this.stateTicks > 200) {
                        this.fail("TpLoot: маршрут недоступен или чанки не загружаются. Сбор остановлен.");
                    } else {
                        switch(this.state) {
                            case TRAVEL:
                                if (this.scanCooldown-- <= 0) {
                                    this.scanCooldown = 4;
                                    if (this.findTarget() != null) {
                                        this.origin = this.position = player.position();
                                        if (player.onGround() || this.position.y - this.voidY > 190.0) {
                                            return;
                                        }
                                        this.skipped.clear();
                                        this.chargeTicks = charge(this.position.y - this.voidY);
                                        this.transition(State.DESCEND);
                                    }
                                }
                                break;
                            case ASCEND:
                                if (this.chargeTicks-- <= 0) {
                                    this.clip(new Vec3(this.position.x, this.voidY, this.position.z), State.SEARCH);
                                }
                                break;
                            case SEARCH:
                                this.search();
                                break;
                            case RETURN_ASCEND:
                                this.travelToItem();
                                break;
                            case STANDBY:
                                this.ascendToItem();
                                break;
                            case RETURN_TRAVEL:
                                this.collect();
                                break;
                            case COLLECT:
                                if (this.travel(this.origin)) {
                                    this.chargeTicks = charge(this.origin.y - this.voidY);
                                    this.transition(State.RETURN_ASCEND);
                                }
                                break;
                            case HOME:
                                if (!this.isFree(this.origin)) {
                                    this.fail("TpLoot: исходная позиция занята блоками. Вы остались под бедроком.");
                                    return;
                                }
                                if (this.chargeTicks-- <= 0) {
                                    this.clip(this.origin, State.STANDBY);
                                    this.collectedBatch = false;
                                    this.hold(player);
                                    ChatMessages.success("TpLoot: сбор завершён, вернулись назад.");
                                }
                                break;
                            case DESCEND:
                                if (System.nanoTime() >= this.homeAt && mc.getConnection() != null) {
                                    mc.getConnection().sendCommand("home home");
                                    ChatMessages.info("TpLoot: сбор завершён, отправлено /home home.");
                                    this.setEnabled(false);
                                    return;
                                }
                        }
                        if (this.controlsMovement()) {
                            this.hold(player);
                        }
                    }
                }
            }
        }
    }

    private static boolean canFly(LocalPlayer player) {
        return (player.getAbilities().mayfly || player.isCreative()) && player.getAbilities().flying;
    }

    private void ascendToItem() {
        ItemEntity itemEntity = this.target();
        if (itemEntity != null && this.reachable(itemEntity.position())) {
            if (!(Math.hypot(itemEntity.getX() - this.landing.x, itemEntity.getZ() - this.landing.z) > 0.6) && 
                !(Math.abs(itemEntity.getY() - this.landing.y) > 1.0) && 
                this.isFree(this.landing)) {
                if (this.chargeTicks-- <= 0) {
                    this.clip(this.landing, State.COLLECT);
                    this.collectTicks = 0;
                }
            } else {
                this.transition(State.TRAVEL);
            }
        } else {
            this.abandonTarget();
        }
    }

    private static int priority(Item item) {
        if (item == Items.PLAYER_HEAD) {
            return 10;
        } else if (item == Items.ENCHANTED_GOLDEN_APPLE) {
            return 8;
        } else if (item != Items.TOTEM_OF_UNDYING && item != Items.ELYTRA) {
            return item == Items.NETHERITE_INGOT ? 4 : 1;
        } else {
            return 5;
        }
    }

    private ItemEntity target() {
        if (this.targetId == null) {
            return null;
        } else {
            return this.world.getEntity(this.targetEntityId) instanceof ItemEntity itemEntity && 
                this.targetId.equals(itemEntity.getUUID()) && 
                this.valid(itemEntity) ? itemEntity : null;
        }
    }

    private Vec3 findLanding(ItemEntity itemEntity) {
        Vec3 vector = itemEntity.position();
        if (this.isFree(vector)) {
            return vector;
        } else {
            for (double var6 : new double[] { 0.0, -0.5, 0.5 }) {
                for (double var11 : new double[] { 0.0, -0.35, 0.35 }) {
                    for (double var16 : new double[] { 0.0, -0.35, 0.35 }) {
                        Vec3 vector2 = vector.add(var11, var6, var16);
                        if (this.reachable(vector2) && this.isFree(vector2)) {
                            return vector2;
                        }
                    }
                }
            }
            return null;
        }
    }

    private void transition(State state) {
        this.state = state;
        this.stateTicks = 0;
    }

    private void collect() {
        if (this.target() == null) {
            this.retreat();
        } else if (++this.collectTicks >= 40 || !this.hasInventorySpace(this.target().getItem())) {
            this.skipTarget();
            this.retreat();
        }
    }

    @Override
    public void onEnable() {
        this.reset();
        if (mc.player != null && mc.level != null) {
            LocalPlayer player = mc.player;
            if (!canFly(player) || player.onGround()) {
                this.fail("TpLoot: для использования нужно взлететь на /fly.");
            } else if (TeleportController.get().isRunning()) {
                this.fail("TpLoot: сначала остановите .tp командой .tp stop.");
            } else {
                this.world = mc.level;
                this.origin = this.position = player.position();
                this.voidY = UndergroundClip.undergroundY(player, this.world);
                if (!(this.position.y < this.world.getMinY()) && !(this.position.y - this.voidY > 190.0)) {
                    this.chargeTicks = charge(this.position.y - this.voidY);
                    this.transition(State.DESCEND);
                    ChatMessages.info("TpLoot: подготовка клипа и спуск под бедрок.");
                } else {
                    this.fail("TpLoot: начните над бедроком и не выше предела клипа .tp.");
                }
            }
        } else {
            this.fail("TpLoot: сначала зайдите в мир.");
        }
    }

    private void fail(String var1) {
        ChatMessages.error(var1);
        this.setEnabled(false);
    }

    private void abandonTarget() {
        this.skipTarget();
        this.targetId = null;
        this.landing = null;
        this.scanCooldown = 0;
        this.transition(State.SEARCH);
    }

    private boolean valid(ItemEntity itemEntity) {
        return itemEntity.isAlive() && 
            !itemEntity.getItem()
            .isEmpty() && 
            !this.skipped.contains(itemEntity.getUUID()) && 
            VALUABLES.contains(itemEntity.getItem()
            .getItem());
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    private void retreat() {
        this.targetId = null;
        this.landing = null;
        this.scanCooldown = 0;
        this.clip(new Vec3(this.position.x, this.voidY, this.position.z), State.SEARCH);
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
            this.controlsMovement() && 
            (event.getPacket() instanceof ServerboundMovePlayerPacket || 
            event.getPacket() instanceof ServerboundClientTickEndPacket)) {
            event.cancel();
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
            this.controlsMovement() && 
            event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.rolledBack = true;
        }
    }

    private boolean isFree(Vec3 vector) {
        return this.loaded(vector) && this.world.noCollision(mc.player, mc.player.getDimensions(Pose.STANDING).makeBoundingBox(vector));
    }

    private ItemEntity findTarget() {
        ItemEntity itemEntity = null;
        double var2 = -Double.MAX_VALUE;
        Vec3 vector = mc.player.position();
        double var5 = this.radius.getValue() * this.radius.getValue();
        for (Entity entity : this.world.entitiesForRendering()) {
            if (entity instanceof ItemEntity itemEntity2 && this.valid(itemEntity2)) {
                double var10 = itemEntity2.getX() - vector.x;
                double var12 = itemEntity2.getZ() - vector.z;
                double var14 = var10 * var10 + var12 * var12;
                if (!(var14 > var5) && this.reachable(itemEntity2.position()) && this.hasInventorySpace(itemEntity2.getItem())) {
                    double var16 = priority(itemEntity2.getItem().getItem()) * 10000.0 - var14;
                    if (var16 > var2) {
                        var2 = var16;
                        itemEntity = itemEntity2;
                    }
                }
            }
        }
        return itemEntity;
    }

    private void clip(Vec3 position, State state) {
        UndergroundClip.clip(this.position, position);
        this.position = position;
        this.transition(state);
    }

    private boolean travel(Vec3 vector) {
        double var2 = vector.x - this.position.x;
        double var4 = vector.z - this.position.z;
        double var6 = Math.hypot(var2, var4);
        if (var6 < 0.001) {
            return true;
        } else if (this.cooldown-- > 0) {
            return false;
        } else {
            double var8 = Math.min(9.5, var6) / var6;
            Vec3 position = new Vec3(this.position.x + var2 * var8, this.voidY, this.position.z + var4 * var8);
            if (this.loaded(position) && this.world.getWorldBorder().isWithinBounds(position.x, position.z)) {
                UndergroundClip.send(position);
                this.position = position;
                this.stateTicks = 0;
                this.cooldown = this.stepDelay.getValue().intValue();
                return var6 <= 9.5;
            } else {
                return false;
            }
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.setEnabled(false);
    }

    private void hold(LocalPlayer player) {
        player.setPos(this.position);
        player.setOnGround(false);
        player.horizontalCollision = false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0;
    }

    @Override
    public void onDisable() {
        if (this.world != null && 
            this.world == mc.level && 
            mc.player != null && 
            !this.rolledBack && 
            this.state != State.IDLE && 
            this.state != State.STANDBY) {
            mc.player.setDeltaMovement(Vec3.ZERO);
        }
        this.reset();
    }

    private void finishBatch() {
        if (this.returnMode.is("Назад")) {
            this.cooldown = 0;
            this.transition(State.RETURN_TRAVEL);
        } else if (this.returnMode.is("/home")) {
            this.homeAt = System.nanoTime() + this.homeDelay.getValue().longValue() * 1000000L;
            this.transition(State.HOME);
        } else {
            this.collectedBatch = false;
        }
    }

    private void reset() {
        this.state = State.IDLE;
        this.world = null;
        this.origin = this.position = this.landing = null;
        this.targetId = null;
        this.targetEntityId = -1;
        this.rolledBack = this.collectedBatch = false;
        this.skipped.clear();
        this.chargeTicks = this.cooldown = this.stateTicks = this.collectTicks = this.scanCooldown = 0;
    }

    public TpLootModule() {
        super("TpLoot", "Собирает ценные предметы через телепорт под бедроком", ModuleCategory.MOVEMENT, -1);
        this.radius = this.register(new NumberSetting("Радиус", 100.0, 10.0, 150.0, 5.0));
        this.stepDelay = this.register(new NumberSetting("Пауза между шагами", 2.0, 1.0, 20.0, 1.0, " ticks"));
        this.state = State.IDLE;
        this.targetEntityId = -1;
        this.skipped = new LinkedHashSet<>();
    }

    private boolean reachable(Vec3 vector) {
        return vector.y >= this.world.getMinY() && 
            vector.y - this.voidY <= 190.0 && 
            this.loaded(vector) && 
            this.world.getWorldBorder()
            .isWithinBounds(vector.x, vector.z);
    }

    static enum State {

        IDLE,
        STANDBY,
        DESCEND,
        SEARCH,
        TRAVEL,
        ASCEND,
        COLLECT,
        RETURN_TRAVEL,
        RETURN_ASCEND,
        HOME
    }
}
