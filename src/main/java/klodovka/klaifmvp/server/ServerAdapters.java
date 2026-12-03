package klodovka.klaifmvp.server;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.pve.PveManagerModule;
import net.minecraft.client.Minecraft;

public final class ServerAdapters {

    private static final Map<ServerProfile, ServerAdapter> ADAPTERS = new EnumMap<>(ServerProfile.class);

    private ServerAdapters() {
    }

    static {
        ADAPTERS.put(ServerProfile.GENERIC, new GenericAdapter());
        ADAPTERS.put(ServerProfile.FUNTIME, new FunTimeAdapter());
        ADAPTERS.put(ServerProfile.HOLYWORLD, new HolyWorldAdapter());
        ADAPTERS.put(ServerProfile.REALLYWORLD, new ReallyWorldAdapter());
    }

    public static ServerAdapter forProfile(ServerProfile serverProfile) {
        return ADAPTERS.getOrDefault(serverProfile, ADAPTERS.get(ServerProfile.GENERIC));
    }

    public static ServerAdapter current() {
        return forProfile(PveManagerModule.INSTANCE.resolveServerProfile(Minecraft.getInstance()));
    }

    static final class FunTimeAdapter extends GenericAdapter {

        @Override
        public ServerProfile profile() {
            return ServerProfile.FUNTIME;
        }

        @Override
        public Optional<String> anarchyCommand(int var1) {
            return var1 > 0 ? Optional.of("an " + var1) : Optional.empty();
        }

        @Override
        public Optional<String> reportCommand(String var1) {
            return var1 != null && !var1.isBlank() ? Optional.of("report " + var1.trim()) : Optional.empty();
        }

        @Override
        public Optional<String> hubCommand() {
            return Optional.of("hub");
        }

        @Override
        public Optional<String> auctionCommand() {
            return Optional.of("ah");
        }

        private FunTimeAdapter() {
        }

        @Override
        public Optional<String> homeCommand(String var1) {
            return var1 != null && !var1.isBlank() ? Optional.of("home " + var1.trim()) : Optional.of("home");
        }
    }

    static class GenericAdapter implements ServerAdapter {

        private GenericAdapter() {
        }

        @Override
        public ServerProfile profile() {
            return ServerProfile.GENERIC;
        }
    }

    static final class HolyWorldAdapter extends GenericAdapter {

        @Override
        public ServerProfile profile() {
            return ServerProfile.HOLYWORLD;
        }

        private HolyWorldAdapter() {
        }
    }

    static final class ReallyWorldAdapter extends GenericAdapter {

        @Override
        public Optional<String> reportCommand(String var1) {
            return var1 != null && !var1.isBlank() ? Optional.of("report " + var1.trim()) : Optional.empty();
        }

        private ReallyWorldAdapter() {
        }

        @Override
        public Optional<String> hubCommand() {
            return Optional.of("hub");
        }

        @Override
        public ServerProfile profile() {
            return ServerProfile.REALLYWORLD;
        }
    }
}
