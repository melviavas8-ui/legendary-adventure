package klodovka.klaifmvp.optimization;

import java.util.LinkedHashMap;
import java.util.Map.Entry;

public final class BoundedMap<K, V> extends LinkedHashMap<K, V> {

    private final int maxSize;

    @Override
    protected boolean removeEldestEntry(Entry<K, V> entry) {
        return this.size() > this.maxSize;
    }

    public BoundedMap(int maxSize) {
        super(256, 0.75F, true);
        this.maxSize = maxSize;
    }
}
