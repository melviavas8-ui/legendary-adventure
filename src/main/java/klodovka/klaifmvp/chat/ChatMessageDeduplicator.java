package klodovka.klaifmvp.chat;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;

public final class ChatMessageDeduplicator {

    public static Map<GuiMessage, Integer> build(List<GuiMessage> guiMessages, Function<Component, Component> function, Predicate<GuiMessage> predicate) {
        HashMap<Key, GuiMessage> map = new HashMap<>();
        IdentityHashMap<GuiMessage, Integer> map2 = new IdentityHashMap();
        for (GuiMessage guiMessage : guiMessages) {
            if (predicate.test(guiMessage)) {
                Component text = (Component) function.apply(guiMessage.content());
                GameProfile gameProfile = ChatSenderCache.get(text);
                Key key = new Key(text, guiMessage.source(), gameProfile == null ? null : gameProfile.id());
                GuiMessage guiMessage2 = map.putIfAbsent(key, guiMessage);
                if (guiMessage2 == null) {
                    map2.put(guiMessage, 1);
                } else {
                    map2.put(guiMessage2, (Integer) map2.get(guiMessage2) + 1);
                    map2.put(guiMessage, 0);
                }
            }
        }
        return map2;
    }

    public static Component withCount(Component text, int var1) {
        return (Component) (var1 <= 1 ? text : Component.empty()
            .append(text.copy())
            .append(Component.literal(" [х" + var1 + "]")
            .withColor(11184810)));
    }

    private ChatMessageDeduplicator() {
    }

    record Key(Component content, GuiMessageSource source, UUID sender) {
    }
}
