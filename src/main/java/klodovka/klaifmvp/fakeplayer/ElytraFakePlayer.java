package klodovka.klaifmvp.fakeplayer;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class ElytraFakePlayer extends FakePlayer {

    private final FakeFlight flight;

    private double lastGroundHeight;

    private FireworkRocketEntity rocket;

    private int rocketTicks;

    @Override
    public void remove(RemovalReason removalReason) {
        this.clearRocket();
        super.remove(removalReason);
    }

    private double groundHeight(double var1, double var3, double var5) {
        BlockPos pos = BlockPos.containing(var1, 0.0, var3);
        return !this.level().hasChunkAt(pos) ? var5 : this.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 vector = this.position();
        boolean var2 = this.flight.advance();
        this.lastGroundHeight = this.groundHeight(this.flight.x(), this.flight.z(), this.lastGroundHeight);
        this.flight.followGround(this.lastGroundHeight);
        Vec3 vector2 = new Vec3(this.flight.x() - vector.x, this.flight.y() - vector.y, this.flight.z() - vector.z);
        this.setPos(this.flight.x(), this.flight.y(), this.flight.z());
        this.setDeltaMovement(vector2);
        this.setOnGround(false);
        this.startFallFlying();
        this.setPose(Pose.FALL_FLYING);
        float var4 = (float) Math.toDegrees(Math.atan2(-vector2.x, vector2.z));
        this.setYRot(this.getYRot() + Mth.wrapDegrees(var4 - this.getYRot()));
        this.setXRot((float) (-Math.toDegrees(Math.atan2(vector2.y, vector2.horizontalDistance()))));
        this.yHeadRot = this.getYRot();
        this.yBodyRot = this.getYRot();
        if (this.rocket != null && (++this.rocketTicks >= 50 || this.rocket.isRemoved())) {
            this.clearRocket();
        }
        if (var2) {
            this.clearRocket();
            this.rocket = new FireworkRocketEntity(this.level(), new ItemStack(Items.FIREWORK_ROCKET), this) {

                {
                    Objects.requireNonNull(ElytraFakePlayer.this);
                }

                @Override
                public void tick() {
                    Vec3 deltaMovement = ElytraFakePlayer.this.getDeltaMovement();
                    try {
                        super.tick();
                    } finally {
                        ElytraFakePlayer.this.setDeltaMovement(deltaMovement);
                    }
                    if (this.tickCount >= 50 || ElytraFakePlayer.this.isRemoved()) {
                        this.discard();
                    }
                }
            };
            this.rocket.setId(-100000);
            ((ClientLevel) this.level()).addEntity(this.rocket);
            this.rocketTicks = 0;
            this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    public void prepareFlight() {
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIREWORK_ROCKET));
        this.setOnGround(false);
        this.startFallFlying();
        this.setPose(Pose.FALL_FLYING);
    }

    private void clearRocket() {
        if (this.rocket != null) {
            this.rocket.discard();
            this.rocket = null;
        }
    }

    public ElytraFakePlayer(ClientLevel level, GameProfile gameProfile, double centerX, double centerZ, float var7, double var8) {
        super(level, gameProfile);
        FakeFlight fakeFlight = new FakeFlight(centerX, centerZ, var7, var8);
        double lastGroundHeight = this.groundHeight(fakeFlight.x(), fakeFlight.z(), var8);
        this.lastGroundHeight = lastGroundHeight;
        this.flight = new FakeFlight(centerX, centerZ, var7, lastGroundHeight);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPos(this.flight.x(), this.flight.y(), this.flight.z());
        this.setYRot(var7 + 90.0F);
        this.setXRot(0.0F);
        this.yHeadRot = this.getYRot();
        this.yBodyRot = this.getYRot();
        this.setOldPosAndRot();
    }
}
