package klodovka.klaifmvp.automation.mining;

import java.util.List;
import java.util.Optional;

public interface MineServerAdapter {

    default Optional<String> anarchyCommand(int var1) {
        return Optional.empty();
    }

    default Optional<String> randomTeleportCommand(String var1) {
        return Optional.empty();
    }

    default Optional<String> warpMineCommand() {
        return Optional.empty();
    }

    default Optional<MineTimer> parseMineTimer(List<String> list, long var2) {
        return Optional.empty();
    }

    default Optional<String> homeCommand(String var1) {
        return Optional.empty();
    }
}
