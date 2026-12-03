package klodovka.klaifmvp.chat;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.RunCommand;

public final class LocalCommandClick {

    private static final Map<ClickEvent, String> TARGETS = Collections.synchronizedMap(new WeakHashMap<>());

    public static ClickEvent create(String var0) {
        if (!var0.matches("[A-Za-z0-9_]{1,16}")) {
            throw new IllegalArgumentException("Invalid player name");
        } else {
            RunCommand runCommand = new RunCommand(".daamky-invsee-" + UUID.randomUUID());
            TARGETS.put(runCommand, var0);
            return runCommand;
        }
    }

    private LocalCommandClick() {
    }

    public static boolean handle(ClickEvent event) {
        return handle(event, Minecraft.getInstance());
    }

    public static boolean handle(ClickEvent event, Minecraft client) {
        String var2 = target(event);
        if (var2 == null) {
            return false;
        } else {
            ClientPacketListener connection = client.getConnection();
            if (connection != null) {
                connection.sendCommand("invsee " + var2);
            }
            return true;
        }
    }

    public static String target(ClickEvent event) {
        return TARGETS.get(event);
    }
}
