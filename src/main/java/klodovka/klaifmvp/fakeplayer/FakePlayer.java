package klodovka.klaifmvp.fakeplayer;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FakePlayer extends RemotePlayer {

    private float fakeHealth = 20.0F;

    public void popTotem() {
        this.fakeHealth = 20.0F;
        this.removeAllEffects();
        this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        this.handleEntityEvent((byte) 35);
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F, false);
        this.hurtTime = 10;
        this.hurtDuration = 10;
    }

    @Override
    public float getAbsorptionAmount() {
        return 0.0F;
    }

    @Override
    public float getHealth() {
        return this.fakeHealth;
    }

    @Override
    public boolean isAlive() {
        return !this.isRemoved();
    }

    @Override
    public PlayerSkin getSkin() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null ? player.getSkin() : super.getSkin();
    }

    @Override
    public void tick() {
        super.tick();
        ItemStack itemInHand = this.getItemInHand(InteractionHand.OFF_HAND);
        if (itemInHand.isEmpty() || !itemInHand.is(Items.TOTEM_OF_UNDYING)) {
            this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
        if (this.fakeHealth > 20.0F) {
            this.fakeHealth = 20.0F;
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void setHealth(float var1) {
        this.fakeHealth = Math.max(0.0F, Math.min(20.0F, var1));
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    public void applyDamage(float var1) {
        float var2 = this.fakeHealth;
        float fakeHealth = var2 - var1;
        if (fakeHealth <= 0.0F) {
            this.popTotem();
        } else {
            this.fakeHealth = fakeHealth;
            this.hurtTime = 10;
            this.hurtDuration = 10;
            this.level()
                .playLocalSound(
                this.getX(), 
                this.getY(), 
                this.getZ(), 
                SoundEvents.PLAYER_HURT, 
                SoundSource.PLAYERS, 
                1.0F, 
                (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F, 
                false);
        }
    }

    @Override
    public boolean isDeadOrDying() {
        return false;
    }

    public FakePlayer(ClientLevel level, GameProfile gameProfile) {
        super(level, gameProfile);
        this.fakeHealth = 20.0F;
        this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
    }
}
