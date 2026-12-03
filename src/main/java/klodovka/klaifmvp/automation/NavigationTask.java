package klodovka.klaifmvp.automation;

import java.util.Objects;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.Navigator;
import klodovka.klaifmvp.module.impl.pve.PveManagerModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

public final class NavigationTask {

    private final Navigator navigator;

    private boolean begun;

    private BlockPos goal;

    public static boolean arrived(LocalPlayer player, BlockPos pos, double var2) {
        return player != null && pos != null && pos.distToCenterSqr(player.getX(), player.getY(), player.getZ()) <= var2 * var2;
    }

    public void close() {
        if (this.begun) {
            this.navigator.end();
        }
        this.begun = false;
        this.goal = null;
    }

    public NavigationTask(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    public boolean moveTo(LocalPlayer player, BlockPos pos, int var3) {
        if (player != null && pos != null) {
            if (arrived(player, pos, Math.max(1.5, var3 + 0.75))) {
                this.cancel();
                return true;
            } else if (!this.navigator.isAvailable()) {
                return false;
            } else {
                if (!this.begun) {
                    this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.walking()));
                    this.begun = true;
                }
                BlockPos goal = pos.immutable();
                if (!goal.equals(this.goal) || !this.navigator.isPathing()) {
                    this.goal = goal;
                    this.navigator.pathTo(goal, Math.max(1, var3));
                }
                return false;
            }
        } else {
            return false;
        }
    }

    public void cancel() {
        if (this.begun) {
            this.navigator.cancel();
        }
        this.goal = null;
    }
}
