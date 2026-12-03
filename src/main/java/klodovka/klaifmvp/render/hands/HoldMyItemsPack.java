package klodovka.klaifmvp.render.hands;

import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import org.slf4j.LoggerFactory;

public final class HoldMyItemsPack {

    private static boolean restoreMenu;

    private static volatile boolean ready;

    private static Boolean requested;

    private static final String RESOURCE_PACK_ID = "holdmyitems:pack_test";

    private static boolean packAddedThisSession;

    public static boolean isReady() {
        Minecraft client = Minecraft.getInstance();
        return ready && client != null && !isBusy(client);
    }

    public static void sync(boolean requested2) {
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            ready = false;
            client.execute(() -> requested = requested2);
        }
    }

    static {
        ClientTickEvents.END_CLIENT_TICK.register(HoldMyItemsPack::tick);
    }

    private HoldMyItemsPack() {
    }

    private static void tick(Minecraft client) {
        if (isBusy(client)) {
            ready = false;
        } else {
            if (restoreMenu) {
                restoreMenu = false;
                ClickGuiManager.resumeAfterReload(client);
            }
            if (requested != null) {
                boolean packAddedThisSession2 = requested;
                requested = null;
                try {
                    apply(client, packAddedThisSession2);
                } catch (RuntimeException failure) {
                    ready = false;
                    LoggerFactory.getLogger(HoldMyItemsPack.class).error("Could not switch HoldMyItems resource pack", failure);
                    return;
                }
            }
            if (isBusy(client)) {
                ready = false;
            } else {
                try (var stream = client.getResourceManager().listPacks()) {
                    ready = stream.anyMatch(packResources -> "holdmyitems:pack_test".equals(packResources.packId()));
                }
            }
        }
    }

    private static void apply(Minecraft client, boolean packAddedThisSession2) {
        if (packAddedThisSession2 || packAddedThisSession) {
            PackRepository resourcePackRepository = client.getResourcePackRepository();
            resourcePackRepository.reload();
            boolean var3 = resourcePackRepository.getSelectedIds().contains("holdmyitems:pack_test");
            boolean var4 = packAddedThisSession2 ? !var3 && 
                resourcePackRepository.addPack("holdmyitems:pack_test") : var3 && 
                resourcePackRepository.removePack("holdmyitems:pack_test");
            if (var4) {
                packAddedThisSession = packAddedThisSession2;
                restoreMenu = ClickGuiManager.suspendForReload(client);
                client.options.updateResourcePacks(resourcePackRepository);
            }
        }
    }

    private static boolean isBusy(Minecraft client) {
        return !client.isGameLoadFinished() || client.gui.overlay() != null || ResourceTransition.INSTANCE.isTransitioning();
    }
}
