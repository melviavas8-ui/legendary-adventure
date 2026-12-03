package klodovka.klaifmvp.optimization;

public final class FrameActivation {

    private static boolean used;

    public static void activated() {
        used = true;
    }

    public static void clear() {
        if (used) {
            ModelVertexStream.clear();
            ParallelModelCollector.clear();
            EntityAnimationCache.clear();
            ParallelParticles.clear();
            ItemBoundsCache.clear();
            FlatItemGeometry.clear();
            ModelSubmitCache.clear();
            PreparedTextCache.clear();
            SkinAtlas.clear();
            HudRenderCache.clear();
            TextureBufferBindings.forget();
            SodiumVertexBridge.clear();
            FastDepthClear.clearCache();
            SharedFrameFence.endFrame();
        }
    }

    private FrameActivation() {
    }

    public static void beginFrame() {
        if (used) {
            IrisState.refresh();
        }
    }
}
