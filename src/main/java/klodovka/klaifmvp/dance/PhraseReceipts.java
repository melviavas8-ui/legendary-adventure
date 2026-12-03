package klodovka.klaifmvp.dance;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

final class PhraseReceipts {

    private final Map<UUID, String> heard = new LinkedHashMap<>();

    boolean accept(UUID uUID, String var2, float var3) {
        if (var2 != null && var2.length() == 36 && Float.isFinite(var3) && !(var3 < 0.0F) && !(var3 > 1.5F)) {
            try {
                UUID.fromString(var2);
            } catch (IllegalArgumentException failure) {
                return false;
            }
            if (var2.equals(this.heard.get(uUID))) {
                return false;
            } else {
                this.heard.put(uUID, var2);
                if (this.heard.size() > 512) {
                    this.heard.remove(this.heard.keySet().iterator().next());
                }
                return true;
            }
        } else {
            return false;
        }
    }

    void clear() {
        this.heard.clear();
    }
}
