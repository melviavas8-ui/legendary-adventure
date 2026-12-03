package klodovka.klaifmvp.discord;

import com.sun.jna.Callback;
import com.sun.jna.Structure;
import java.util.List;

public final class DiscordEventHandlers extends Structure {

    public ErroredCallback errored;

    public ReadyCallback ready;

    public JoinGameCallback joinGame;

    public DisconnectedCallback disconnected;

    public SpectateGameCallback spectateGame;

    public JoinRequestCallback joinRequest;

    protected List<String> getFieldOrder() {
        return List.of("ready", "disconnected", "errored", "joinGame", "spectateGame", "joinRequest");
    }

    public interface DisconnectedCallback extends Callback {

        void apply(int var1, String var2);
    }

    public static final class DiscordUser extends Structure {

        public String discriminator;

        public String username;

        public String userId;

        public String avatar;

        protected List<String> getFieldOrder() {
            return List.of("userId", "username", "discriminator", "avatar");
        }
    }

    public interface ErroredCallback extends Callback {

        void apply(int var1, String var2);
    }

    public interface JoinGameCallback extends Callback {

        void apply(String var1);
    }

    public interface JoinRequestCallback extends Callback {

        void apply(DiscordUser discordUser);
    }

    public interface ReadyCallback extends Callback {

        void apply(DiscordUser discordUser);
    }

    public interface SpectateGameCallback extends Callback {

        void apply(String var1);
    }
}
