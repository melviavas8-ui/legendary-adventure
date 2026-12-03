package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.GpuFence;

public final class FrameFenceFactory {

    public static boolean creating;

    // $VF: Removed empty exception range
    public static GpuFence create() {
        creating = true;
        GpuFence gpuFence;
        try {
            gpuFence = RenderSystem.getDevice().createCommandEncoder().createFence();
        } finally {
            creating = false;
        }
        return gpuFence;
    }

    private FrameFenceFactory() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
