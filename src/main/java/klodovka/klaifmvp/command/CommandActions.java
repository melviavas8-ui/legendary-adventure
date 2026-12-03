package klodovka.klaifmvp.command;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.RunCommand;

public final class CommandActions {

    private static final String MARKER = ".daamky-local-click-";

    private static final Map<String, String> ACTIONS = new LinkedHashMap<>();

    private static final int MAX_ACTIONS = 512;

    public static boolean handle(ClickEvent event) {
        if (event instanceof RunCommand runCommand && runCommand.command().startsWith(".daamky-local-click-")) {
            String var2;
            synchronized (ACTIONS) {
                var2 = ACTIONS.remove(runCommand.command());
            }
            if (var2 == null) {
                return true;
            } else {
                CommandManager.INSTANCE.handleChat(CommandManager.INSTANCE.getPrefix() + var2);
                return true;
            }
        } else {
            return false;
        }
    }

    public static ClickEvent forCommand(String var0) {
        String prefix = CommandManager.INSTANCE.getPrefix();
        String var2 = var0.startsWith(prefix) ? var0.substring(prefix.length()) : var0;
        String var3 = ".daamky-local-click-" + UUID.randomUUID();
        synchronized (ACTIONS) {
            if (ACTIONS.size() >= 512) {
                ACTIONS.remove(ACTIONS.keySet().iterator().next());
            }
            ACTIONS.put(var3, var2);
        }
        return new RunCommand(var3);
    }

    private CommandActions() {
    }
}
