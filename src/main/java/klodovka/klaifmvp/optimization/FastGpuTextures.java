package klodovka.klaifmvp.optimization;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.joml.Vector4f;

public final class FastGpuTextures {

    private FastGpuTextures() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static GpuTexture createRgba(GpuDevice gpuDevice, String var1, int var2, int var3, int var4) {
        return gpuDevice.createTexture(() -> var1, var2, GpuFormat.RGBA8_UNORM, var3, var4, 1, 1);
    }

    public static void clear(GpuDevice gpuDevice, GpuTexture gpuTexture) {
        gpuDevice.createCommandEncoder().clearColorTexture(gpuTexture, new Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
    }
}
