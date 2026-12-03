package klodovka.klaifmvp.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;

public final class MeshBuffer implements AutoCloseable {

    private ByteBufferBuilder storage;

    public ByteBufferBuilder begin(int var1) {
        if (this.storage == null) {
            this.storage = new ByteBufferBuilder(Math.max(256, var1));
        } else {
            this.storage.clear();
        }
        return this.storage;
    }

    @Override
    public void close() {
        if (this.storage != null) {
            this.storage.close();
            this.storage = null;
        }
    }
}
