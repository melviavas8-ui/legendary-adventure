package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.platform.Monitor;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FrameInterval {

    private static final Logger log = LoggerFactory.getLogger("daamky");

    private static long intervalNs = 6944444L;

    private static long nextCheck;

    private FrameInterval() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static long intervalNs(long var0) {
        if (var0 >= nextCheck) {
            Monitor bestMonitor = Minecraft.getInstance().getWindow().findBestMonitor();
            int var3 = bestMonitor != null ? Math.round(bestMonitor.currentMode().getRefreshRate()) : 144;
            long intervalNs2 = 1000000000L / Math.max(30, var3);
            if (intervalNs2 != intervalNs) {
                log.info("Monitor refresh rate {} Hz", var3);
            }
            intervalNs = intervalNs2;
            nextCheck = var0 + 1000000000L;
        }
        return intervalNs;
    }
}
