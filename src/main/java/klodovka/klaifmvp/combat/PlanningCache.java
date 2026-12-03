package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

final class PlanningCache {

    private final Map<Object, Object> values = new HashMap<>();

    private boolean active;

    private static final Object NULL = new Object();

    void end() {
        this.active = false;
        this.values.clear();
    }

    <T> T get(Object var1, Supplier<T> supplier) {
        if (!this.active) {
            return (T) supplier.get();
        } else {
            Object var3 = this.values.get(var1);
            if (var3 != null) {
                return (T) (var3 == NULL ? null : var3);
            } else {
                Object var4 = supplier.get();
                this.values.put(var1, var4 == null ? NULL : var4);
                return (T) var4;
            }
        }
    }

    boolean active() {
        return this.active;
    }

    void begin() {
        this.values.clear();
        this.active = true;
    }
}
