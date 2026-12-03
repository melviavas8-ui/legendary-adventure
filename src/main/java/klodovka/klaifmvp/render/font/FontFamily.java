package klodovka.klaifmvp.render.font;

import java.util.Map;
import java.util.Map.Entry;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;

public final class FontFamily {

    private final Map<Integer, SdfFont> resolved = new ConcurrentHashMap<>();

    private final NavigableMap<Integer, Identifier> variants;

    private FontFamily(NavigableMap<Integer, Identifier> variants) {
        this.variants = variants;
    }

    public SdfFont regular() {
        return this.resolve(400);
    }

    public SdfFont resolve(int var1) {
        int var2 = Math.max(1, Math.min(1000, var1));
        return this.resolved.computeIfAbsent(var2, var1x -> SdfFont.load(this.resolveVariant(var1x)));
    }

    public static Builder builder() {
        return new Builder();
    }

    private Identifier resolveVariant(int var1) {
        Identifier identifier = this.variants.get(var1);
        if (identifier != null) {
            return identifier;
        } else if (var1 >= 400 && var1 <= 500) {
            Entry entry = this.variants.ceilingEntry(var1);
            if (entry != null && (Integer) entry.getKey() <= 500) {
                return (Identifier) entry.getValue();
            } else {
                Entry entry2 = this.variants.floorEntry(var1);
                return entry2 != null ? (Identifier) entry2.getValue() : this.variants.firstEntry().getValue();
            }
        } else if (var1 < 400) {
            Entry entry3 = this.variants.floorEntry(var1);
            return entry3 != null ? (Identifier) entry3.getValue() : this.variants.firstEntry().getValue();
        } else {
            Entry entry4 = this.variants.ceilingEntry(var1);
            return entry4 != null ? (Identifier) entry4.getValue() : this.variants.lastEntry().getValue();
        }
    }

    public static final class Builder {

        private final NavigableMap<Integer, Identifier> variants = new TreeMap<>();

        public FontFamily build() {
            if (this.variants.isEmpty()) {
                throw new IllegalStateException("Font family needs at least one variant");
            } else {
                return new FontFamily(new TreeMap<>(this.variants));
            }
        }

        public Builder variant(int var1, String var2) {
            return this.variant(var1, Identifier.parse(var2));
        }

        public Builder variant(int var1, Identifier identifier) {
            if (var1 >= 1 && var1 <= 1000) {
                this.variants.put(var1, Objects.requireNonNull(identifier, "metadataId"));
                return this;
            } else {
                throw new IllegalArgumentException("Font weight out of range: " + var1);
            }
        }

        private Builder() {
        }
    }
}
