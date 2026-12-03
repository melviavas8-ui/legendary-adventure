package klodovka.klaifmvp.account.auth;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class FriendlyAuthException extends RuntimeException {

    private final String key;

    public FriendlyAuthException(String var1, Throwable failure, String key) {
        super(var1 + " (friendly key: " + key + ")", failure);
        this.key = key;
    }

    public String key() {
        return this.key;
    }

    public FriendlyAuthException(String var1, String key) {
        super(var1 + " (friendly key: " + key + ")");
        this.key = key;
    }

    public static FriendlyAuthException friendlyInChain(Throwable failure) {
        Set set = Collections.newSetFromMap(new IdentityHashMap(8));
        for (int index = 0; index < 256 && failure != null && set.add(failure); index++) {
            if (failure instanceof FriendlyAuthException failure2) {
                return failure2;
            }
            failure = failure.getCause();
        }
        return null;
    }
}
