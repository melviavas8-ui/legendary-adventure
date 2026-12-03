package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.world.entity.LivingEntity;

public final class PlayerTravelEvent extends CancellableEvent {

    private final LivingEntity entity;

    public PlayerTravelEvent(LivingEntity entity) {
        this.entity = entity;
    }

    @Generated
    public LivingEntity getEntity() {
        return this.entity;
    }
}
