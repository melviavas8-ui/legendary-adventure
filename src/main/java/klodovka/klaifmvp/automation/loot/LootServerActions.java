package klodovka.klaifmvp.automation.loot;

import java.util.Optional;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerProfile;

public final class LootServerActions {

    private final ServerAdapter adapter;

    public LootServerActions(ServerAdapter adapter) {
        this.adapter = adapter;
    }

    public boolean supported() {
        return this.adapter.profile() == ServerProfile.FUNTIME;
    }

    public Optional<String> auction() {
        return this.supported() ? this.adapter.auctionCommand() : Optional.empty();
    }

    public Optional<String> invest(long var1) {
        return this.supported() && var1 > 0L ? Optional.of("clan invest " + var1) : Optional.empty();
    }

    public Optional<String> sell(long var1) {
        return this.supported() && var1 > 0L ? Optional.of("ah sell " + var1) : Optional.empty();
    }

    public Optional<String> report(String var1) {
        return this.supported() ? this.adapter.reportCommand(var1) : Optional.empty();
    }

    public Optional<String> home(String var1) {
        return this.supported() ? this.adapter.homeCommand(var1) : Optional.empty();
    }

    public Optional<String> switchAnarchy(int var1) {
        return this.supported() ? this.adapter.anarchyCommand(var1) : Optional.empty();
    }
}
