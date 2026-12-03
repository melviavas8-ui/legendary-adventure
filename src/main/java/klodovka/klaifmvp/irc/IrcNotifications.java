package klodovka.klaifmvp.irc;

import klodovka.klaifmvp.irc.IrcClient.Message;
import klodovka.klaifmvp.irc.IrcInbox.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class IrcNotifications {

    private static final IrcInbox INBOX = new IrcInbox();

    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:irc.message"));

    private static long lastSound;

    public static int unread(String var0) {
        return INBOX.unread(var0);
    }

    public static void read(String var0) {
        INBOX.read(var0);
    }

    static void receive(Minecraft client, Message message) {
        if (client.gui.screen() instanceof IrcScreen ircScreen && ircScreen.reading(message.username())) {
            INBOX.read(message.username());
        } else {
            long lastSound2 = System.nanoTime() / 1000000L;
            INBOX.receive(message.username(), message.voice().isEmpty() ? message.text() : "Голосовое сообщение", lastSound2);
            if (lastSound2 - lastSound >= 800L) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SOUND, 1.0F, 0.55F));
                lastSound = lastSound2;
            }
        }
    }

    public static Notice active() {
        return INBOX.active(System.nanoTime() / 1000000L);
    }

    public static void dismiss(String var0) {
        INBOX.dismiss(var0);
    }

    private IrcNotifications() {
    }
}
