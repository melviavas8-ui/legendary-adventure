package klodovka.klaifmvp.optimization;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL;

public final class FastDepthClear {

    private static final Int2IntOpenHashMap FBO_BY_DEPTH = new Int2IntOpenHashMap();

    private static Boolean dsa;

    private static final float[] VALUE = new float[1];

    private FastDepthClear() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void clearCache() {
        FBO_BY_DEPTH.clear();
    }

    public static boolean clear(int var0, double var1) {
        if (dsa == null) {
            dsa = GL.getCapabilities().OpenGL45 || GL.getCapabilities().GL_ARB_direct_state_access;
        }
        int orDefault = FBO_BY_DEPTH.getOrDefault(var0, 0);
        if (dsa && orDefault != 0) {
            GlStateManager._depthMask(true);
            GlStateManager._disableScissorTest();
            VALUE[0] = (float) var1;
            ARBDirectStateAccess.glClearNamedFramebufferfv(orDefault, 6145, 0, VALUE);
            return true;
        } else {
            return false;
        }
    }

    public static void remember(int var0, int var1) {
        FBO_BY_DEPTH.put(var0, var1);
    }

    public static void forget(int var0) {
        FBO_BY_DEPTH.values().removeIf(var1 -> var1 == var0);
    }
}
