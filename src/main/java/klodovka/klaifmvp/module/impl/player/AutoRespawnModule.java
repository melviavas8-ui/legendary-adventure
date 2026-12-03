package klodovka.klaifmvp.module.impl.player;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;

public final class AutoRespawnModule extends Module {

    public final StringSetting command;

    private int deathTicks;

    public final NumberSetting delay = this.register(new NumberSetting("Respawn Delay", 0.0, 0.0, 100.0, 1.0, " ticks"));

    public final BooleanSetting teleportHome = this.register(new BooleanSetting("Teleport Home", false));

    private int commandDelay;

    @Override
    public void onDisable() {
        this.reset();
    }

    public AutoRespawnModule() {
        super("AutoRespawn", "Respawns automatically after death", ModuleCategory.PLAYER, -1);
        this.command = this.register(new StringSetting("Command", "/home", 128).visibleWhen(this.teleportHome::getValue));
        this.commandDelay = -1;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player == null) {
            this.reset();
        } else if (event.getClient().gui.screen() instanceof DeathScreen) {
            if (this.deathTicks++ > this.delay.getValue().intValue()) {
                player.respawn();
                event.getClient().gui.setScreen(null);
                this.deathTicks = 0;
                this.commandDelay = this.teleportHome.getValue() ? 1 : -1;
            }
        } else {
            this.deathTicks = 0;
            if (this.commandDelay > 0) {
                this.commandDelay--;
            } else {
                if (this.commandDelay == 0) {
                    this.commandDelay = -1;
                    String var3 = this.command.getValue().trim();
                    if (var3.startsWith("/")) {
                        var3 = var3.substring(1);
                    }
                    if (!var3.isBlank()) {
                        player.connection.sendCommand(var3);
                    }
                }
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    private void reset() {
        this.deathTicks = 0;
        this.commandDelay = -1;
    }
}
