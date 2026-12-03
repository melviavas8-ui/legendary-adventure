package klodovka.klaifmvp.optimization;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;

public final class TextureBufferBindings {

    private static final Int2LongOpenHashMap ATTACHED = new Int2LongOpenHashMap();

    public static int boundTexture;

    public static boolean attached(int var0, int var1) {
        return ATTACHED.getOrDefault(boundTexture, -1L) == key(var0, var1);
    }

    public static void attach(int var0, int var1) {
        ATTACHED.put(boundTexture, key(var0, var1));
    }

    public static void forget() {
        ATTACHED.clear();
    }

    private static long key(int var0, int var1) {
        return (long) var0 << 32 | var1 & 4294967295L;
    }

    private TextureBufferBindings() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
