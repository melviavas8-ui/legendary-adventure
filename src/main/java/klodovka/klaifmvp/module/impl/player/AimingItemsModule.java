package klodovka.klaifmvp.module.impl.player;

import java.util.Set;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class AimingItemsModule extends Module {

    private final BooleanSetting clientLook;

    private final MultiSelectSetting targets = this.register(new MultiSelectSetting(
        "Наводиться на", 
        Set.of(
        "Элитры", 
        "Шары", 
        "Осколки", 
        "Джек", 
        "О6/О7"), 
        "Элитры", 
        "Шары", 
        "Осколки", 
        "Джек", 
        "О6/О7"));

    private final NumberSetting distance;

    private final NumberSetting speed;

    private boolean isTarget(ItemStack stack) {
        return this.targets.isSelected("Элитры") && 
            stack.is(Items.ELYTRA) || 
            this.targets.isSelected("Шары") && 
            stack.is(Items.PLAYER_HEAD) || 
            this.targets.isSelected("Осколки") && 
            stack.is(Items.GHAST_TEAR) || 
            this.targets.isSelected("Джек") && 
            stack.is(Items.CARVED_PUMPKIN) || 
            this.targets.isSelected("О6/О7") && 
            stack.getHoverName()
            .getString()
            .matches(".*[67].*");
    }

    public AimingItemsModule() {
        super("Aiming Items", "Наводится на выбранный ценный дроп", ModuleCategory.PLAYER, -1);
        this.clientLook = this.register(new BooleanSetting("Client Look", true));
        this.distance = this.register(new NumberSetting("Дистанция", 16.0, 1.0, 64.0, 1.0));
        this.speed = this.register(new NumberSetting("Скорость", 45.0, 1.0, 180.0, 1.0));
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null) {
            ItemEntity itemEntity = null;
            double var5 = this.distance.getValue() * this.distance.getValue();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof ItemEntity itemEntity2 && itemEntity2.isAlive() && this.isTarget(itemEntity2.getItem())) {
                    double var10 = player.distanceToSqr(itemEntity2);
                    if (var10 < var5) {
                        var5 = var10;
                        itemEntity = itemEntity2;
                    }
                }
            }
            if (itemEntity != null) {
                Vec3 vector = itemEntity.position().add(0.0, itemEntity.getBbHeight() * 0.5, 0.0).subtract(player.getEyePosition());
                float var14 = (float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0F;
                float var15 = (float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z))));
                float var16 = this.speed.getValue().floatValue();
                float var11 = player.getYRot() + Mth.clamp(Mth.wrapDegrees(var14 - player.getYRot()), -var16, var16);
                float var12 = Mth.clamp(player.getXRot() + Mth.clamp(var15 - player.getXRot(), -var16, var16), -90.0F, 90.0F);
                if (this.clientLook.getValue()) {
                    player.setYRot(var11);
                    player.setXRot(var12);
                }
            }
        }
    }
}
