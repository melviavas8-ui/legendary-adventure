package klodovka.klaifmvp.profile;

import java.util.Map;

/**
 * Local development profile corresponding to the standalone fixture.
 */
final class DevelopmentProfile {

    static final Map<String, String> VALUES = Map.of(
        "username", 
        "cracked by t.me/pasterplace", 
        "role", 
        "admin", 
        "uid", 
        "0", 
        "hwid", 
        "local-fixture", 
        "subTime", 
        "local fixture");

    private DevelopmentProfile() {
    }
}
