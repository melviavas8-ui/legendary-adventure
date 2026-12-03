package klodovka.klaifmvp.module.impl.combat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

public final class AutoPotionModule extends Module implements MinecraftAccess {

    private static final int BUSY_TICKS = 4;

    private final BooleanSetting fireResistance;

    private static final int THROW_COOLDOWN_TICKS = 15;

    private final NumberSetting healHealth;

    private final BooleanSetting speed;

    private boolean wasUsingItem;

    private int busyTicks;

    public static AutoPotionModule INSTANCE;

    private int throwCooldown;

    private final BooleanSetting healing;

    private int afterUseDelay;

    private final BooleanSetting strength = this.register(new BooleanSetting("Strength potion", true));

    private boolean needsHealing() {
        float var1 = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        return var1 <= this.healHealth.getValue().floatValue();
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (mc.player != null && mc.level != null && mc.gameMode != null && mc.getConnection() != null) {
                if (this.screen() == null && !mc.player.isSpectator() && mc.player.isAlive()) {
                    if (mc.player.isUsingItem()) {
                        this.wasUsingItem = true;
                        this.afterUseDelay = 2;
                    } else {
                        if (this.wasUsingItem) {
                            this.wasUsingItem = false;
                            this.afterUseDelay = Math.max(this.afterUseDelay, 2);
                        }
                        if (this.afterUseDelay > 0) {
                            this.afterUseDelay--;
                        } else if (this.busyTicks > 0) {
                            this.busyTicks--;
                        } else if (this.throwCooldown > 0) {
                            this.throwCooldown--;
                        } else {
                            var neededPotions = this.collectNeededPotions();
                            if (!neededPotions.isEmpty()) {
                                this.throwAllUnderSelf(neededPotions);
                                this.busyTicks = 4;
                                this.throwCooldown = 15;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean hasSplashPotion(Holder<MobEffect> holder) {
        return this.findSplashPotion(holder, true, null) != -1 || this.findSplashPotion(holder, false, null) != -1;
    }

    private List<Holder<MobEffect>> collectNeededPotions() {
        ArrayList<Holder<MobEffect>> holders = new ArrayList();
        if (this.strength.getValue() && !mc.player.hasEffect(MobEffects.STRENGTH) && this.hasSplashPotion(MobEffects.STRENGTH)) {
            holders.add(MobEffects.STRENGTH);
        }
        if (this.speed.getValue() && !mc.player.hasEffect(MobEffects.SPEED) && this.hasSplashPotion(MobEffects.SPEED)) {
            holders.add(MobEffects.SPEED);
        }
        if (this.fireResistance.getValue() && 
            !mc.player.hasEffect(MobEffects.FIRE_RESISTANCE) && 
            this.hasSplashPotion(MobEffects.FIRE_RESISTANCE)) {
            holders.add(MobEffects.FIRE_RESISTANCE);
        }
        if (this.healing.getValue() && this.needsHealing() && this.hasSplashPotion(MobEffects.INSTANT_HEALTH)) {
            holders.add(MobEffects.INSTANT_HEALTH);
        }
        return holders;
    }

    private boolean isSplashWithEffect(ItemStack stack, Holder<MobEffect> holder) {
        if (!stack.isEmpty() && stack.is(Items.SPLASH_POTION)) {
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            if (potionContents == null) {
                return false;
            } else {
                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    if (mobEffectInstance.getEffect().equals(holder)) {
                        return true;
                    }
                }
                return false;
            }
        } else {
            return false;
        }
    }

    private void throwAllUnderSelf(List<Holder<MobEffect>> holders) {
        float yRot = mc.player.getYRot();
        float xRot = mc.player.getXRot();
        boolean var4 = mc.player.onGround();
        boolean var5 = mc.player.horizontalCollision;
        mc.getConnection().send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yRot, 90.0F, var4, var5));
        HashSet<Integer> set = new HashSet();
        for (Holder holder : holders) {
            int splashPotion = this.findSplashPotion(holder, true, set);
            int var10 = splashPotion == -1 ? this.findSplashPotion(holder, false, set) : -1;
            if (splashPotion != -1 || var10 != -1) {
                this.findAndThrowPotion(splashPotion, var10);
                if (splashPotion != -1) {
                    set.add(splashPotion);
                } else {
                    set.add(var10);
                }
            }
        }
        mc.getConnection().send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yRot, xRot, var4, var5));
    }

    private void findAndThrowPotion(int var1, int var2) {
        int selectedSlot = mc.player.getInventory().getSelectedSlot();
        if (var1 != -1) {
            if (var1 != selectedSlot) {
                mc.getConnection().send(new ServerboundSetCarriedItemPacket(var1));
            }
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            if (var1 != selectedSlot) {
                mc.getConnection().send(new ServerboundSetCarriedItemPacket(selectedSlot));
            }
        } else if (var2 != -1) {
            int var4 = mc.player.containerMenu.containerId;
            int var5 = var2 < 9 ? var2 + 36 : var2;
            InventoryClickCoordinator.click(mc.gameMode, var4, var5, selectedSlot, ContainerInput.SWAP, mc.player);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            InventoryClickCoordinator.click(mc.gameMode, var4, var5, selectedSlot, ContainerInput.SWAP, mc.player);
        }
    }

    @Override
    public void onDisable() {
        this.throwCooldown = 0;
        this.busyTicks = 0;
        this.wasUsingItem = false;
        this.afterUseDelay = 0;
        super.onDisable();
    }

    private int findSplashPotion(Holder<MobEffect> holder, boolean var2, Set<Integer> set) {
        int var4 = var2 ? 0 : 9;
        int var5 = var2 ? 9 : 36;
        for (int index = var4; index < var5; index++) {
            if (set == null || !set.contains(index)) {
                ItemStack item = mc.player.getInventory().getItem(index);
                if (this.isSplashWithEffect(item, holder)) {
                    return index;
                }
            }
        }
        return -1;
    }

    public AutoPotionModule() {
        super("AutoPotion", "Throws selected potions under you after a buff expires / at low HP", ModuleCategory.COMBAT, -1);
        this.speed = this.register(new BooleanSetting("Speed potion", true));
        this.fireResistance = this.register(new BooleanSetting("Fire resistance potion", true));
        this.healing = this.register(new BooleanSetting("Healing potion", true));
        this.healHealth = this.register(new NumberSetting("Heal until", 14.0, 1.0, 20.0, 0.5, " hp").visibleWhen(this.healing::getValue));
        INSTANCE = this;
    }

    public boolean isBusy() {
        return this.isEnabled() && this.busyTicks > 0;
    }
}
