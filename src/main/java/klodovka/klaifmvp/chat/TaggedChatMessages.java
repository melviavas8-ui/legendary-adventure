package klodovka.klaifmvp.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class TaggedChatMessages {

    private TaggedChatMessages() {
    }

    public static void show(String var0, String var1) {
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(() -> {
                if (client.player != null) {
                    ChatMessages.addText(Component.literal("[" + var0 + "] " + var1));
                }
            });
        }
    }
}
