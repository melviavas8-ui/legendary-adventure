package klodovka.klaifmvp.api;

import net.minecraft.client.multiplayer.ClientLevel;

public interface WorldAccess extends MinecraftAccess {

    default ClientLevel world() {
        return this.level();
    }

    default boolean hasWorld() {
        return this.world() != null;
    }
}
