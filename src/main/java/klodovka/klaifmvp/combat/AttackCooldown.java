package klodovka.klaifmvp.combat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

public final class AttackCooldown {

    private static final float READY_CHARGE = 0.9F;

    private int hitCounter;

    private int extraDelayTicks;

    private static final int[] PATTERN = new int[] { 10, 10, 10, 13 };

    public boolean cooldownReady(LocalPlayer player, int var2) {
        int var3 = this.extraDelayTicks - var2;
        return player.getMainHandItem().is(Items.MACE) ? var3 <= 0 : player.getAttackStrengthScale(var2 + 0.5F) > 0.9F && var3 <= 0;
    }

    public void onSwingPacket(boolean var1, boolean var2) {
        float var3 = var1 ? PATTERN[this.hitCounter % PATTERN.length] : 0.0F;
        float var4 = 1.0F;
        if (var2) {
            float var5 = Mth.clamp(ServerTickClock.INSTANCE.effectiveTps(), 1.0F, 20.0F);
            var4 = 20.0F / var5;
        }
        this.extraDelayTicks = Math.max(0, Math.round(var3 * var4));
    }

    public void reset() {
        this.extraDelayTicks = 0;
    }

    public int hitCounter() {
        return this.hitCounter;
    }

    public void onAttack() {
        this.hitCounter++;
    }

    public void tick() {
        if (this.extraDelayTicks > 0) {
            this.extraDelayTicks--;
        }
    }
}
