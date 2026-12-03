package klodovka.klaifmvp.chat;

import com.mojang.authlib.GameProfile;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;

public final class ChatSenderCache {

    private static final Map<Component, GameProfile> SENDERS = new IdentityHashMap<>();

    private static final ArrayDeque<Component> ORDER = new ArrayDeque<>();

    private ChatSenderCache() {
    }

    public static void clear() {
        SENDERS.clear();
        ORDER.clear();
    }

    public static GameProfile get(Component text) {
        return SENDERS.get(text);
    }

    public static void remember(Component text, GameProfile gameProfile) {
        if (gameProfile != null) {
            if (!SENDERS.containsKey(text)) {
                ORDER.addLast(text);
            }
            SENDERS.put(text, gameProfile);
            while (ORDER.size() > 256) {
                SENDERS.remove(ORDER.removeFirst());
            }
        }
    }
}
