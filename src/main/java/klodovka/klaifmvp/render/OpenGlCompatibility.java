package klodovka.klaifmvp.render;

import java.util.Locale;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GLCapabilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OpenGlCompatibility {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpenGlCompatibility.class);

    private OpenGlCompatibility() {
    }

    public static void apply() {
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
            String var0 = GL11C.glGetString(7936);
            if (var0 != null && var0.toLowerCase(Locale.ROOT).contains("nvidia")) {
                GLCapabilities capabilities = GL.getCapabilities();
                if (capabilities.OpenGL43 || capabilities.GL_KHR_debug || capabilities.GL_ARB_debug_output) {
                    GL11C.glEnable(33346);
                    if (GL11C.glIsEnabled(33346)) {
                        LOGGER.info("Applied NVIDIA OpenGL context stability workaround");
                    } else {
                        LOGGER.warn("NVIDIA OpenGL context did not accept synchronous debug output");
                    }
                }
            }
        }
    }
}
