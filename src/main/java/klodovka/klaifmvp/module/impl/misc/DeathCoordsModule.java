package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

public final class DeathCoordsModule extends Module {

    private boolean reported;

    public DeathCoordsModule() {
        super("DeathCoords", "Shows your coordinates on death", ModuleCategory.MISC, -1);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player == null) {
            this.reported = false;
        } else if (!player.isDeadOrDying()) {
            this.reported = false;
        } else if (!this.reported) {
            BlockPos onPos = player.getOnPos();
            ChatMessages.print("Death at x: " + onPos.getX() + " y: " + onPos.getY() + " z: " + onPos.getZ());
            this.reported = true;
        }
    }
}
