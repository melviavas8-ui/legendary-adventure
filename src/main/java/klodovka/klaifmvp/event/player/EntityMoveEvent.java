package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.world.phys.Vec3;

public final class EntityMoveEvent extends CancellableEvent {

    private Vec3 movePos;

    @Generated
    public Vec3 getMovePos() {
        return this.movePos;
    }

    public EntityMoveEvent(Vec3 movePos) {
        this.movePos = movePos;
    }

    @Generated
    public void setMovePos(Vec3 movePos) {
        this.movePos = movePos;
    }
}
